package com.pracely.android.testing

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.repository.ShipmentCounts
import com.pracely.domain.repository.ShipmentFilter
import com.pracely.domain.repository.ShipmentListQuery
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

class FakeShipmentWriteRepository : ShipmentWriteRepository {
    var addResult: Outcome<ShipmentId> = Outcome.Success(ShipmentId("new-id"))
    val added = mutableListOf<Pair<TrackingNumber, CourierId>>()
    val addedArrivals = mutableListOf<Long?>()
    val favoriteChanges = mutableListOf<Pair<ShipmentId, Boolean>>()
    val titleChanges = mutableListOf<Pair<ShipmentId, String?>>()
    val noteChanges = mutableListOf<Pair<ShipmentId, String?>>()
    var updateNotesResult: Outcome<Unit> = Outcome.Success(Unit)
    val notificationChanges = mutableListOf<Pair<ShipmentId, Boolean>>()
    val courierChanges = mutableListOf<Pair<ShipmentId, CourierId>>()
    var changeCourierResult: Outcome<Unit> = Outcome.Success(Unit)
    val deleted = mutableListOf<ShipmentId>()
    var markDeliveredResult: Outcome<Unit> = Outcome.Success(Unit)
    val unmarkedDelivered = mutableListOf<Pair<ShipmentId, Shipment?>>()
    val unarchived = mutableListOf<Pair<ShipmentId, Shipment?>>()
    val imported = mutableListOf<ShipmentDetail>()
    val adoptCalls = mutableListOf<ShipmentId>()
    var adoptResult: Outcome<TrackingNumber> = Outcome.Success(TrackingNumber("10000000001"))
    var onAdopt: ((ShipmentId) -> Unit)? = null

    override suspend fun addShipment(
        trackingNumber: TrackingNumber,
        courierId: CourierId,
        title: String?,
        merchantId: com.pracely.domain.merchant.MerchantId?,
        orderId: String?,
        promisedArrivalEpochMillis: Long?,
    ): Outcome<ShipmentId> {
        addedArrivals += promisedArrivalEpochMillis
        added += trackingNumber to courierId
        return addResult
    }

    override suspend fun updateNotes(id: ShipmentId, notes: String?): Outcome<Unit> {
        noteChanges += id to notes
        return updateNotesResult
    }

    override suspend fun updateTitle(id: ShipmentId, title: String?): Outcome<Unit> {
        titleChanges += id to title
        return Outcome.Success(Unit)
    }

    override suspend fun adoptSuccessorTracking(id: ShipmentId): Outcome<TrackingNumber> {
        adoptCalls += id
        onAdopt?.invoke(id)
        return adoptResult
    }

    override suspend fun changeCourier(id: ShipmentId, courierId: CourierId): Outcome<Unit> {
        courierChanges += id to courierId
        return changeCourierResult
    }

    override suspend fun setFavorite(id: ShipmentId, favorite: Boolean): Outcome<Unit> {
        favoriteChanges += id to favorite
        return Outcome.Success(Unit)
    }

    override suspend fun setNotificationEnabled(id: ShipmentId, enabled: Boolean): Outcome<Unit> {
        notificationChanges += id to enabled
        return Outcome.Success(Unit)
    }

    override suspend fun markDeliveredLocally(id: ShipmentId): Outcome<Unit> = markDeliveredResult

    override suspend fun unmarkDelivered(id: ShipmentId, before: Shipment?): Outcome<Unit> {
        unmarkedDelivered += id to before
        return Outcome.Success(Unit)
    }

    override suspend fun archiveShipment(id: ShipmentId): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun unarchiveShipment(id: ShipmentId, before: Shipment?): Outcome<Unit> {
        unarchived += id to before
        return Outcome.Success(Unit)
    }

    override suspend fun deleteShipment(id: ShipmentId): Outcome<Unit> {
        deleted += id
        return Outcome.Success(Unit)
    }

    override suspend fun deleteCompletedOlderThan(cutoffEpochMillis: Long): Outcome<Int> =
        Outcome.Success(0)

    override suspend fun clearAll(): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun importShipmentDetails(
        details: List<ShipmentDetail>,
    ): Outcome<com.pracely.domain.repository.ImportBackupResult> {
        imported += details
        return Outcome.Success(
            com.pracely.domain.repository.ImportBackupResult(
                imported = details.size,
                skippedDuplicates = 0,
            ),
        )
    }
}

class FakeShipmentReadRepository : ShipmentReadRepository {
    val detailFlow = MutableStateFlow<ShipmentDetail?>(null)

    /** What each list filter would return from the database. */
    val shipmentsByFilter = mutableMapOf<ShipmentFilter, List<Shipment>>()

