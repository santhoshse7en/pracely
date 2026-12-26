package com.pracely.core.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pracely.core.database.PracelyDatabase
import com.pracely.core.database.entity.TrackingEventEntity
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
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
class ChangeCourierTest {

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
    fun startsOverUnderTheNewCourier_andKeepsWhatTheUserWrote() = runBlocking {
        val id = add(CourierId.Delhivery, title = "Shoes")
        db.shipmentDao().setFavorite(id.value, true)
        recordCourierAnswer(id)

        assertEquals(Outcome.Success(Unit), repository.changeCourier(id, CourierId.Ekart))

        val stored = db.shipmentDao().getById(id.value)!!
        assertEquals(CourierId.Ekart.value, stored.courierId)
        assertEquals("Shoes", stored.title)
        assertTrue(stored.isFavorite)
        assertEquals("UNKNOWN", stored.canonicalStatus)
        assertNull(stored.etaAt)
        assertNull(stored.lastKnownLocation)
        assertNull(stored.contentFingerprint)
        assertNull(stored.lastRefreshedAt)
        assertNull(stored.lastAttemptAt)
        assertNull(stored.successorTrackingNumber)
        assertEquals(0, db.trackingEventDao().forShipment(id.value).size)
    }

    @Test
    fun numberSavedInSmallLettersByAnOlderVersion_isNotAddedTwice() = runBlocking {
        val id = add(CourierId.Ekart)
        val saved = db.shipmentDao().getById(id.value)!!
        db.shipmentDao().delete(id.value)
        db.shipmentDao().insert(saved.copy(trackingNumber = "fmpc0000000001"))

        val again = repository.addShipment(TrackingNumber("FMPC0000000001"), CourierId.Ekart, null, null, null)

        assertEquals(Outcome.Success(id), again)
    }

    @Test
    fun messageForATrackedPackage_movesItsDateUntilTheCourierSpeaks() = runBlocking {
        val id = add(CourierId.Ekart)
        val number = TrackingNumber("123456789012")
        suspend fun paste(arrival: Long?) =
            repository.addShipment(number, CourierId.Ekart, promisedArrivalEpochMillis = arrival)
        suspend fun savedArrival() = db.shipmentDao().getById(id.value)!!.etaAt

        assertEquals(Outcome.Success(id), paste(1_000L))
        assertEquals(1_000L, savedArrival())
        paste(null)
        assertEquals(1_000L, savedArrival())

        recordCourierAnswer(id)
        val fromCourier = savedArrival()
        paste(2_000L)
        assertEquals(fromCourier, savedArrival())
    }

    @Test
    fun packageTheUserMarkedDelivered_staysDelivered() = runBlocking {
        val id = add(CourierId.Delhivery)
        db.shipmentDao().markDeliveredLocally(id.value, now = 500L)

        repository.changeCourier(id, CourierId.Ekart)

        val stored = db.shipmentDao().getById(id.value)!!
        assertEquals("DELIVERED", stored.canonicalStatus)
        assertEquals(500L, stored.deliveredAt)
    }

    @Test
    fun numberAlreadySavedWithThatCourier_isRefusedAndBothStay() = runBlocking {
        val wrong = add(CourierId.Delhivery)
        val right = add(CourierId.Ekart)
        recordCourierAnswer(wrong)

        val result = repository.changeCourier(wrong, CourierId.Ekart)

        assertTrue((result as Outcome.Failure).error is DomainError.Validation)
        assertEquals(CourierId.Delhivery.value, db.shipmentDao().getById(wrong.value)!!.courierId)
        assertEquals(1, db.trackingEventDao().forShipment(wrong.value).size)
        assertEquals(CourierId.Ekart.value, db.shipmentDao().getById(right.value)!!.courierId)
    }

    @Test
    fun sameCourier_changesNothing() = runBlocking {
        val id = add(CourierId.Delhivery)
        recordCourierAnswer(id)

        assertEquals(Outcome.Success(Unit), repository.changeCourier(id, CourierId.Delhivery))

        assertEquals("IN_TRANSIT", db.shipmentDao().getById(id.value)!!.canonicalStatus)
        assertEquals(1, db.trackingEventDao().forShipment(id.value).size)
    }

    private suspend fun add(courierId: CourierId, title: String? = null): ShipmentId =
        (repository.addShipment(TrackingNumber("123456789012"), courierId, title, null, null) as Outcome.Success)
            .value

    private suspend fun recordCourierAnswer(id: ShipmentId) {
        db.shipmentDao().applyRefreshSuccess(
            id = id.value,
            status = "IN_TRANSIT",
            etaAt = 9_000L,
            fetchedAt = 100L,
            fingerprint = "fp-1",
            updatedAt = 100L,
            deliveredAt = null,
            successorTrackingNumber = "999999999999",
            lastKnownLocation = "Pune",
        )
        db.trackingEventDao().insertAll(
            listOf(
                TrackingEventEntity(
                    id = "event-${id.value}",
                    shipmentId = id.value,
                    eventTime = 10L,
                    receivedAt = 10L,
                    canonicalStatus = "IN_TRANSIT",
                    rawStatus = "raw",
                    description = "desc",
                    location = "Pune",
                    sortKey = 0L,
                    fingerprint = "e1",
                ),
            ),
        )
    }
}
