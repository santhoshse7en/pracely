package com.pracely.android.ui.share

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.TrackingNumber
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class PackageShareTest {

    private val india = ZoneId.of("Asia/Kolkata")

    @Test
    fun timeline_listsEveryScanWithItsFullDate() {
        val text = timeline(
            listOf(
                event("e2", CanonicalStatus.OUT_FOR_DELIVERY, null, ZonedDateTime.of(2026, 7, 22, 9, 5, 0, 0, india)),
                event("e1", CanonicalStatus.PICKED_UP, null, ZonedDateTime.of(2026, 7, 21, 18, 30, 0, 0, india)),
            ),
        )

        assertEquals(
            """
            Running shoes — In transit via Delhivery
            Tracking 123456789012

            22 Jul 2026, 9:05 AM
            Out with delivery partner
            Almost home

            21 Jul 2026, 6:30 PM
            Picked up
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun timeline_keepsAScanWithoutATime() {
        val text = timeline(listOf(event("e1", CanonicalStatus.PICKED_UP, null, null)))
        assertEquals("Picked up", text.substringAfter("\n\n"))
    }

    @Test
    fun timeline_withoutScans_isTheStatus() {
        assertEquals("Running shoes — In transit via Delhivery\nTracking 123456789012", timeline(emptyList()))
    }

    private fun timeline(events: List<TrackingEvent>) =
        packageTimelineText(shipment, "Delhivery", events, zone = india, locale = Locale.US)

    private fun event(id: String, status: CanonicalStatus, location: String?, time: ZonedDateTime?) = TrackingEvent(
        id = id,
        shipmentId = ShipmentId("s1"),
        eventTimeEpochMillis = time?.toInstant()?.toEpochMilli(),
        receivedAtEpochMillis = 10L,
        status = status,
        rawStatus = null,
        description = "",
        location = location,
        sortKey = 0L,
        fingerprint = id,
    )

    private val shipment = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("123456789012"),
        courierId = CourierId.Delhivery,
        title = "Running shoes",
        status = CanonicalStatus.IN_TRANSIT,
        etaEpochMillis = null,
        isFavorite = false,
        notes = "Private note",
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
