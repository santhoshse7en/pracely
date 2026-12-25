package com.pracely.domain.copy

import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStop
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneySummaryCopyTest {

    @Test
    fun buildsReadableFiveSecondSummary() {
        val path = JourneyPath(
            stops = listOf(
                JourneyStop("Picked up", JourneyStopKind.PICKED_UP, "Picked up", null, true, false),
                JourneyStop("Delhi Hub", JourneyStopKind.HUB, "Delhi Hub", null, true, false),
                JourneyStop("Chennai Airport", JourneyStopKind.AIRPORT, "Chennai Airport", null, true, true),
                JourneyStop(
                    "Local Delivery",
                    JourneyStopKind.LOCAL_DELIVERY,
                    "Local Delivery",
                    null,
                    false,
                    false,
                ),
                JourneyStop("Home", JourneyStopKind.HOME, "Home", null, false, false, isDestination = true),
            ),
        )
        val events = listOf(
            TrackingEvent(
                id = "1",
                shipmentId = ShipmentId("s1"),
                eventTimeEpochMillis = 1L,
                receivedAtEpochMillis = 1L,
                status = CanonicalStatus.ATTEMPT_MISSED,
                rawStatus = null,
                description = "Delivery attempt - consignee not available",
                location = null,
                sortKey = 1L,
                fingerprint = "fp1",
            ),
        )
        val lines = JourneySummaryCopy.lines(
            path = path,
            events = events,
            trackingNumberChanged = true,
        )
        assertTrue(lines.any { it.text == "Picked up" })
        assertTrue(lines.any { it.text == "Air transport" })
        assertEquals("2 facilities", lines.first { it.kind == JourneySummaryKind.FACILITIES }.text)
        assertEquals("1 delivery attempt", lines.first { it.kind == JourneySummaryKind.ATTEMPTS }.text)
        assertTrue(lines.any { it.text == "Tracking number changed" })
    }
}

class ScanStatusChipCopyTest {

    @Test
    fun chipsMatchEventKinds() {
        assertEquals(
            "Facility reached",
            ScanStatusChipCopy.forEvent(CanonicalStatus.AT_HUB, "Shipment Arrived At Hub")!!.label,
        )
        assertEquals(
            "In transit",
            ScanStatusChipCopy.forEvent(CanonicalStatus.IN_TRANSIT, "Further Connected")!!.label,
        )
        assertEquals(
            "Out for delivery",
            ScanStatusChipCopy.forEvent(CanonicalStatus.OUT_FOR_DELIVERY, "Out for delivery")!!.label,
        )
        assertEquals(
            "Delivered",
            ScanStatusChipCopy.forEvent(CanonicalStatus.DELIVERED, "Delivered")!!.label,
        )
        assertEquals(
            "Address updated",
            ScanStatusChipCopy.forEvent(
                CanonicalStatus.EXCEPTION,
                "C'Nee Shifted From The Given Address",
            )!!.label,
        )
    }
}
