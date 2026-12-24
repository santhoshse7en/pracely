package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ArrivalConfidenceCopyTest {

    private val zone = ZoneOffset.UTC
    private val now = 1_700_000_000_000L // fixed

    @Test
    fun outForDelivery_today_isHighConfidence() {
        val todayNoon = now // same instant treated as today in UTC for simplicity
        val result = ArrivalConfidenceCopy.forShipment(
            status = CanonicalStatus.OUT_FOR_DELIVERY,
            etaEpochMillis = todayNoon,
            nowEpochMillis = now,
            zone = zone,
        )
        assertNotNull(result)
        assertTrue(result!!.detail!!.contains("% confidence"))
    }

    @Test
    fun transit_tomorrow_usesLikelyVoice() {
        val tomorrow = now + 86_400_000L
        val result = ArrivalConfidenceCopy.forShipment(
            status = CanonicalStatus.IN_TRANSIT,
            etaEpochMillis = tomorrow,
            nowEpochMillis = now,
            zone = zone,
        )
        assertNotNull(result)
        assertTrue(
            result!!.headline.startsWith("Likely") || result.headline == "Tomorrow",
        )
    }

    @Test
    fun overdueEta_isRunningLate() {
        val yesterday = now - 86_400_000L
        val result = ArrivalConfidenceCopy.forShipment(
            status = CanonicalStatus.IN_TRANSIT,
            etaEpochMillis = yesterday,
            nowEpochMillis = now,
            zone = zone,
        )
        assertEquals("Running late", result!!.headline)
        assertEquals("Expected delivery delayed", result.detail)
    }
}

class ScanStoryTranslatorTest {

    @Test
    fun furtherConnected_isSortingCenterVoice() {
        val story = ScanStoryTranslator.translate(
            status = CanonicalStatus.IN_TRANSIT,
            description = "Shipment Further Connected",
            location = "Chennai Airport",
            nextLocation = "Tirupati",
        )
        assertEquals("On the way to the next sorting center", story.title)
        assertEquals("Leaving Chennai Airport · toward Tirupati", story.subtitle)
    }

    @Test
    fun arrivedAtHub_becomesReached() {
        val story = ScanStoryTranslator.translate(
            status = CanonicalStatus.AT_HUB,
            description = "Shipment Arrived At Hub",
            location = "Chennai Airport",
        )
        assertEquals("Reached Chennai Airport", story.title)
    }

    @Test
    fun redirected_explainsNewTracking() {
        val story = ScanStoryTranslator.translate(
            status = CanonicalStatus.REROUTED,
            description = "Shipment Redirected On New Airway Bill",
            location = null,
        )
        assertEquals("Courier created a new tracking number", story.title)
        assertEquals("We'll continue following it automatically.", story.subtitle)
    }

    @Test
    fun wrongPincode_isAddressIssue() {
        val story = ScanStoryTranslator.translate(
            status = CanonicalStatus.EXCEPTION,
            description = "Shipment Undelivered Due To Wrong Pincode",
            location = null,
        )
        assertEquals("Address issue detected", story.title)
        assertEquals("Delivery may be delayed.", story.subtitle)
    }

    @Test
    fun consigneeShifted_becomesAddressChanged() {
        val story = ScanStoryTranslator.translate(
            status = CanonicalStatus.EXCEPTION,
            description = "C'Nee Shifted From The Given Address",
            location = null,
        )
        assertEquals("Address changed", story.title)
        assertEquals("Courier updated the delivery address.", story.subtitle)
        assertEquals("C'Nee Shifted From The Given Address", story.originalMessage)
    }
}
