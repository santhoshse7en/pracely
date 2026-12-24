package com.pracely.android.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.pracely.android.feature.review.ReviewPrompter
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.merchant.displayLabel
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.packageDisplayTitle
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.repository.ShipmentCounts
import com.pracely.domain.repository.ShipmentFilter
import com.pracely.domain.repository.ShipmentListQuery
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.RefreshOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val filter: ShipmentFilter = ShipmentFilter.ACTIVE,
    val isRefreshing: Boolean = false,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val categoryFilter: ShoppingCategory? = null,
)

/** Quiet success signal for the home freshness card — never a snackbar. */
data class HomeRefreshPulse(
    val courierNames: List<String>,
    val atEpochMillis: Long = System.currentTimeMillis(),
)

@Suppress("TooManyFunctions") // Thin UI-intent handlers, one per user action.
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val readRepository: ShipmentReadRepository,
    private val writeRepository: ShipmentWriteRepository,
    private val refreshCoordinator: RefreshCoordinator,
    private val courierRegistry: CourierRegistry,
    private val reviewPrompter: ReviewPrompter,
) : ViewModel() {

    fun courierDisplayName(id: CourierId): String =
        courierRegistry.find(id)?.displayName ?: id.value

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** Success → animate the freshness footer. Failures → short error snackbar only. */
    private val _refreshPulse = MutableSharedFlow<HomeRefreshPulse>()
    val refreshPulse: SharedFlow<HomeRefreshPulse> = _refreshPulse.asSharedFlow()

    private val _refreshError = MutableSharedFlow<String>()
    val refreshError: SharedFlow<String> = _refreshError.asSharedFlow()

    /** Just-deleted shipments with their timeline, so the UI can offer Undo. */
    private val _deletedShipments = MutableSharedFlow<ShipmentDetail>()
    val deletedShipments: SharedFlow<ShipmentDetail> = _deletedShipments.asSharedFlow()

    private val filter = MutableStateFlow(ShipmentFilter.ACTIVE)
    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<ShoppingCategory?>(null)
    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    /** Popular courier chips for the empty search surface. */
    fun searchCourierSuggestions(): List<String> {
        val preferred = listOf(
            "Blue Dart",
            "Delhivery",
            "Trackon",
            "Xpressbees",
            "Ekart",
            "Shadowfax",
        )
        val available = courierRegistry.all().map { it.displayName }.toSet()
        return preferred.filter { it in available }.ifEmpty {
            courierRegistry.all().map { it.displayName }.take(6)
        }
    }

    /**
     * DB pages by lifecycle filter; search and category refine in memory.
     * Search is merchant-first: merchant name, category, product title, order
     * ID, courier, and tracking number all match ("nykaa" → all Nykaa orders,
     * "beauty" → all beauty deliveries). It covers every shipment, whatever tab or
     * category chip is selected on the list behind it. Client-scale data (hundreds of rows)
     * makes PagingData.filter the simple, correct tool.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val shipments: Flow<PagingData<Shipment>> =
        combine(filter, searchQuery, categoryFilter, ::Triple)
            .flatMapLatest { (f, query, category) ->
                val searching = query.isNotBlank()
                val scope = if (searching) ShipmentFilter.ALL else f
                val chip = category.takeUnless { searching }
                readRepository.observePagedShipments(ShipmentListQuery(filter = scope))
                    .map { paging -> paging.filter { matches(it, query, chip) } }
            }
            .cachedIn(viewModelScope)

    /** Live badge counts for filter chips and the greeting header. */
    val counts: StateFlow<ShipmentCounts> = readRepository.observeCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShipmentCounts())

    val lastRefreshedAt: StateFlow<Long?> = readRepository.observeLastRefreshedAt()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Shipments per shopping category. The chip row only earns its place once
     * deliveries span at least two categories — before that it's visual noise.
     * A vanished category also clears any stale filter selection.
     */
    val categoryCounts: StateFlow<Map<ShoppingCategory, Int>> =
        readRepository.observeCategoryCounts()
            .map { countsByCategory ->
                val current = categoryFilter.value
                if (current != null && current !in countsByCategory) setCategoryFilter(null)
                countsByCategory
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    suspend fun consumeDueReviewPrompt(): Boolean = reviewPrompter.consumeDuePrompt()

    fun onReviewPromptLaunched() {
        viewModelScope.launch { reviewPrompter.onPromptLaunched() }
    }

    fun setFilter(value: ShipmentFilter) {
        filter.value = value
        _uiState.update { it.copy(filter = value) }
    }

    fun setSearchQuery(value: String) {
        searchQuery.value = value
        _uiState.update { it.copy(searchQuery = value) }
    }

    /** Remember a committed query for the empty-state suggestion chips. */
    fun rememberSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        _recentSearches.update { current ->
            (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) })
                .take(MAX_RECENT_SEARCHES)
        }
    }

    fun openSearch() {
        _uiState.update { it.copy(isSearchVisible = true) }
    }

    fun closeSearch() {
        searchQuery.value = ""
        _uiState.update { it.copy(isSearchVisible = false, searchQuery = "") }
    }

    fun setCategoryFilter(value: ShoppingCategory?) {
        categoryFilter.value = value
        _uiState.update { it.copy(categoryFilter = value) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            try {
                // Throttled: shipments touched within the last minute are skipped, so
                // repeated pull-to-refresh can't hammer courier endpoints.
                val results = refreshCoordinator.refreshActiveShipments(
                    minFreshnessMillis = RefreshCoordinator.MANUAL_ALL_MIN_INTERVAL_MS,
                )
                when (val feedback = refreshFeedback(results)) {
                    is RefreshFeedback.Pulse -> _refreshPulse.emit(feedback.pulse)
                    is RefreshFeedback.Error -> _refreshError.emit(feedback.message)
                    null -> Unit
                }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun updateTitle(shipment: Shipment, title: String?) {
        viewModelScope.launch {
            writeRepository.updateTitle(shipment.id, title?.trim()?.takeIf { it.isNotEmpty() })
        }
    }

    fun toggleFavorite(shipment: Shipment) {
        viewModelScope.launch {
            writeRepository.setFavorite(shipment.id, !shipment.isFavorite)
        }
    }

    fun deleteShipment(shipment: Shipment) {
        viewModelScope.launch {
            // Captured first: deleting the row also removes its timeline.
            val detail = readRepository.observeShipmentDetail(shipment.id).first()
            writeRepository.deleteShipment(shipment.id)
            detail?.let { _deletedShipments.emit(it) }
        }
    }

    fun undoDelete(detail: ShipmentDetail) {
        viewModelScope.launch {
            writeRepository.importShipmentDetails(listOf(detail))
        }
    }

    fun markDelivered(shipment: Shipment) {
        viewModelScope.launch {
            writeRepository.markDeliveredLocally(shipment.id)
        }
    }

    fun archiveShipment(shipment: Shipment) {
        viewModelScope.launch {
            writeRepository.archiveShipment(shipment.id)
        }
    }

    fun unarchiveShipment(shipment: Shipment) {
        viewModelScope.launch {
            writeRepository.unarchiveShipment(shipment.id)
        }
    }

    private suspend fun refreshFeedback(
        results: List<Pair<ShipmentId, RefreshOutcome>>,
    ): RefreshFeedback? {
        // Empty inbox: stop the spinner quietly — no friction.
        if (results.isEmpty()) return null
        val failures = results.map { it.second }.filterIsInstance<RefreshOutcome.Failed>()
        if (failures.size == results.size) {
            // Website-only couriers can't refresh in-app; that isn't a connection problem.
            val websiteOnly = failures.all { it.error is DomainError.Unsupported }
            return RefreshFeedback.Error(
                if (websiteOnly) {
                    "These packages update on the courier's website"
                } else {
                    "Couldn't reach couriers — try again soon"
                },
            )
        }
        val courierNames = results
            .filter { it.second !is RefreshOutcome.Skipped && it.second !is RefreshOutcome.Failed }
            .mapNotNull { (id, _) -> readRepository.getShipment(id)?.courierId }
            .distinct()
            .map { courierDisplayName(it) }
            .ifEmpty {
                // All skipped / unchanged — still name couriers from the batch.
                results.mapNotNull { (id, _) -> readRepository.getShipment(id)?.courierId }
                    .distinct()
                    .map { courierDisplayName(it) }
            }
        return RefreshFeedback.Pulse(HomeRefreshPulse(courierNames = courierNames))
    }

    private sealed interface RefreshFeedback {
        data class Pulse(val pulse: HomeRefreshPulse) : RefreshFeedback
        data class Error(val message: String) : RefreshFeedback
    }

    private fun matches(shipment: Shipment, query: String, category: ShoppingCategory?): Boolean {
        val merchant = shipment.merchantId?.let(MerchantRegistry::find)
        if (category != null && merchant?.category != category) return false

        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return listOfNotNull(
            shipment.trackingNumber.value,
            shipment.previousTrackingNumber?.value,
            shipment.successorTrackingNumber?.value,
            shipment.title,
            shipment.packageDisplayTitle(),
            shipment.orderId,
            shipment.notes,
            shipment.lastKnownLocation,
            merchant?.displayName,
            merchant?.category?.displayLabel(),
            courierDisplayName(shipment.courierId),
        ).any { it.lowercase().contains(q) }
    }

    private companion object {
        const val MAX_RECENT_SEARCHES = 5
    }
}
