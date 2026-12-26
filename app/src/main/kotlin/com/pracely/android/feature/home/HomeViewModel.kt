package com.pracely.android.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pracely.android.feature.packages.PackageActions
import com.pracely.android.feature.packages.PackageUndo
import com.pracely.android.feature.packages.launchOn
import com.pracely.android.feature.review.ReviewPrompter
import com.pracely.android.ui.clipboard.ClipboardOffers
import com.pracely.android.ui.clipboard.ClipboardSuggestion
import com.pracely.android.ui.clipboard.CopiedItem
import com.pracely.domain.arrivals.ArrivalBoard
import com.pracely.domain.arrivals.ArrivalGroup
import com.pracely.domain.arrivals.ArrivalSection
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.courier.isWebsiteOnly
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import com.pracely.domain.result.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Everything Home shows, worked out once per change. */
data class HomeBoard(
    /** The package that matters most right now, and the part of the board it came from. */
    val lead: Shipment?,
    val leadGroup: ArrivalGroup?,
    /** The rest of what is on the way. */
    val sections: List<ArrivalSection>,
    val onTheWay: Int,
    val justArrived: List<Shipment>,
    val total: Int,
    val hasDelivered: Boolean,
)

sealed interface HomeEffect {
    data class OpenPackage(val shipmentId: String) : HomeEffect

    /** The copied text needs a decision first, such as which courier it is. */
    data class OpenAdd(val text: String) : HomeEffect

    /** Every courier answered. The time next to Refresh says so too. */
    data object Refreshed : HomeEffect

    data class Message(val text: String) : HomeEffect
}

