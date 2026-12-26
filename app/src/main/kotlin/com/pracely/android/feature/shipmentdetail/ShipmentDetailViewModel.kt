package com.pracely.android.feature.shipmentdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pracely.android.feature.review.ReviewPrompter
import com.pracely.android.ui.component.CourierOption
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.core.notification.NotificationAccess
import com.pracely.core.notification.SystemNotifications
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierId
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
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

enum class NotificationBlock {
    NONE,

    /** "Delivery updates" is off in Pracely's own settings. */
    OFF_IN_SETTINGS,
    BLOCKED_BY_ANDROID,
}

data class DetailUiState(
    val isRefreshing: Boolean = false,
    val message: String? = null,
    val redirectPhase: RedirectHandoffPhase = RedirectHandoffPhase.None,
    val redirectTrackingNumber: String? = null,
)

@HiltViewModel
@Suppress("TooManyFunctions", "LongParameterList") // Thin UI-intent handlers; injected collaborators.
class ShipmentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val readRepository: ShipmentReadRepository,
    private val writeRepository: ShipmentWriteRepository,
    private val refreshCoordinator: RefreshCoordinator,
    private val courierRegistry: CourierRegistry,
    private val reviewPrompter: ReviewPrompter,
    preferencesRepository: UserPreferencesRepository,
    private val notificationAccess: NotificationAccess,
) : ViewModel() {

    /** Registry order = integration priority; the picker mirrors it. */
    val couriers: List<CourierOption> =
        courierRegistry.all().map { CourierOption(it.id, it.displayName) }

    private val shipmentId = ShipmentId(checkNotNull(savedStateHandle["shipmentId"]))

    val detail: StateFlow<ShipmentDetail?> = readRepository
        .observeShipmentDetail(shipmentId)
        .onEach { it?.shipment?.let(reviewPrompter::onShipmentViewed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var isLeaving = false

    /** An old notification or link can point at a package the user has deleted. */
    val isMissing: StateFlow<Boolean> = readRepository
        .observeShipmentDetail(shipmentId)
        .map { it == null && !isLeaving }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** How long this package's courier usually takes this user. Null until enough have arrived. */
    val typicalHours: StateFlow<Double?> = combine(
        readRepository.observeShipmentDetail(shipmentId),
        readRepository.observeDeliveryInsights(),
    ) { detail, insights -> insights.typicalHours(detail?.shipment?.courierId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val refreshPolicy: StateFlow<RefreshPolicy> = preferencesRepository.preferences
        .map { it.refreshPolicy }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RefreshPolicy.EVERY_30_MIN)

    private val systemNotifications = MutableStateFlow(SystemNotifications.ALLOWED)

    /** What stops notifications for every package, whatever this one's own switch says. */
    val notificationBlock: StateFlow<NotificationBlock> =
        combine(preferencesRepository.preferences, systemNotifications) { preferences, system ->
            when {
                !preferences.notificationsEnabled -> NotificationBlock.OFF_IN_SETTINGS
                system == SystemNotifications.BLOCKED -> NotificationBlock.BLOCKED_BY_ANDROID
                else -> NotificationBlock.NONE
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationBlock.NONE)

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
                        // The screen already says when a check fails, so only a tap gets an answer.
                        userInitiated && outcome is RefreshOutcome.Failed -> outcome.error.userMessage()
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

    /** The mark hid the courier's status, so ask for it again right away. */
    fun unmarkDelivered() {
        viewModelScope.launch {
            writeRepository.unmarkDelivered(shipmentId)
            if (!isWebsiteOnlyCourier()) refresh()
        }
    }

    fun rename(title: String?) {
        viewModelScope.launch {
            showFailure(writeRepository.updateTitle(shipmentId, title))
        }
    }

    fun updateNotes(notes: String) {
        viewModelScope.launch { showFailure(writeRepository.updateNotes(shipmentId, notes)) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { showFailure(writeRepository.setNotificationEnabled(shipmentId, enabled)) }
    }

    /** Android's setting can change while Pracely is in the background, so ask on every return. */
    fun refreshSystemNotifications() {
        systemNotifications.value = notificationAccess.current()
    }

    private fun showFailure(result: Outcome<Unit>) {
        if (result is Outcome.Failure) _uiState.update { it.copy(message = result.error.userMessage()) }
    }

    /** Wrong courier picked or detected: keep the package, ask the right courier instead. */
    fun changeCourier(courierId: CourierId) {
        if (courierId == detail.value?.shipment?.courierId) return
        viewModelScope.launch {
            when (val result = writeRepository.changeCourier(shipmentId, courierId)) {
                is Outcome.Failure -> {
                    _uiState.update { it.copy(message = result.error.userMessage()) }
                }
                is Outcome.Success -> {
                    // A handoff to a replacement number belonged to the old courier.
                    handoffJob?.cancel()
                    _uiState.update {
                        it.copy(redirectPhase = RedirectHandoffPhase.None, redirectTrackingNumber = null)
                    }
                    refresh()
                }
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
            ?: _uiState.value.redirectTrackingNumber?.let(TrackingNumber::of)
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

            if (!adoptRecordedSuccessor()) return@launch

            var attempt = 0
            while (isActive) {
                attempt++
                val finished = attemptHandoff(successor) || attempt >= MAX_HANDOFF_ATTEMPTS
                if (finished) return@launch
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

    /** @return false when adopting the successor failed and the handoff must stop. */
    private suspend fun adoptRecordedSuccessor(): Boolean {
        if (detail.value?.shipment?.successorTrackingNumber == null) return true
        val adopted = writeRepository.adoptSuccessorTracking(shipmentId)
        if (adopted is Outcome.Failure) {
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    redirectPhase = RedirectHandoffPhase.None,
                    message = adopted.error.userMessage(),
                )
            }
            return false
        }
        return true
    }

    /** One fetch under the new number. @return true once the successor journey is live. */
    private suspend fun attemptHandoff(successor: TrackingNumber): Boolean {
        val outcome = refreshCoordinator.refreshShipment(shipmentId, RefreshCoordinator.FORCE)
        if (outcome is RefreshOutcome.Failed) {
            val inactive = outcome.error is DomainError.NotFound || outcome.error is DomainError.Parse
            showHandoffWaiting(successor)
            _uiState.update {
                it.copy(message = if (!inactive) outcome.error.userMessage() else null)
            }
            return false
        }
        val active = latestDetail()?.let(::handoffLooksActive) == true
        if (active) {
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    redirectPhase = RedirectHandoffPhase.None,
                    redirectTrackingNumber = null,
                    message = "Now tracking ${successor.value}",
                )
            }
        } else {
            showHandoffWaiting(successor)
        }
        return active
    }

    private fun showHandoffWaiting(successor: TrackingNumber) {
        _uiState.update {
            it.copy(
                isRefreshing = false,
                redirectPhase = RedirectHandoffPhase.Waiting,
                redirectTrackingNumber = successor.value,
            )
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
        isLeaving = true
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
