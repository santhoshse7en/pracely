package com.pracely.android.feature.packages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.courier.isWebsiteOnly
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.merchant.displayLabel
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.packageDisplayTitle
import com.pracely.domain.repository.ShipmentCounts
import com.pracely.domain.repository.ShipmentFilter
import com.pracely.domain.repository.ShipmentListQuery
import com.pracely.domain.repository.ShipmentReadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PackagesUiState(
    val query: String = "",
    val filter: ShipmentFilter = ShipmentFilter.ALL,
    val category: ShoppingCategory? = null,
) {
    val isNarrowed: Boolean get() = filter != ShipmentFilter.ALL || category != null
}

@HiltViewModel
class PackagesViewModel @Inject constructor(
    private val readRepository: ShipmentReadRepository,
    private val courierRegistry: CourierRegistry,
    private val actions: PackageActions,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PackagesUiState())
    val uiState: StateFlow<PackagesUiState> = _uiState.asStateFlow()

    val undoOffers: SharedFlow<PackageUndo> = actions.undoOffers

    /**
     * The database pages by filter; search and category refine in memory. A name, shop,
     * category, order number, note, place, courier or tracking number all match.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val shipments: Flow<PagingData<Shipment>> = _uiState
        .flatMapLatest { state ->
            readRepository.observePagedShipments(ShipmentListQuery(filter = state.filter))
                .map { page -> page.filter { it.matches(state.query, state.category) } }
        }
        .cachedIn(viewModelScope)

    /**
     * How many packages a search finds; null while nothing is searched. The list loads page
     * by page, so its own size is only what has been scrolled to so far.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val resultCount: StateFlow<Int?> = _uiState
        .flatMapLatest { state ->
            if (state.query.isBlank()) {
                flowOf(null)
            } else {
                readRepository.observeAllShipments().map { all ->
                    all.count { it.isIn(state.filter) && it.matches(state.query, state.category) }
                }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), null)

    val counts: StateFlow<ShipmentCounts?> = readRepository.observeCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), null)

    /** A category that no package has any more also stops filtering the list. */
    val categoryCounts: StateFlow<Map<ShoppingCategory, Int>> = readRepository.observeCategoryCounts()
        .map { counts ->
            _uiState.update { if (it.category != null && it.category !in counts) it.copy(category = null) else it }
            counts
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), emptyMap())

    /** The couriers this person actually uses, most used first; empty when one tap would change nothing. */
    val couriers: StateFlow<List<String>> = readRepository.observeAllShipments()
        .map { all ->
            all.groupingBy { it.courierId }.eachCount().entries
                .sortedByDescending { it.value }
                .map { courierName(it.key) }
                .takeIf { it.size > 1 }
                .orEmpty()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), emptyList())

    fun courierName(id: CourierId): String = courierRegistry.find(id)?.displayName ?: id.value

    fun isWebsiteOnly(id: CourierId): Boolean = courierRegistry.isWebsiteOnly(id)

    fun setQuery(value: String) = _uiState.update { it.copy(query = value) }

    fun setFilter(value: ShipmentFilter) = _uiState.update { it.copy(filter = value) }

    fun setCategory(value: ShoppingCategory?) = _uiState.update { it.copy(category = value) }

    /** Keeps what was typed, so a search that found nothing can look everywhere. */
    fun clearFilters() = _uiState.update { PackagesUiState(query = it.query) }

    fun perform(block: suspend PackageActions.() -> Unit) {
        viewModelScope.launchOn(actions, block)
    }

    private fun Shipment.isIn(filter: ShipmentFilter): Boolean {
        val archived = archivedAtEpochMillis != null
        val finished = status.isTerminal || manualDelivered
        return when (filter) {
            ShipmentFilter.ALL -> true
            ShipmentFilter.ARCHIVED -> archived
            ShipmentFilter.FAVORITES -> isFavorite && !archived
            ShipmentFilter.COMPLETED -> finished && !archived
            ShipmentFilter.ACTIVE -> !finished && !archived
        }
    }

    private fun Shipment.matches(query: String, category: ShoppingCategory?): Boolean {
        val merchant = merchantId?.let(MerchantRegistry::find)
        if (category != null && merchant?.category != category) return false
        val wanted = query.trim()
        if (wanted.isEmpty()) return true
        return listOfNotNull(
            trackingNumber.value,
            previousTrackingNumber?.value,
            successorTrackingNumber?.value,
            title,
            packageDisplayTitle(),
            orderId,
            notes,
            lastKnownLocation,
            merchant?.displayName,
            merchant?.category?.displayLabel(),
            courierName(courierId),
        ).any { it.contains(wanted, ignoreCase = true) }
    }

    private companion object {
        const val STOP_AFTER_MS = 5_000L
    }
}

/** Runs one of the shared row actions for a view model. */
internal fun CoroutineScope.launchOn(actions: PackageActions, block: suspend PackageActions.() -> Unit) {
    launch { actions.block() }
}