@HiltViewModel
@Suppress("TooManyFunctions", "LongParameterList") // Thin UI-intent handlers, one per user action.
class HomeViewModel @Inject constructor(
    readRepository: ShipmentReadRepository,
    private val writeRepository: ShipmentWriteRepository,
    private val refreshCoordinator: RefreshCoordinator,
    private val courierRegistry: CourierRegistry,
    private val reviewPrompter: ReviewPrompter,
    private val clipboardOffers: ClipboardOffers,
    private val actions: PackageActions,
) : ViewModel() {

    private val now = MutableStateFlow(System.currentTimeMillis())

    /** Null until the database has answered, so an empty board is never shown by mistake. */
    val board: StateFlow<HomeBoard?> = combine(readRepository.observeAllShipments(), now, ::boardOf)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), null)

    val lastRefreshedAt: StateFlow<Long?> = readRepository.observeLastRefreshedAt()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), null)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isTrackingCopied = MutableStateFlow(false)
    val isTrackingCopied: StateFlow<Boolean> = _isTrackingCopied.asStateFlow()

    private val _effects = MutableSharedFlow<HomeEffect>()
    val effects: SharedFlow<HomeEffect> = _effects.asSharedFlow()

    val undoOffers: SharedFlow<PackageUndo> = actions.undoOffers

    /** A copied package that isn't tracked yet; null when there is nothing to offer. */
    val clipboardOffer: StateFlow<ClipboardSuggestion?> = clipboardOffers.current

    fun courierName(id: CourierId): String = courierRegistry.find(id)?.displayName ?: id.value

    fun isWebsiteOnly(id: CourierId): Boolean = courierRegistry.isWebsiteOnly(id)

    /** "Today" turns into "Tomorrow" at midnight even if nothing else changes. */
    fun onTimePassed(nowEpochMillis: Long = System.currentTimeMillis()) {
        now.value = nowEpochMillis
    }

    /** Called while Home is in front. */
    suspend fun checkClipboard(copied: CopiedItem?) = clipboardOffers.check(copied)

    fun dismissClipboardOffer() = clipboardOffers.dismiss()

    /** One tap from a copied number to its package, unless the courier isn't certain. */
    fun trackCopied() {
        val offer = clipboardOffer.value ?: return
        if (!_isTrackingCopied.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val courierId = offer.courierId
                if (courierId == null) {
                    clipboardOffers.dismiss()
                    _effects.emit(HomeEffect.OpenAdd(offer.text))
                } else {
                    addCopied(offer, courierId)
                }
            } finally {
                _isTrackingCopied.value = false
            }
        }
    }

    private suspend fun addCopied(offer: ClipboardSuggestion, courierId: CourierId) {
        val result = writeRepository.addShipment(
            trackingNumber = offer.trackingNumber,
            courierId = courierId,
            title = offer.title?.trim()?.ifBlank { null },
            merchantId = offer.merchantId,
            orderId = offer.orderId,
            promisedArrivalEpochMillis = offer.promisedArrivalEpochMillis,
        )
        when (result) {
            is Outcome.Failure -> _effects.emit(HomeEffect.Message(result.error.userMessage()))
            is Outcome.Success -> {
                clipboardOffers.dismiss()
                _effects.emit(HomeEffect.OpenPackage(result.value.value))
            }
        }
    }

    suspend fun consumeDueReviewPrompt(): Boolean = reviewPrompter.consumeDuePrompt()

    fun onReviewPromptLaunched() {
        viewModelScope.launch { reviewPrompter.onPromptLaunched() }
    }

    fun perform(block: suspend PackageActions.() -> Unit) {
        viewModelScope.launchOn(actions, block)
    }

    fun refreshAll() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                // Throttled: shipments touched within the last minute are skipped, so
                // repeated refreshes can't hammer courier endpoints.
                val results = refreshCoordinator.refreshActiveShipments(
                    minFreshnessMillis = RefreshCoordinator.MANUAL_ALL_MIN_INTERVAL_MS,
                )
                refreshFeedback(results)?.let { _effects.emit(it) }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /** Claims success only when a courier answered and none failed. */
    private fun refreshFeedback(results: List<Pair<ShipmentId, RefreshOutcome>>): HomeEffect? {
        // Nothing to refresh: stop quietly.
        if (results.isEmpty()) return null
        val outcomes = results.map { it.second }
        val skipped = outcomes.count { it is RefreshOutcome.Skipped }
        // Website-only couriers can't refresh in-app; that isn't a connection problem.
        val failed = outcomes.count { it is RefreshOutcome.Failed && it.error !is DomainError.Unsupported }
        val updated = outcomes.count { it is RefreshOutcome.Updated || it is RefreshOutcome.Unchanged }
        return when {
            failed > 0 && updated + skipped > 0 -> HomeEffect.Message(
                listOf(updated to "updated", failed to "failed", skipped to "skipped")
                    .filter { (count, _) -> count > 0 }
                    .joinToString { (count, label) -> "$count $label" },
            )
            failed > 0 -> HomeEffect.Message("Couldn't reach couriers — try again soon")
            updated > 0 -> HomeEffect.Refreshed
            // Tried within the last minute, or the courier asked us to slow down.
            skipped > 0 -> HomeEffect.Message("Already checked recently — try again in a few minutes")
            else -> HomeEffect.Message("These packages update on the courier's website")
        }
    }

    private fun boardOf(shipments: List<Shipment>, nowEpochMillis: Long): HomeBoard {
        val sections = ArrivalBoard.build(shipments, nowEpochMillis)
        val first = sections.firstOrNull()
        val lead = first?.shipments?.firstOrNull()
        return HomeBoard(
            lead = lead,
            leadGroup = first?.group,
            sections = sections
                .map { section -> section.copy(shipments = section.shipments.filter { it.id != lead?.id }) }
                .filter { it.shipments.isNotEmpty() },
            onTheWay = sections.sumOf { it.shipments.size },
            justArrived = ArrivalBoard.justArrived(shipments, nowEpochMillis),
            total = shipments.size,
            hasDelivered = shipments.any { it.manualDelivered || it.status == CanonicalStatus.DELIVERED },
        )
    }

    private companion object {
        const val STOP_AFTER_MS = 5_000L
    }
}
