package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Test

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
    fun prohibitedArea_saysWhyItWasNotDelivered() {
        // Scans saved before the status was recognized are still UNKNOWN.
        listOf(CanonicalStatus.FAILED, CanonicalStatus.UNKNOWN).forEach { status ->
            val story = ScanStoryTranslator.translate(
                status = status,
                description = "Prohibited Area-Entry Restricted For Delivery",
                location = "Pune",
            )
            assertEquals("Couldn't deliver", story.title)
            assertEquals("The courier wasn't allowed into the area.", story.subtitle)
        }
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
