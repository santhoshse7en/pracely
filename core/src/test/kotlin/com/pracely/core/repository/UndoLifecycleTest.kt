package com.pracely.core.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pracely.core.database.PracelyDatabase
import com.pracely.core.database.entity.ShipmentEntity
import com.pracely.core.database.entity.TrackingEventEntity
import com.pracely.core.database.mapper.toDomain
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Undo has to put a package back exactly; a later change of mind has only the timeline to go on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UndoLifecycleTest {

    private lateinit var db: PracelyDatabase
    private lateinit var repository: ShipmentWriteRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PracelyDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = ShipmentWriteRepositoryImpl(db, db.shipmentDao(), db.trackingEventDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun undoingADeliveredMark_putsThePackageBackExactly() = runBlocking {
        val id = add(status = "OUT_FOR_DELIVERY")
        val before = stored(id)

        repository.markDeliveredLocally(id)
        repository.unmarkDelivered(id, before.toDomain())

        assertEquals(before, stored(id))
    }

    @Test
    fun undoingAnArchive_putsThePackageBackExactly() = runBlocking {
        val id = add(status = "IN_TRANSIT")
        val before = stored(id)

        repository.archiveShipment(id)
        repository.unarchiveShipment(id, before.toDomain())

        assertEquals(before, stored(id))
    }

    @Test
    fun unmarkingLater_goesBackToTheLatestScan() = runBlocking {
        val id = add(status = "OUT_FOR_DELIVERY")
        scan(id, "IN_TRANSIT", at = 10L)
        scan(id, "OUT_FOR_DELIVERY", at = 20L)
        scan(id, "CREATED", at = null)
        repository.markDeliveredLocally(id)

        assertEquals(Outcome.Success(Unit), repository.unmarkDelivered(id))

        val shipment = stored(id)
        assertEquals("OUT_FOR_DELIVERY", shipment.canonicalStatus)
        assertFalse(shipment.manualDelivered)
        assertNull(shipment.deliveredAt)
        assertEquals(listOf(id.value), db.shipmentDao().activeShipmentIds())
    }

    @Test
    fun unmarkingLater_readsScansTheWayARefreshDoes() = runBlocking {
        val id = add(status = "ATTEMPT_MISSED")
        scan(id, "OUT_FOR_DELIVERY", at = 10L)
        scan(id, "FAILED", at = 20L)
        repository.markDeliveredLocally(id)

        repository.unmarkDelivered(id)

        assertEquals("ATTEMPT_MISSED", stored(id).canonicalStatus)
    }

    @Test
    fun unmarkingLater_withoutAnyScans_isUnknownUntilTheNextRefresh() = runBlocking {
        val id = add(status = "UNKNOWN")
        repository.markDeliveredLocally(id)

        repository.unmarkDelivered(id)

        assertEquals("UNKNOWN", stored(id).canonicalStatus)
    }

    @Test
    fun unmarkingAPackageTheUserNeverMarked_changesNothing() = runBlocking {
        val id = add(status = "DELIVERED")
        val before = stored(id)

        repository.unmarkDelivered(id)

        assertEquals(before, stored(id))
    }

    @Test
    fun notes_areTrimmed_andABlankNoteRemovesThem() = runBlocking {
        val id = add(status = "IN_TRANSIT")

        repository.updateNotes(id, "  Leave at the gate\n")
        assertEquals("Leave at the gate", stored(id).notes)

        repository.updateNotes(id, "  ")
        assertEquals(null, stored(id).notes)
    }

    private suspend fun stored(id: ShipmentId): ShipmentEntity = db.shipmentDao().getById(id.value)!!

    private suspend fun add(status: String): ShipmentId {
        val added = repository.addShipment(
            TrackingNumber("123456789012"),
            CourierId.Delhivery,
            null,
            null,
            null,
        ) as Outcome.Success
        db.shipmentDao().applyRefreshSuccess(
            id = added.value.value,
            status = status,
            etaAt = 9_000L,
            fetchedAt = 100L,
            fingerprint = "fp-1",
            updatedAt = 100L,
            deliveredAt = null,
            successorTrackingNumber = null,
            lastKnownLocation = "Pune",
        )
        return added.value
    }

    private suspend fun scan(id: ShipmentId, status: String, at: Long?) {
        db.trackingEventDao().insertAll(
            listOf(
                TrackingEventEntity(
                    id = "$status-$at",
                    shipmentId = id.value,
                    eventTime = at,
                    receivedAt = 10L,
                    canonicalStatus = status,
                    rawStatus = null,
                    description = "scan",
                    location = null,
                    sortKey = 0L,
                    fingerprint = "$status-$at",
                ),
            ),
        )
    }
}
