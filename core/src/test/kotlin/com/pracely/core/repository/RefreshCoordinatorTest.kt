package com.pracely.core.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pracely.core.database.PracelyDatabase
import com.pracely.core.database.entity.ShipmentEntity
import com.pracely.core.notification.NotificationDispatcher
import com.pracely.core.notification.NotificationPolicy
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.courier.CourierProvider
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.courier.DetectionResult
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.model.TrackingSnapshotEvent
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RefreshCoordinatorTest {

    private lateinit var db: PracelyDatabase
    private lateinit var coordinator: RefreshCoordinatorImpl
    private val provider = ScriptedProvider()
    private val notifications = RecordingDispatcher()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PracelyDatabase::class.java,
        ).allowMainThreadQueries().build()
        coordinator = RefreshCoordinatorImpl(
            database = db,
            shipmentDao = db.shipmentDao(),
            trackingEventDao = db.trackingEventDao(),
            courierRegistry = DefaultCourierRegistry(listOf(provider)),
            notificationDispatcher = notifications,
            notificationPolicy = NotificationPolicy(),
        ).apply { networkRetryDelaysMs = longArrayOf() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun successfulRefresh_persistsTimelineStatusAndFingerprint() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"), event("e2"))))

        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(RefreshOutcome.Updated(statusChanged = true), outcome)
        val stored = db.shipmentDao().getById(SHIPMENT_ID)!!
        assertEquals("IN_TRANSIT", stored.canonicalStatus)
        assertEquals("fp-1", stored.contentFingerprint)
        assertNull(stored.lastErrorCode)
        assertEquals(2, db.trackingEventDao().forShipment(SHIPMENT_ID).size)
    }

    @Test
    fun timelineSurvivesSubsequentRefreshes_cascadeRegression() = runBlocking {
        // Regression guard: a full-row REPLACE upsert would fire the tracking_events
        // ON DELETE CASCADE and silently wipe the timeline on every refresh.
        db.shipmentDao().insert(entity())
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"), event("e2"))))
        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        provider.enqueue(
            snapshot(CanonicalStatus.AT_HUB, "fp-2", listOf(event("e1"), event("e2"), event("e3"))),
        )
        val second = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertTrue(second is RefreshOutcome.Updated)
        // Old events survive, the new one is added, duplicates are ignored.
        assertEquals(3, db.trackingEventDao().forShipment(SHIPMENT_ID).size)
    }

    @Test
    fun unchangedPayload_recordsFreshnessWithoutReorderingList() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"))))
        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))
        val updatedAtAfterFirst = db.shipmentDao().getById(SHIPMENT_ID)!!.updatedAt

        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"))))
        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(RefreshOutcome.Unchanged, outcome)
        assertEquals(updatedAtAfterFirst, db.shipmentDao().getById(SHIPMENT_ID)!!.updatedAt)
    }

    @Test
    fun failedRefresh_recordsErrorWithoutTouchingUpdatedAt() = runBlocking {
        db.shipmentDao().insert(entity(updatedAt = 42L))
        provider.enqueue(Outcome.Failure(DomainError.Parse("bad payload")))

        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertTrue(outcome is RefreshOutcome.Failed)
        val stored = db.shipmentDao().getById(SHIPMENT_ID)!!
        assertEquals("parse", stored.lastErrorCode)
        // A failed refresh must not reorder the home list.
        assertEquals(42L, stored.updatedAt)
    }

    @Test
    fun freshData_skipsNetworkEntirely() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"))))
        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))
        val callsAfterFirst = provider.callCount

        val outcome = coordinator.refreshShipment(
            ShipmentId(SHIPMENT_ID),
            minFreshnessMillis = RefreshCoordinator.DETAIL_STALE_TTL_MS,
        )

        assertEquals(RefreshOutcome.Skipped, outcome)
        assertEquals(callsAfterFirst, provider.callCount)
    }

    @Test
    fun blockedCourier_entersCooldown_evenForForcedRefreshes() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(Outcome.Failure(DomainError.Blocked("429")))
        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))
        val callsAfterBlock = provider.callCount

        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(RefreshOutcome.Skipped, outcome)
        assertEquals(callsAfterBlock, provider.callCount)
    }

    @Test
    fun milestoneTransition_notifiesOnce() = runBlocking {
        db.shipmentDao().insert(entity(status = "IN_TRANSIT").copy(lastRefreshedAt = 1L))
        provider.enqueue(snapshot(CanonicalStatus.OUT_FOR_DELIVERY, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(1, notifications.notified.size)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, notifications.notified.single().status)
    }

    @Test
    fun firstFetch_staysSilent_becauseNothingChangedWhileTheUserWasAway() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(snapshot(CanonicalStatus.OUT_FOR_DELIVERY, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals("OUT_FOR_DELIVERY", db.shipmentDao().getById(SHIPMENT_ID)!!.canonicalStatus)
        assertEquals(0, notifications.notified.size)
    }

    @Test
    fun numberTheCourierDidNotKnowYet_notifiesWhenItGoesLive() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(Outcome.Failure(DomainError.NotFound("not active yet")))
        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))
        provider.enqueue(snapshot(CanonicalStatus.PICKED_UP, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(CanonicalStatus.PICKED_UP, notifications.notified.single().status)
    }

    @Test
    fun courierChangedWhileRefreshIsInFlight_dropsTheOldCouriersAnswer() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"))))
        provider.onTrack = { changeCourierTo(CourierId.Ekart) }

        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(RefreshOutcome.Skipped, outcome)
        assertEquals("UNKNOWN", db.shipmentDao().getById(SHIPMENT_ID)!!.canonicalStatus)
        assertEquals(0, db.trackingEventDao().forShipment(SHIPMENT_ID).size)
    }

    @Test
    fun courierChangedWhileRefreshIsInFlight_dropsTheOldCouriersError() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(Outcome.Failure(DomainError.NotFound("no such number")))
        provider.onTrack = { changeCourierTo(CourierId.Ekart) }

        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(RefreshOutcome.Skipped, outcome)
        assertNull(db.shipmentDao().getById(SHIPMENT_ID)!!.lastErrorCode)
    }

    @Test
    fun nonMilestoneTransition_staysSilent() = runBlocking {
        db.shipmentDao().insert(entity(status = "PICKED_UP").copy(lastRefreshedAt = 1L))
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(0, notifications.notified.size)
    }

    @Test
    fun mutedShipment_neverNotifies() = runBlocking {
        db.shipmentDao().insert(entity(status = "IN_TRANSIT", notificationEnabled = false).copy(lastRefreshedAt = 1L))
        provider.enqueue(snapshot(CanonicalStatus.DELIVERED, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(0, notifications.notified.size)
    }

    @Test
    fun transientNetworkErrors_areRetried() = runBlocking {
        db.shipmentDao().insert(entity())
        coordinator.networkRetryDelaysMs = longArrayOf(0L)
        provider.enqueue(Outcome.Failure(DomainError.Network("timeout")))
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"))))

        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertTrue(outcome is RefreshOutcome.Updated)
        assertEquals(2, provider.callCount)
    }

    @Test
    fun manuallyDelivered_staysDeliveredWhenCourierLagsBehind() = runBlocking {
        db.shipmentDao().insert(entity(status = "IN_TRANSIT").copy(lastRefreshedAt = 1L))
        db.shipmentDao().markDeliveredLocally(SHIPMENT_ID, now = 500L)
        provider.enqueue(snapshot(CanonicalStatus.OUT_FOR_DELIVERY, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        val stored = db.shipmentDao().getById(SHIPMENT_ID)!!
        assertEquals("DELIVERED", stored.canonicalStatus)
        assertEquals(500L, stored.deliveredAt)
        assertEquals(0, notifications.notified.size)
        // The courier's scans are still worth keeping.
        assertEquals(1, db.trackingEventDao().forShipment(SHIPMENT_ID).size)
    }

    @Test
    fun markedDeliveredWhileRefreshIsInFlight_staysDelivered() = runBlocking {
        db.shipmentDao().insert(entity(status = "IN_TRANSIT").copy(lastRefreshedAt = 1L))
        provider.enqueue(snapshot(CanonicalStatus.OUT_FOR_DELIVERY, "fp-1", listOf(event("e1"))))
        provider.onTrack = { db.shipmentDao().markDeliveredLocally(SHIPMENT_ID, now = 500L) }

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals("DELIVERED", db.shipmentDao().getById(SHIPMENT_ID)!!.canonicalStatus)
        assertEquals(0, notifications.notified.size)
    }

    @Test
    fun deletedWhileRefreshIsInFlight_failsQuietly() = runBlocking {
        db.shipmentDao().insert(entity())
        provider.enqueue(snapshot(CanonicalStatus.OUT_FOR_DELIVERY, "fp-1", listOf(event("e1"))))
        provider.onTrack = { db.shipmentDao().delete(SHIPMENT_ID) }

        val outcome = coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertTrue(outcome is RefreshOutcome.Failed)
        assertNull(db.shipmentDao().getById(SHIPMENT_ID))
        assertEquals(0, notifications.notified.size)
    }

    @Test
    fun delivery_isDatedByTheCourierScan() = runBlocking {
        db.shipmentDao().insert(entity(status = "OUT_FOR_DELIVERY"))
        provider.enqueue(
            snapshot(
                CanonicalStatus.DELIVERED,
                "fp-1",
                listOf(event("e1"), event("e2", CanonicalStatus.DELIVERED, time = 7_000L)),
            ),
        )

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(7_000L, db.shipmentDao().getById(SHIPMENT_ID)!!.deliveredAt)
    }

    @Test
    fun deliveryWithoutADatedScan_fallsBackToNow() = runBlocking {
        db.shipmentDao().insert(entity(status = "OUT_FOR_DELIVERY"))
        provider.enqueue(snapshot(CanonicalStatus.DELIVERED, "fp-1", listOf(event("e1"))))
        val before = System.currentTimeMillis()

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertTrue(db.shipmentDao().getById(SHIPMENT_ID)!!.deliveredAt!! >= before)
    }

    @Test
    fun refreshAll_doesNotLetASlowCourierHoldUpTheOthers() = runBlocking {
        val fastDone = CompletableDeferred<Unit>()
        val slow = CallbackProvider(CourierId.BlueDart) { fastDone.await() }
        val fast = CallbackProvider(CourierId.Ekart) { fastDone.complete(Unit) }
        db.shipmentDao().insert(entity(id = "slow", courierId = CourierId.BlueDart))
        db.shipmentDao().insert(entity(id = "fast", courierId = CourierId.Ekart))

        // Sequential refresh would wait on the slow courier forever.
        val results = withTimeout(5_000) { coordinatorFor(slow, fast).refreshActiveShipments(0L) }

        assertEquals(setOf("slow", "fast"), results.map { it.first.value }.toSet())
        assertTrue(results.all { it.second is RefreshOutcome.Updated })
    }

    @Test
    fun refreshAll_asksEachCourierForOnePackageAtATime() = runBlocking {
        var inFlight = 0
        var peak = 0
        val courier = CallbackProvider(CourierId.Ekart) {
            peak = maxOf(peak, ++inFlight)
            yield()
            inFlight--
        }
        repeat(3) { db.shipmentDao().insert(entity(id = "s$it", courierId = CourierId.Ekart)) }

        val results = coordinatorFor(courier).refreshActiveShipments(0L)

        assertEquals(3, results.size)
        assertEquals(1, peak)
    }

    // region fixtures

    private suspend fun changeCourierTo(courierId: CourierId) {
        ShipmentWriteRepositoryImpl(db, db.shipmentDao(), db.trackingEventDao())
            .changeCourier(ShipmentId(SHIPMENT_ID), courierId)
    }

    private fun coordinatorFor(vararg providers: CourierProvider) = RefreshCoordinatorImpl(
        database = db,
        shipmentDao = db.shipmentDao(),
        trackingEventDao = db.trackingEventDao(),
        courierRegistry = DefaultCourierRegistry(providers.toList()),
        notificationDispatcher = notifications,
        notificationPolicy = NotificationPolicy(),
    ).apply { networkRetryDelaysMs = longArrayOf() }

    private fun entity(
        status: String = "UNKNOWN",
        updatedAt: Long = 1L,
        notificationEnabled: Boolean = true,
        id: String = SHIPMENT_ID,
        courierId: CourierId = CourierId.Delhivery,
    ) = ShipmentEntity(
        id = id,
        trackingNumber = "123456789012-$id",
        courierId = courierId.value,
        title = null,
        canonicalStatus = status,
        etaAt = null,
        isFavorite = false,
        notes = null,
        merchantId = null,
        orderId = null,
        successorTrackingNumber = null,
        previousTrackingNumber = null,
        lastRefreshedAt = null,
        lastAttemptAt = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAt = 1L,
        updatedAt = updatedAt,
        deliveredAt = null,
        notificationEnabled = notificationEnabled,
        manualDelivered = false,
        archivedAt = null,
        lastKnownLocation = null,
    )

    private fun snapshot(
        status: CanonicalStatus,
        fingerprint: String,
        events: List<TrackingSnapshotEvent>,
    ) = Outcome.Success(
        TrackingSnapshot(
            trackingNumber = TrackingNumber("123456789012"),
            courierId = CourierId.Delhivery,
            status = status,
            events = events,
            etaEpochMillis = null,
            contentFingerprint = fingerprint,
            fetchedAtEpochMillis = System.currentTimeMillis(),
        ),
    )

    private fun event(
        fingerprint: String,
        status: CanonicalStatus = CanonicalStatus.IN_TRANSIT,
        time: Long = 10L,
    ) = TrackingSnapshotEvent(
        eventTimeEpochMillis = time,
        status = status,
        rawStatus = "raw",
        description = "desc",
        location = null,
        fingerprint = fingerprint,
    )

    private class ScriptedProvider : CourierProvider {
        override val id: CourierId = CourierId.Delhivery
        override val displayName: String = "Delhivery"
        override val access: CourierAccess = CourierAccess.DIRECT
        override val capabilities: Set<CourierCapability> = setOf(CourierCapability.TRACK)

        private val outcomes = ArrayDeque<Outcome<TrackingSnapshot>>()
        var callCount = 0
            private set

        /** Runs while the "network call" is in flight, to simulate a concurrent user edit. */
        var onTrack: suspend () -> Unit = {}

        fun enqueue(outcome: Outcome<TrackingSnapshot>) {
            outcomes.addLast(outcome)
        }

        override fun detect(trackingNumber: TrackingNumber): DetectionResult =
            DetectionResult(id, DetectionConfidence.NONE)

        override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> {
            callCount++
            onTrack()
            return checkNotNull(outcomes.removeFirstOrNull()) { "No scripted outcome left" }
        }
    }

    /** Runs [onTrack] as the network call, then reports the package in transit. */
    private class CallbackProvider(
        override val id: CourierId,
        private val onTrack: suspend () -> Unit,
    ) : CourierProvider {
        override val displayName: String = id.value
        override val access: CourierAccess = CourierAccess.DIRECT
        override val capabilities: Set<CourierCapability> = setOf(CourierCapability.TRACK)

        override fun detect(trackingNumber: TrackingNumber): DetectionResult =
            DetectionResult(id, DetectionConfidence.NONE)

        override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> {
            onTrack()
            return Outcome.Success(
                TrackingSnapshot(
                    trackingNumber = trackingNumber,
                    courierId = id,
                    status = CanonicalStatus.IN_TRANSIT,
                    events = emptyList(),
                    etaEpochMillis = null,
                    contentFingerprint = "fp-${trackingNumber.value}",
                    fetchedAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    private class RecordingDispatcher : NotificationDispatcher {
        val notified = mutableListOf<Shipment>()
        val locations = mutableListOf<String?>()

        override fun ensureChannels() = Unit

        override suspend fun notifyStatusChange(
            shipment: Shipment,
            courierDisplayName: String,
            locationLabel: String?,
        ) {
            notified += shipment
            locations += locationLabel
        }
    }

    private companion object {
        const val SHIPMENT_ID = "s1"
    }

    // endregion
}