    override fun observePagedShipments(query: ShipmentListQuery): Flow<PagingData<Shipment>> =
        flowOf(PagingData.from(shipmentsByFilter[query.filter].orEmpty(), fullyLoaded))

    override fun observeAllShipments(): Flow<List<Shipment>> =
        flowOf(shipmentsByFilter[ShipmentFilter.ALL].orEmpty())

    private val fullyLoaded = LoadState.NotLoading(endOfPaginationReached = true)
        .let { LoadStates(refresh = it, prepend = it, append = it) }

    override fun observeShipment(id: ShipmentId): Flow<Shipment?> =
        MutableStateFlow(detailFlow.value?.shipment)

    override fun observeShipmentDetail(id: ShipmentId): Flow<ShipmentDetail?> = detailFlow

    override suspend fun getShipment(id: ShipmentId): Shipment? = detailFlow.value?.shipment

    override suspend fun findByTrackingNumber(
        trackingNumber: TrackingNumber,
        courierId: CourierId?,
    ): Shipment? = shipmentsByFilter[ShipmentFilter.ALL].orEmpty()
        .firstOrNull { it.trackingNumber == trackingNumber && (courierId == null || it.courierId == courierId) }

    override fun observeCounts(): Flow<ShipmentCounts> = countsFlow

    override fun observeCategoryCounts(): Flow<Map<ShoppingCategory, Int>> = categoryCountsFlow

    override fun observeDeliveryInsights(): Flow<com.pracely.domain.insights.DeliveryInsights> =
        MutableStateFlow(
            com.pracely.domain.insights.DeliveryInsights(
                totalShipments = 0,
                deliveredCount = 0,
                activeCount = 0,
                archivedCount = 0,
                medianDeliveryHours = null,
                averageDeliveryHours = null,
                courierStats = emptyList(),
                favoriteCourierId = null,
                favoriteCourierName = null,
                hasRichInsights = false,
                fastestDeliveryHours = null,
                slowestDeliveryHours = null,
                citiesVisited = 0,
                hubsVisited = 0,
                airportsVisited = 0,
                recentJourneyLabels = emptyList(),
            ),
        )

    override suspend fun listInsightShipments(): List<com.pracely.domain.insights.InsightShipmentInput> =
        insightShipments

    override fun observeLastRefreshedAt(): Flow<Long?> = flowOf(null)

    override suspend fun listAllShipmentDetails(): List<ShipmentDetail> =
        detailFlow.value?.let { listOf(it) } ?: emptyList()

    var insightShipments = emptyList<com.pracely.domain.insights.InsightShipmentInput>()
    val countsFlow = MutableStateFlow(ShipmentCounts())
    val categoryCountsFlow = MutableStateFlow(emptyMap<ShoppingCategory, Int>())
}

class RecordingRefreshCoordinator : RefreshCoordinator {
    val singleRefreshes = mutableListOf<Pair<ShipmentId, Long>>()
    val batchRefreshes = mutableListOf<Long>()
    var nextOutcome: RefreshOutcome = RefreshOutcome.Unchanged
    var batchResults: List<Pair<ShipmentId, RefreshOutcome>> = emptyList()

    override suspend fun refreshShipment(id: ShipmentId, minFreshnessMillis: Long): RefreshOutcome {
        singleRefreshes += id to minFreshnessMillis
        return nextOutcome
    }

    override suspend fun refreshActiveShipments(
        minFreshnessMillis: Long,
    ): List<Pair<ShipmentId, RefreshOutcome>> {
        batchRefreshes += minFreshnessMillis
        return batchResults
    }
}

class FakeUserPreferencesRepository : com.pracely.core.datastore.UserPreferencesRepository {
    private val prefs = MutableStateFlow(com.pracely.core.datastore.UserPreferences())
    override val preferences = prefs

    override suspend fun setThemeMode(mode: com.pracely.core.datastore.ThemeMode) = Unit
    override suspend fun setDynamicColor(enabled: Boolean) = Unit
    override suspend fun setRefreshPolicy(policy: com.pracely.core.datastore.RefreshPolicy) = Unit
    override suspend fun setAutoDeletePolicy(policy: com.pracely.core.datastore.AutoDeletePolicy) =
        Unit
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationTopicEnabled(
        topic: com.pracely.core.notification.NotificationTopic,
        enabled: Boolean,
    ) = Unit
    override suspend fun setLockScreenNotificationMode(
        mode: com.pracely.core.datastore.LockScreenNotificationMode,
    ) = Unit

    private var lastReviewPromptAt: Long? = null
    override suspend fun lastReviewPromptAt(): Long? = lastReviewPromptAt
    override suspend fun setLastReviewPromptAt(epochMillis: Long) {
        lastReviewPromptAt = epochMillis
    }
}
