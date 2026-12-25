package com.pracely.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShipmentDetailTest {

    @Test
    fun aDeliveredMark_canBeTakenBackUntilTheCourierConfirmsIt() {
        assertTrue(detail(marked = true, CanonicalStatus.OUT_FOR_DELIVERY).canUnmarkDelivered())
        assertTrue(detail(marked = true).canUnmarkDelivered())
        assertFalse(detail(marked = true, CanonicalStatus.DELIVERED).canUnmarkDelivered())
    }

    @Test
    fun aPackageTheUserNeverMarked_hasNothingToTakeBack() {
        assertFalse(detail(marked = false, CanonicalStatus.OUT_FOR_DELIVERY).canUnmarkDelivered())
    }

    private fun detail(marked: Boolean, vararg scans: CanonicalStatus) = ShipmentDetail(
        shipment = Shipment(
            id = ShipmentId("s1"),
            trackingNumber = TrackingNumber("123456789012"),
            courierId = CourierId.Delhivery,
            title = null,
            status = CanonicalStatus.DELIVERED,
            etaEpochMillis = null,
            isFavorite = false,
            notes = null,
            lastRefreshedAtEpochMillis = null,
            lastAttemptAtEpochMillis = null,
            lastErrorCode = null,
            lastErrorMessage = null,
            contentFingerprint = null,
            createdAtEpochMillis = 0L,
            updatedAtEpochMillis = 0L,
            deliveredAtEpochMillis = null,
            notificationEnabled = true,
            archivedAtEpochMillis = null,
            manualDelivered = marked,
        ),
        events = scans.mapIndexed { index, status ->
            TrackingEvent(
                id = "e$index",
                shipmentId = ShipmentId("s1"),
                eventTimeEpochMillis = index.toLong(),
                receivedAtEpochMillis = 0L,
                status = status,
                rawStatus = null,
                description = "scan",
                location = null,
                sortKey = index.toLong(),
                fingerprint = "e$index",
            )
        },
    )
}
