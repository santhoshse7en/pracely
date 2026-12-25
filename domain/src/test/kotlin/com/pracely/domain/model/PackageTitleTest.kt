package com.pracely.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PackageTitleTest {

    @Test
    fun aNoteNeverRenamesOrRelabelsThePackage() {
        val plain = shipment
        val noted = plain.copy(notes = "Call my phone, the laptop is a gift")

        assertEquals("Delhivery Shipment", noted.packageDisplayTitle("Delhivery"))
        assertEquals(plain.packageKind(), noted.packageKind())
        assertEquals(plain.packageEmoji(), noted.packageEmoji())
    }

    private val shipment = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("123456789012"),
        courierId = CourierId.Delhivery,
        title = null,
        status = CanonicalStatus.IN_TRANSIT,
        etaEpochMillis = null,
        isFavorite = false,
        notes = null,
        lastRefreshedAtEpochMillis = null,
        lastAttemptAtEpochMillis = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
        deliveredAtEpochMillis = null,
        notificationEnabled = true,
        manualDelivered = false,
    )
}
