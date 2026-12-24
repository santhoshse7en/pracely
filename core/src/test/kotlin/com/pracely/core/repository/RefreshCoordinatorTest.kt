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
import kotlinx.coroutines.runBlocking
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
        db.shipmentDao().insert(entity(status = "IN_TRANSIT"))
        provider.enqueue(snapshot(CanonicalStatus.OUT_FOR_DELIVERY, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(1, notifications.notified.size)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, notifications.notified.single().status)
    }

    @Test
    fun nonMilestoneTransition_staysSilent() = runBlocking {
        db.shipmentDao().insert(entity(status = "PICKED_UP"))
        provider.enqueue(snapshot(CanonicalStatus.IN_TRANSIT, "fp-1", listOf(event("e1"))))

        coordinator.refreshShipment(ShipmentId(SHIPMENT_ID))

        assertEquals(0, notifications.notified.size)
    }

    @Test
    fun mutedShipment_neverNotifies() = runBlocking {
        db.shipmentDao().insert(entity(status = "IN_TRANSIT", notificationEnabled = false))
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

    // region fixtures

    private fun entity(
        status: String = "UNKNOWN",
        updatedAt: Long = 1L,
        notificationEnabled: Boolean = true,
    ) = ShipmentEntity(
        id = SHIPMENT_ID,
        trackingNumber = "123456789012",
        courierId = CourierId.Delhivery.value,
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

    private fun event(fingerprint: String) = TrackingSnapshotEvent(
        eventTimeEpochMillis = 10L,
        status = CanonicalStatus.IN_TRANSIT,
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

        fun enqueue(outcome: Outcome<TrackingSnapshot>) {
            outcomes.addLast(outcome)
        }

        override fun detect(trackingNumber: TrackingNumber): DetectionResult =
            DetectionResult(id, DetectionConfidence.NONE)

        override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> {
            callCount++
            return checkNotNull(outcomes.removeFirstOrNull()) { "No scripted outcome left" }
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
