package com.pracely.android.feature.shipmentdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import com.pracely.domain.result.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class RedirectHandoffPhase {
    /** No in-progress switch. Old AWB journey may still be shown with a Continue card. */
    None,

    /** User chose to continue — adopting / fetching the new AWB. */
    Connecting,

    /** New AWB adopted but courier has not activated it yet. */
    Waiting,
}

data class DetailUiState(
    val isRefreshing: Boolean = false,
    val message: String? = null,
    val redirectPhase: RedirectHandoffPhase = RedirectHandoffPhase.None,
    val redirectTrackingNumber: String? = null,
)

@HiltViewModel
class ShipmentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val readRepository: ShipmentReadRepository,
    private val writeRepository: ShipmentWriteRepository,
    private val refreshCoordinator: RefreshCoordinator,
    private val courierRegistry: CourierRegistry,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val shipmentId = ShipmentId(checkNotNull(savedStateHandle["shipmentId"]))

    val detail: StateFlow<ShipmentDetail?> = readRepository
        .observeShipmentDetail(shipmentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val refreshPolicy: StateFlow<RefreshPolicy> = preferencesRepository.preferences
        .map { it.refreshPolicy }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RefreshPolicy.EVERY_30_MIN)

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private var handoffJob: Job? = null

    init {
        // Opening the screen refreshes only when local data is stale (6h TTL).
        // A just-added shipment has never been refreshed, so this always fires for it.
        refresh(minFreshnessMillis = RefreshCoordinator.DETAIL_STALE_TTL_MS, userInitiated = false)
    }

    fun refresh(
        minFreshnessMillis: Long = RefreshCoordinator.FORCE,
        userInitiated: Boolean = true,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, message = null) }
            val outcome = refreshCoordinator.refreshShipment(shipmentId, minFreshnessMillis)
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    message = when {
                        !userInitiated -> (outcome as? RefreshOutcome.Failed)?.error?.userMessage()
                        outcome is RefreshOutcome.Failed -> outcome.error.userMessage()
                        // Success stays quiet — the journey panel already updated.
                        else -> null
                    },
                )
            }
        }
    }

    fun toggleFavorite() {
        val current = detail.value?.shipment ?: return
        viewModelScope.launch {
            writeRepository.setFavorite(current.id, !current.isFavorite)
        }
    }

    fun markDelivered() {
        viewModelScope.launch {
            writeRepository.markDeliveredLocally(shipmentId)
        }
    }

    fun rename(title: String?) {
        viewModelScope.launch {
            when (val result = writeRepository.updateTitle(shipmentId, title)) {
                is Outcome.Failure -> {
                    _uiState.update { it.copy(message = result.error.userMessage()) }
                }
                is Outcome.Success -> Unit
            }
        }
    }

    /**
     * User chose to leave the old AWB's journey and follow the replacement.
     * Adopts the successor onto this card, then fetches under the new number.
     * Old timeline/map stay visible until this is tapped.
     */
    fun continueTrackingSuccessor() {
        val shipment = detail.value?.shipment ?: return
        val successor = shipment.successorTrackingNumber
            ?: _uiState.value.redirectTrackingNumber?.let(::TrackingNumber)
            ?: return
        handoffJob?.cancel()
        handoffJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    redirectPhase = RedirectHandoffPhase.Connecting,
                    redirectTrackingNumber = successor.value,
                    isRefreshing = true,
                    message = null,
                )
            }

            if (detail.value?.shipment?.successorTrackingNumber != null) {
                when (val adopted = writeRepository.adoptSuccessorTracking(shipmentId)) {
                    is Outcome.Failure -> {
                        _uiState.update {
                            it.copy(
                                isRefreshing = false,
                                redirectPhase = RedirectHandoffPhase.None,
                                message = adopted.error.userMessage(),
                            )
                        }
                        return@launch
                    }
                    is Outcome.Success -> Unit
                }
            }

            var attempt = 0
            while (isActive) {
                attempt++
                val outcome = refreshCoordinator.refreshShipment(
                    shipmentId,
                    RefreshCoordinator.FORCE,
                )
                when (outcome) {
                    is RefreshOutcome.Failed -> {
                        val inactive = outcome.error is DomainError.NotFound ||
                            outcome.error is DomainError.Parse
                        _uiState.update {
                            it.copy(
                                isRefreshing = false,
                                redirectPhase = RedirectHandoffPhase.Waiting,
                                redirectTrackingNumber = successor.value,
                                message = if (!inactive) outcome.error.userMessage() else null,
                            )
                        }
                        if (attempt >= MAX_HANDOFF_ATTEMPTS) return@launch
                        delay(HANDOFF_RETRY_MS)
                        _uiState.update {
                            it.copy(
                                redirectPhase = RedirectHandoffPhase.Connecting,
                                isRefreshing = true,
                            )
                        }
                    }
                    is RefreshOutcome.Updated,
                    RefreshOutcome.Unchanged,
                    RefreshOutcome.Skipped,
                    -> {
                        val current = latestDetail()
                        if (current != null && handoffLooksActive(current)) {
                            _uiState.update {
                                it.copy(
                                    isRefreshing = false,
                                    redirectPhase = RedirectHandoffPhase.None,
                                    redirectTrackingNumber = null,
                                    message = "Now tracking ${successor.value}",
                                )
                            }
                            return@launch
                        }
                        _uiState.update {
                            it.copy(
                                isRefreshing = false,
                                redirectPhase = RedirectHandoffPhase.Waiting,
                                redirectTrackingNumber = successor.value,
                            )
                        }
                        if (attempt >= MAX_HANDOFF_ATTEMPTS) return@launch
                        delay(HANDOFF_RETRY_MS)
                        _uiState.update {
                            it.copy(
                                redirectPhase = RedirectHandoffPhase.Connecting,
                                isRefreshing = true,
                            )
                        }
                    }
                }
            }
        }
    }

    /** True once the new AWB has a real journey (or a concrete non-redirect status). */
    private fun handoffLooksActive(detail: ShipmentDetail): Boolean {
        if (detail.shipment.successorTrackingNumber != null) return false
        if (detail.events.isNotEmpty()) return true
        val status = detail.shipment.status
        return status != CanonicalStatus.UNKNOWN &&
            status != CanonicalStatus.REROUTED &&
            status != CanonicalStatus.CREATED
    }

    private suspend fun latestDetail(): ShipmentDetail? =
        readRepository.observeShipmentDetail(shipmentId).first()

    fun courierDisplayName(): String {
        val shipment = detail.value?.shipment ?: return ""
        return courierRegistry.find(shipment.courierId)?.displayName ?: shipment.courierId.value
    }

    /** True when live timelines aren't fetched in-app (DTDC / India Post today). */
    fun isWebsiteOnlyCourier(): Boolean {
        val shipment = detail.value?.shipment ?: return false
        val access = courierRegistry.find(shipment.courierId)?.access ?: return false
        return access != CourierAccess.DIRECT
    }

    fun websiteUrl(): String? {
        val shipment = detail.value?.shipment ?: return null
        return courierRegistry.find(shipment.courierId)
            ?.trackingWebsiteUrl(shipment.trackingNumber)
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun deleteShipment(onDeleted: () -> Unit) {
        viewModelScope.launch {
            writeRepository.deleteShipment(shipmentId)
            onDeleted()
        }
    }

    fun archiveShipment(onArchived: () -> Unit) {
        viewModelScope.launch {
            writeRepository.archiveShipment(shipmentId)
            onArchived()
        }
    }

    fun unarchiveShipment() {
        viewModelScope.launch {
            writeRepository.unarchiveShipment(shipmentId)
        }
    }

    private companion object {
        const val MAX_HANDOFF_ATTEMPTS = 4
        const val HANDOFF_RETRY_MS = 12_000L
    }
}
