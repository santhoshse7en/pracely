package com.pracely.core.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import androidx.room.withTransaction
import com.pracely.core.database.PracelyDatabase
import com.pracely.core.database.dao.ShipmentDao
import com.pracely.core.database.dao.TrackingEventDao
import com.pracely.core.database.entity.ShipmentEntity
import com.pracely.core.database.entity.TrackingEventEntity
import com.pracely.core.database.mapper.toDomain
import com.pracely.core.database.mapper.toEntity
import com.pracely.core.notification.NotificationDispatcher
import com.pracely.core.notification.NotificationPolicy
import com.pracely.domain.courier.CourierProvider
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.insights.DeliveryInsights
import com.pracely.domain.insights.DeliveryInsightsBuilder
import com.pracely.domain.insights.InsightShipmentInput
import com.pracely.domain.intelligence.EventSignal
import com.pracely.domain.intelligence.ShipmentIntelligence
import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.notification.FriendlyNotificationCopy
import com.pracely.domain.repository.ImportBackupResult
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.repository.ShipmentCounts
import com.pracely.domain.repository.ShipmentListQuery
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@Suppress("TooManyFunctions") // Mirrors ShipmentReadRepository 1:1.
class ShipmentReadRepositoryImpl @Inject constructor(
    private val shipmentDao: ShipmentDao,
    private val trackingEventDao: TrackingEventDao,
    private val courierRegistry: CourierRegistry,
) : ShipmentReadRepository {

    override fun observePagedShipments(query: ShipmentListQuery): Flow<PagingData<Shipment>> {
        return Pager(
            config = PagingConfig(pageSize = 30, enablePlaceholders = false),
            pagingSourceFactory = { shipmentDao.pagingSource(query.filter.name) },
        ).flow.map { paging -> paging.map { it.toDomain() } }
    }

    override fun observeAllShipments(): Flow<List<Shipment>> =
        shipmentDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeShipment(id: ShipmentId): Flow<Shipment?> =
        shipmentDao.observeById(id.value).map { it?.toDomain() }

    override fun observeShipmentDetail(id: ShipmentId): Flow<ShipmentDetail?> =
        combine(
            shipmentDao.observeById(id.value),
            trackingEventDao.observeForShipment(id.value),
        ) { shipment, events ->
            shipment?.toDomain()?.let { s ->
                ShipmentDetail(s, events.map { it.toDomain() })
            }
        }

    override suspend fun getShipment(id: ShipmentId): Shipment? =
        shipmentDao.getById(id.value)?.toDomain()

    override suspend fun findByTrackingNumber(
        trackingNumber: TrackingNumber,
        courierId: CourierId?,
    ): Shipment? =
        shipmentDao.findByTracking(trackingNumber.value, courierId?.value)?.toDomain()

    override fun observeCategoryCounts(): Flow<Map<ShoppingCategory, Int>> =
        shipmentDao.observeMerchantCounts().map { rows ->
            rows.mapNotNull { row ->
                MerchantRegistry.find(MerchantId(row.merchantId))?.category?.let { it to row.count }
            }.groupingBy { it.first }
                .fold(0) { acc, (_, count) -> acc + count }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCounts(): Flow<ShipmentCounts> =
        combine(
            combine(
                shipmentDao.observeActiveCount(),
                shipmentDao.observeCompletedCount(),
                shipmentDao.observeFavoriteCount(),
                shipmentDao.observeArchivedCount(),
                currentDayMillis().flatMapLatest { shipmentDao.observeArrivingBetween(it.first, it.last) },
            ) { active, completed, favorites, archived, arrivingToday ->
                ShipmentCounts(
                    active = active,
                    completed = completed,
                    favorites = favorites,
                    archived = archived,
                    arrivingToday = arrivingToday,
                )
            },
            shipmentDao.observeReturningCount(),
        ) { counts, returning ->
            counts.copy(returning = returning)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeDeliveryInsights(): Flow<DeliveryInsights> =
        shipmentDao.observeAll().mapLatest { entities ->
            val names = courierRegistry.all().associate { it.id to it.displayName }
            val inputs = entities.map { entity ->
                val events = trackingEventDao.forShipment(entity.id)
                entity.toInsightInput(events)
            }
            DeliveryInsightsBuilder.build(
                shipments = inputs,
                courierNames = names,
            )
        }

    override suspend fun listInsightShipments(): List<InsightShipmentInput> =
        shipmentDao.listAll().map { it.toInsightInput() }

    override fun observeLastRefreshedAt(): Flow<Long?> = shipmentDao.observeMaxLastRefreshedAt()

    override suspend fun listAllShipmentDetails(): List<ShipmentDetail> =
        shipmentDao.listAll().map { entity ->
            ShipmentDetail(
                shipment = entity.toDomain(),
                events = trackingEventDao.forShipment(entity.id).map { it.toDomain() },
            )
        }
}

private fun ShipmentEntity.toInsightInput(events: List<TrackingEventEntity> = emptyList()) =
    InsightShipmentInput(
        courierId = CourierId(courierId),
        status = runCatching { CanonicalStatus.valueOf(canonicalStatus) }
            .getOrDefault(CanonicalStatus.UNKNOWN),
        createdAtEpochMillis = createdAt,
        deliveredAtEpochMillis = deliveredAt,
        archived = archivedAt != null,
        manualDelivered = manualDelivered,
        lastActivityEpochMillis = maxOf(updatedAt, events.maxOfOrNull { it.receivedAt } ?: 0L),
        eventLocations = events.mapNotNull { it.location?.trim()?.takeIf { loc -> loc.isNotEmpty() } },
    )

@Singleton
@Suppress("TooManyFunctions") // Mirrors ShipmentWriteRepository 1:1.
class ShipmentWriteRepositoryImpl @Inject constructor(
    private val database: PracelyDatabase,
    private val shipmentDao: ShipmentDao,
    private val trackingEventDao: TrackingEventDao,
) : ShipmentWriteRepository {

    @Suppress("ReturnCount") // Duplicate paths (exact / successor / previous) are intentional.
    override suspend fun addShipment(
        trackingNumber: TrackingNumber,
        courierId: CourierId,
        title: String?,
        merchantId: MerchantId?,
        orderId: String?,
        promisedArrivalEpochMillis: Long?,
    ): Outcome<ShipmentId> {
        if (trackingNumber.value.isBlank()) {
            return Outcome.Failure(DomainError.Validation("Enter a tracking number"))
        }
        val now = System.currentTimeMillis()
        val id = ShipmentId(UUID.randomUUID().toString())
        val entity = Shipment(
            id = id,
            trackingNumber = trackingNumber,
            courierId = courierId,
            title = title?.trim()?.ifBlank { null },
            merchantId = merchantId,
            orderId = orderId?.trim()?.ifBlank { null },
            successorTrackingNumber = null,
            previousTrackingNumber = null,
            status = CanonicalStatus.UNKNOWN,
            etaEpochMillis = promisedArrivalEpochMillis,
            isFavorite = false,
            notes = null,
            lastRefreshedAtEpochMillis = null,
            lastAttemptAtEpochMillis = null,
            lastErrorCode = null,
            lastErrorMessage = null,
            contentFingerprint = null,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
            deliveredAtEpochMillis = null,
            notificationEnabled = true,
            manualDelivered = false,
            archivedAtEpochMillis = null,
        ).toEntity()

        // A replacement AWB must never spawn a second card: if another shipment
        // already owns this number as successor or previous, fold into it.
        shipmentDao.findBySuccessor(courierId.value, trackingNumber.value)?.let {
            return alreadyTracked(it.id, promisedArrivalEpochMillis)
        }
        shipmentDao.findByPrevious(courierId.value, trackingNumber.value)?.let {
            return alreadyTracked(it.id, promisedArrivalEpochMillis)
        }

        // The unique index is case-sensitive, so it misses numbers older versions saved in small letters.
        shipmentDao.findByTracking(trackingNumber.value, courierId.value)?.let {
            return alreadyTracked(it.id, promisedArrivalEpochMillis)
        }

        // IGNORE + unique (courier_id, tracking_number) index resolves duplicate races
        // atomically: -1 means the shipment already exists, so return the existing id.
        val rowId = shipmentDao.insert(entity)
        if (rowId == -1L) {
            val existing = shipmentDao.findByTracking(trackingNumber.value, courierId.value)
                ?: return Outcome.Failure(DomainError.Unknown("Couldn't save shipment"))
            return alreadyTracked(existing.id, promisedArrivalEpochMillis)
        }
        return Outcome.Success(id)
    }

    private suspend fun alreadyTracked(id: String, promisedArrivalEpochMillis: Long?): Outcome<ShipmentId> {
        promisedArrivalEpochMillis?.let { shipmentDao.setPromisedArrival(id, it) }
        return Outcome.Success(ShipmentId(id))
    }

    override suspend fun updateNotes(id: ShipmentId, notes: String?): Outcome<Unit> =
        requireRow(
            shipmentDao.setNotes(
                id.value,
                notes?.trim()?.ifBlank { null }?.take(ShipmentWriteRepository.MAX_NOTES_LENGTH),
            ),
        )

    override suspend fun updateTitle(id: ShipmentId, title: String?): Outcome<Unit> =
        requireRow(shipmentDao.setTitle(id.value, title?.trim()?.ifBlank { null }?.take(MAX_TITLE_LENGTH)))

    override suspend fun adoptSuccessorTracking(id: ShipmentId): Outcome<TrackingNumber> {
        val existing = shipmentDao.getById(id.value)
            ?: return Outcome.Failure(DomainError.NotFound("Shipment not found"))
        val successor = existing.successorTrackingNumber
            ?: return Outcome.Failure(DomainError.Validation("No replacement tracking number to adopt"))

        database.withTransaction {
            // If the user already added the successor as its own card, fold it
            // away so Home never shows two rows for one consignment.
            shipmentDao.findByTracking(successor, existing.courierId)?.let { duplicate ->
                if (duplicate.id != existing.id) {
                    shipmentDao.delete(duplicate.id)
                }
            }
            // Old AWB scans must not linger — timeline/map rebuild from the new waybill.
            trackingEventDao.deleteForShipment(existing.id)
            shipmentDao.adoptTrackingNumber(
                id = existing.id,
                newTrackingNumber = successor,
                previousTrackingNumber = existing.trackingNumber,
                updatedAt = System.currentTimeMillis(),
            )
        }
        return Outcome.Success(TrackingNumber(successor))
    }

    override suspend fun changeCourier(id: ShipmentId, courierId: CourierId): Outcome<Unit> =
        database.withTransaction {
            val existing = shipmentDao.getById(id.value)
            when {
                existing == null -> Outcome.Failure(DomainError.NotFound("Shipment not found"))
                existing.courierId == courierId.value -> Outcome.Success(Unit)
                shipmentDao.findByTracking(existing.trackingNumber, courierId.value) != null ->
                    Outcome.Failure(
                        DomainError.Validation("You're already tracking this number with that courier"),
                    )
                else -> {
                    trackingEventDao.deleteForShipment(existing.id)
                    requireRow(
                        shipmentDao.changeCourier(existing.id, courierId.value, System.currentTimeMillis()),
                    )
                }
            }
        }

    override suspend fun setFavorite(id: ShipmentId, favorite: Boolean): Outcome<Unit> =
        requireRow(shipmentDao.setFavorite(id.value, favorite))

    override suspend fun setNotificationEnabled(id: ShipmentId, enabled: Boolean): Outcome<Unit> =
        requireRow(shipmentDao.setNotificationEnabled(id.value, enabled))

    override suspend fun markDeliveredLocally(id: ShipmentId): Outcome<Unit> =
        requireRow(shipmentDao.markDeliveredLocally(id.value, System.currentTimeMillis()))

    override suspend fun unmarkDelivered(id: ShipmentId, before: Shipment?): Outcome<Unit> =
        requireRow(
            if (before != null) {
                shipmentDao.unmarkDelivered(
                    id = id.value,
                    status = before.status.name,
                    deliveredAt = before.deliveredAtEpochMillis,
                    updatedAt = before.updatedAtEpochMillis,
                )
            } else {
                shipmentDao.unmarkDelivered(
                    id = id.value,
                    status = latestScanStatus(id),
                    deliveredAt = null,
                    updatedAt = System.currentTimeMillis(),
                )
            },
        )

    /** The next refresh corrects this if the courier has moved on. */
    private suspend fun latestScanStatus(id: ShipmentId): String {
        val scans = trackingEventDao.forShipment(id.value).map { it.toDomain() }
        val latest = scans.lastOrNull { it.eventTimeEpochMillis != null } ?: scans.lastOrNull()
        val status = latest?.status ?: CanonicalStatus.UNKNOWN
        val insight = ShipmentIntelligence.detect(status, scans.map { EventSignal(it.status, it.description) })
        return (insight?.canonicalOverride ?: status).name
    }

    override suspend fun archiveShipment(id: ShipmentId): Outcome<Unit> {
        val now = System.currentTimeMillis()
        return requireRow(shipmentDao.setArchivedAt(id.value, archivedAt = now, updatedAt = now))
    }

    override suspend fun unarchiveShipment(id: ShipmentId, before: Shipment?): Outcome<Unit> {
        val updatedAt = before?.updatedAtEpochMillis ?: System.currentTimeMillis()
        return requireRow(shipmentDao.setArchivedAt(id.value, archivedAt = null, updatedAt = updatedAt))
    }

    override suspend fun deleteShipment(id: ShipmentId): Outcome<Unit> {
        // Foreign key ON DELETE CASCADE removes the timeline.
        shipmentDao.delete(id.value)
        return Outcome.Success(Unit)
    }

    override suspend fun deleteCompletedOlderThan(cutoffEpochMillis: Long): Outcome<Int> =
        Outcome.Success(shipmentDao.deleteCompletedOlderThan(cutoffEpochMillis))

    override suspend fun clearAll(): Outcome<Unit> {
        shipmentDao.clearAll()
        return Outcome.Success(Unit)
    }

    override suspend fun importShipmentDetails(
        details: List<ShipmentDetail>,
    ): Outcome<ImportBackupResult> {
        var imported = 0
        var skipped = 0
        database.withTransaction {
            for (detail in details) {
                val shipment = detail.shipment
                val existing = shipmentDao.findByTracking(
                    trackingNumber = shipment.trackingNumber.value,
                    courierId = shipment.courierId.value,
                )
                val alreadySaved = existing != null || shipmentDao.insert(shipment.toEntity()) == -1L
                if (alreadySaved) {
                    skipped++
                    continue
                }
                if (detail.events.isNotEmpty()) {
                    trackingEventDao.insertAll(
                        detail.events.map { event ->
                            TrackingEventEntity(
                                id = event.id,
                                shipmentId = shipment.id.value,
                                eventTime = event.eventTimeEpochMillis,
                                receivedAt = event.receivedAtEpochMillis,
                                canonicalStatus = event.status.name,
                                rawStatus = event.rawStatus,
                                description = event.description,
                                location = event.location,
                                sortKey = event.sortKey,
                                fingerprint = event.fingerprint,
                            )
                        },
                    )
                }
                imported++
            }
        }
        return Outcome.Success(
            ImportBackupResult(
                imported = imported,
                skippedDuplicates = skipped,
            ),
        )
    }

    private fun requireRow(updatedRows: Int): Outcome<Unit> =
        if (updatedRows > 0) {
            Outcome.Success(Unit)
        } else {
            Outcome.Failure(DomainError.NotFound("Shipment not found"))
        }

    private companion object {
        const val MAX_TITLE_LENGTH = 120
    }
}

/**
 * Single owner of the network→database path.
 *
 * Guarantees:
 * - Per-shipment mutex: concurrent refresh requests for the same shipment collapse to one fetch.
 * - Freshness windows: callers pass `minFreshnessMillis`; recent data short-circuits to [RefreshOutcome.Skipped].
 * - Transient network failures retry with backoff before surfacing an error.
 * - 429/403 responses put the whole courier in a cooldown window.
 * - Writes are targeted UPDATE queries, so concurrent local edits are never reverted
 *   and the tracking_events CASCADE is never triggered by a refresh.
 */
@Singleton
class RefreshCoordinatorImpl @Inject constructor(
    private val database: PracelyDatabase,
    private val shipmentDao: ShipmentDao,
    private val trackingEventDao: TrackingEventDao,
    private val courierRegistry: CourierRegistry,
    private val notificationDispatcher: NotificationDispatcher,
    private val notificationPolicy: NotificationPolicy,
) : RefreshCoordinator {

    /** Overridable in tests to avoid real backoff sleeps. */
    internal var networkRetryDelaysMs: LongArray = longArrayOf(1_000L, 2_000L)

    private val locks = ConcurrentHashMap<String, Mutex>()
    private val courierCooldownUntil = ConcurrentHashMap<String, Long>()

    override suspend fun refreshShipment(
        id: ShipmentId,
        minFreshnessMillis: Long,
    ): RefreshOutcome {
        val mutex = locks.getOrPut(id.value) { Mutex() }
        return mutex.withLock { refreshLocked(id, minFreshnessMillis) }
    }

    /**
     * Couriers run side by side so a slow one can't hold up the rest. Each courier still
     * gets one request at a time, which keeps us polite and lets its cooldown apply.
     */
    override suspend fun refreshActiveShipments(
        minFreshnessMillis: Long,
    ): List<Pair<ShipmentId, RefreshOutcome>> = coroutineScope {
        val ids = shipmentDao.activeShipmentIds()
        val outcomes = ids
            .groupBy { shipmentDao.getById(it)?.courierId }
            .values
            .map { courierIds ->
                async { courierIds.map { it to refreshShipment(ShipmentId(it), minFreshnessMillis) } }
            }
            .awaitAll()
            .flatten()
            .toMap()
        ids.map { ShipmentId(it) to outcomes.getValue(it) }
    }

    @Suppress("ReturnCount") // Guard clauses (missing row, freshness, cooldown) return early by design.
    private suspend fun refreshLocked(id: ShipmentId, minFreshnessMillis: Long): RefreshOutcome {
        val existing = shipmentDao.getById(id.value)
            ?: return RefreshOutcome.Failed(DomainError.NotFound("Shipment not found"))

        val now = System.currentTimeMillis()
        val lastSignal = maxOf(existing.lastRefreshedAt ?: 0L, existing.lastAttemptAt ?: 0L)
        if (minFreshnessMillis > 0 && lastSignal > 0 && now - lastSignal < minFreshnessMillis) {
            return RefreshOutcome.Skipped
        }
        courierCooldownUntil[existing.courierId]?.let { until ->
            if (now < until) return RefreshOutcome.Skipped
        }

        val provider = courierRegistry.find(CourierId(existing.courierId))
            ?: return persistError(existing, DomainError.Unsupported("Courier not available"))

        return fetchAndApply(existing, provider)
    }

    @Suppress("ReturnCount") // Guard clauses: the row can vanish or change courier mid-fetch.
    private suspend fun fetchAndApply(existing: ShipmentEntity, provider: CourierProvider): RefreshOutcome {
        val outcome = trackWithRetry(provider, TrackingNumber(existing.trackingNumber))
        // Re-read: the user may have edited or deleted the shipment during the fetch.
        val current = shipmentDao.getById(existing.id)
            ?: return RefreshOutcome.Failed(DomainError.NotFound("Shipment not found"))
        // They picked another courier meanwhile, so this answer is about the wrong one.
        if (current.courierId != existing.courierId) return RefreshOutcome.Skipped

        return when (outcome) {
            is Outcome.Failure -> {
                if (outcome.error is DomainError.Blocked) {
                    courierCooldownUntil[existing.courierId] =
                        System.currentTimeMillis() + BLOCKED_COOLDOWN_MS
                }
                persistError(current, outcome.error)
            }
            is Outcome.Success -> applySnapshot(current, outcome.value)
        }
    }

    private suspend fun trackWithRetry(
        provider: CourierProvider,
        trackingNumber: TrackingNumber,
    ): Outcome<TrackingSnapshot> {
        var outcome = provider.track(trackingNumber)
        for (delayMs in networkRetryDelaysMs) {
            val error = (outcome as? Outcome.Failure)?.error
            if (error !is DomainError.Network) break
            delay(delayMs)
            outcome = provider.track(trackingNumber)
        }
        return outcome
    }

    @Suppress("LongMethod") // Transactional persist + notify is one coherent unit.
    private suspend fun applySnapshot(
        existing: ShipmentEntity,
        snapshot: TrackingSnapshot,
    ): RefreshOutcome {
        val previousStatus = runCatching {
            CanonicalStatus.valueOf(existing.canonicalStatus)
        }.getOrDefault(CanonicalStatus.UNKNOWN)

        val effectiveStatus = resolveStatus(existing, snapshot)

        val unchanged = existing.contentFingerprint != null &&
            existing.contentFingerprint == snapshot.contentFingerprint &&
            previousStatus == effectiveStatus
        if (unchanged) {
            shipmentDao.applyRefreshFreshness(existing.id, snapshot.fetchedAtEpochMillis)
            return RefreshOutcome.Unchanged
        }

        val now = System.currentTimeMillis()
        val deliveredAt = resolveDeliveredAt(existing, effectiveStatus, snapshot, now)

        database.withTransaction {
            val eventEntities = timelineEntities(existing, snapshot, now)
            // Redirect / post-Continue: replace timeline so old AWB hops don't stick.
            val resetTimeline = snapshot.successorTrackingNumber != null ||
                !existing.previousTrackingNumber.isNullOrBlank()
            if (resetTimeline) {
                trackingEventDao.deleteForShipment(existing.id)
            }
            trackingEventDao.insertAll(eventEntities)
            val latestLocation = snapshot.events.asReversed()
                .firstOrNull { !it.location.isNullOrBlank() }
                ?.location
            val locationLabel = FriendlyNotificationCopy.locationLabel(latestLocation)
            shipmentDao.applyRefreshSuccess(
                id = existing.id,
                status = effectiveStatus.name,
                etaAt = snapshot.etaEpochMillis ?: existing.etaAt,
                fetchedAt = snapshot.fetchedAtEpochMillis,
                fingerprint = snapshot.contentFingerprint,
                updatedAt = now,
                deliveredAt = deliveredAt,
                successorTrackingNumber = snapshot.successorTrackingNumber?.value,
                lastKnownLocation = locationLabel,
            )
        }

        val latestLocation = snapshot.events.asReversed()
            .firstOrNull { !it.location.isNullOrBlank() }
            ?.location
        val locationLabel = FriendlyNotificationCopy.locationLabel(latestLocation)
        val statusChanged = previousStatus != effectiveStatus
        val shouldNotify = existing.notificationEnabled &&
            !existing.manualDelivered &&
            !existing.isFirstLook() &&
            notificationPolicy.shouldNotify(
                previous = previousStatus,
                next = effectiveStatus,
                hasLocation = locationLabel != null,
            )
        if (shouldNotify) {
            notificationDispatcher.notifyStatusChange(
                shipment = existing.toDomain().copy(
                    status = effectiveStatus,
                    lastKnownLocation = locationLabel ?: existing.lastKnownLocation,
                ),
                courierDisplayName = courierRegistry.find(CourierId(existing.courierId))
                    ?.displayName
                    ?: existing.courierId,
                locationLabel = locationLabel,
            )
        }
        return RefreshOutcome.Updated(statusChanged = statusChanged)
    }

    private fun resolveStatus(existing: ShipmentEntity, snapshot: TrackingSnapshot): CanonicalStatus {
        // "Mark delivered" is the user's call — a lagging courier never reverts it.
        if (existing.manualDelivered) return CanonicalStatus.DELIVERED
        // Intelligence layer: upgrade courier jargon into statuses users understand
        // (rerouted, attempt missed, rescheduled, returning to sender).
        val insight = ShipmentIntelligence.detect(
            status = snapshot.status,
            eventsChronological = snapshot.events.map {
                EventSignal(it.status, it.description)
            },
            hasSuccessorAwb = snapshot.successorTrackingNumber != null,
        )
        return insight?.canonicalOverride ?: snapshot.status
    }

    /** The courier's own delivered scan wins; the time we noticed is only a fallback. */
    private fun resolveDeliveredAt(
        existing: ShipmentEntity,
        status: CanonicalStatus,
        snapshot: TrackingSnapshot,
        now: Long,
    ): Long? {
        if (status != CanonicalStatus.DELIVERED) return existing.deliveredAt
        return snapshot.deliveredScanAt() ?: existing.deliveredAt ?: now
    }

    private fun timelineEntities(
        existing: ShipmentEntity,
        snapshot: TrackingSnapshot,
        now: Long,
    ): List<TrackingEventEntity> {
        // Deterministic ids + IGNORE dedupe events across refreshes; sortKey is the
        // mapper's chronological index, used only to break ties among undated events.
        return buildList {
            snapshot.events.mapIndexedTo(this) { index, event ->
                TrackingEventEntity(
                    id = UUID.nameUUIDFromBytes(
                        "${existing.id}:${event.fingerprint}".toByteArray(),
                    ).toString(),
                    shipmentId = existing.id,
                    eventTime = event.eventTimeEpochMillis,
                    receivedAt = now,
                    canonicalStatus = event.status.name,
                    rawStatus = event.rawStatus,
                    description = event.description,
                    location = event.location,
                    sortKey = index.toLong(),
                    fingerprint = event.fingerprint,
                )
            }
            // One-shot transfer marker so the timeline explains the AWB handoff.
            snapshot.successorTrackingNumber?.let { successor ->
                val fingerprint = "transfer|${existing.trackingNumber}|${successor.value}"
                add(
                    TrackingEventEntity(
                        id = UUID.nameUUIDFromBytes(
                            "${existing.id}:$fingerprint".toByteArray(),
                        ).toString(),
                        shipmentId = existing.id,
                        eventTime = now,
                        receivedAt = now,
                        canonicalStatus = CanonicalStatus.REROUTED.name,
                        rawStatus = "Shipment transferred",
                        description = "Shipment transferred · New tracking number ${successor.value}",
                        location = null,
                        sortKey = size.toLong(),
                        fingerprint = fingerprint,
                    ),
                )
            }
        }
    }

    private suspend fun persistError(
        existing: ShipmentEntity,
        error: DomainError,
    ): RefreshOutcome {
        val (code, message) = error.toUserSafe()
        shipmentDao.applyRefreshError(
            id = existing.id,
            attemptAt = System.currentTimeMillis(),
            code = code,
            message = message,
        )
        return RefreshOutcome.Failed(error)
    }

    private companion object {
        /** How long a courier sits out after a 429/403 before we try again. */
        const val BLOCKED_COOLDOWN_MS = 15L * 60 * 1000
    }
}

/**
 * The first successful fetch is a starting point, not news: the user just added the
 * package. If the courier had no record of it before, going live is news.
 */
private fun ShipmentEntity.isFirstLook(): Boolean =
    lastRefreshedAt == null && lastErrorCode != ERROR_NOT_FOUND

private const val ERROR_NOT_FOUND = "not_found"

/** When the courier says it was handed over; null when no delivered scan carries a time. */
private fun TrackingSnapshot.deliveredScanAt(): Long? =
    events.filter { it.status == CanonicalStatus.DELIVERED }
        .mapNotNull { it.eventTimeEpochMillis }
        .maxOrNull()

private fun DomainError.toUserSafe(): Pair<String, String> = when (this) {
    is DomainError.Network -> "network" to (message ?: "Network error")
    is DomainError.NotFound -> ERROR_NOT_FOUND to (message ?: "Not found")
    is DomainError.Parse -> "parse" to (message ?: "Couldn't read tracking data")
    is DomainError.Blocked -> "blocked" to (message ?: "Temporarily blocked")
    is DomainError.Unsupported -> "unsupported" to (message ?: "Unsupported")
    is DomainError.Validation -> "validation" to message
    is DomainError.Unknown -> "unknown" to (message ?: "Something went wrong")
}
