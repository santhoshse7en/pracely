package com.pracely.core.database

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pracely.core.database.entity.ShipmentEntity
import com.pracely.domain.model.CourierId
import com.pracely.domain.repository.ShipmentFilter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShipmentDaoTest {

    private lateinit var db: PracelyDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PracelyDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun autoDelete_keepsFavoritesAndArchived() = runBlocking {
        db.shipmentDao().insert(entity("old"))
        db.shipmentDao().insert(entity("old-favorite", isFavorite = true))
        db.shipmentDao().insert(entity("old-archived", archivedAt = 5L))
        db.shipmentDao().insert(entity("recent", deliveredAt = 5_000L))
        db.shipmentDao().insert(entity("old-active", status = "IN_TRANSIT", deliveredAt = null))

        val removed = db.shipmentDao().deleteCompletedOlderThan(cutoffEpochMillis = 1_000L)

        assertEquals(1, removed)
        assertEquals(
            setOf("old-favorite", "old-archived", "recent", "old-active"),
            db.shipmentDao().listAll().map { it.id }.toSet(),
        )
    }

    @Test
    fun allFilter_coversEveryShipmentIncludingArchived() = runBlocking {
        db.shipmentDao().insert(entity("active", status = "IN_TRANSIT", deliveredAt = null))
        db.shipmentDao().insert(entity("delivered"))
        db.shipmentDao().insert(entity("archived", archivedAt = 5L))

        val page = db.shipmentDao().pagingSource(ShipmentFilter.ALL.name).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 30, placeholdersEnabled = false),
        ) as PagingSource.LoadResult.Page

        assertEquals(setOf("active", "delivered", "archived"), page.data.map { it.id }.toSet())
    }

    @Test
    fun lastRefreshedAt_ignoresLocalEditsAndCountsUnchangedChecks() = runBlocking {
        db.shipmentDao().insert(entity("a"))
        assertNull(db.shipmentDao().observeMaxLastRefreshedAt().first())

        // The courier answered "nothing new" at 500; the user archived it at 900.
        db.shipmentDao().applyRefreshFreshness("a", fetchedAt = 500L)
        db.shipmentDao().setArchivedAt("a", archivedAt = 900L, updatedAt = 900L)

        assertEquals(500L, db.shipmentDao().observeMaxLastRefreshedAt().first())
    }

    private fun entity(
        id: String,
        status: String = "DELIVERED",
        deliveredAt: Long? = 10L,
        isFavorite: Boolean = false,
        archivedAt: Long? = null,
    ) = ShipmentEntity(
        id = id,
        trackingNumber = "awb-$id",
        courierId = CourierId.Delhivery.value,
        title = null,
        canonicalStatus = status,
        etaAt = null,
        isFavorite = isFavorite,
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
        updatedAt = 1L,
        deliveredAt = deliveredAt,
        notificationEnabled = true,
        manualDelivered = false,
        archivedAt = archivedAt,
        lastKnownLocation = null,
    )
}
