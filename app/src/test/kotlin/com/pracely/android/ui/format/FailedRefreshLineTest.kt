package com.pracely.android.ui.format

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FailedRefreshLineTest {

    private val now = 1_800_000_000_000L
    private val hour = 3_600_000L
    private val day = 24 * hour

    @Test
    fun afterAFailure_saysHowOldTheStatusIs() {
        assertEquals("Last updated 5 minutes ago", line(updatedAt = now - 5 * 60_000L))
        assertEquals("Last updated 3 hours ago", line(updatedAt = now - 3 * hour))
        assertEquals("Last updated 1 day ago", line(updatedAt = now - 47 * hour))
        assertEquals("Last updated 2 days ago", line(updatedAt = now - 2 * day))
    }

    @Test
    fun neverUpdated_saysSo() {
        assertEquals("Not updated yet", line(updatedAt = null))
    }

    @Test
    fun neverFound_saysNotFoundYet() {
        assertEquals("Not found yet", line(updatedAt = null, errorCode = "not_found"))
        assertEquals("Last updated 1 day ago", line(updatedAt = now - day, errorCode = "not_found"))
    }

    @Test
    fun workingRefresh_staysQuiet() {
        assertNull(line(updatedAt = now - 2 * day, errorCode = null))
    }

    @Test
    fun websiteOnlyCourier_isNotAFailure() {
        assertNull(line(updatedAt = null, errorCode = "unsupported"))
    }

    @Test
    fun finishedOrArchivedPackages_stayQuiet() {
        assertNull(line(updatedAt = now - day, status = CanonicalStatus.DELIVERED))
        assertNull(line(updatedAt = now - day, archivedAt = now))
    }

    private fun line(
        updatedAt: Long?,
        errorCode: String? = "network",
        status: CanonicalStatus = CanonicalStatus.IN_TRANSIT,
        archivedAt: Long? = null,
    ): String? = failedRefreshLine(
        Shipment(
            id = ShipmentId("a"),
            trackingNumber = TrackingNumber("awb-a"),
            courierId = CourierId.Delhivery,
            title = null,
            status = status,
            etaEpochMillis = null,
            isFavorite = false,
            notes = null,
            lastRefreshedAtEpochMillis = updatedAt,
            lastAttemptAtEpochMillis = now,
            lastErrorCode = errorCode,
            lastErrorMessage = errorCode?.let { "Something went wrong" },
            contentFingerprint = null,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L,
            deliveredAtEpochMillis = null,
            notificationEnabled = true,
            manualDelivered = false,
            archivedAtEpochMillis = archivedAt,
        ),
        now,
    )
}
