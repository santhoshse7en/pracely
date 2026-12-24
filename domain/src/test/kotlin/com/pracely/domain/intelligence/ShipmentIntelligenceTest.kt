package com.pracely.domain.intelligence

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ShipmentIntelligenceTest {

    @Test
    fun wrongPincodeRedirectedNewAwb_isShipmentRerouted() {
        val events = listOf(
            signal(CanonicalStatus.EXCEPTION, "Shipment Undelivered Due To Wrong Pincode"),
            signal(CanonicalStatus.IN_TRANSIT, "Shipment Redirected On New Airway Bill"),
            signal(CanonicalStatus.REROUTED, "New AWB 18051676204"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.IN_TRANSIT,
            eventsChronological = events,
            hasSuccessorAwb = true,
        )
        assertNotNull(insight)
        assertEquals("Shipment redirected", insight!!.headline)
        assertEquals(CanonicalStatus.REROUTED, insight.canonicalOverride)
    }

    @Test
    fun addressIssuePlusRedirectText_isShipmentRerouted() {
        val events = listOf(
            signal(CanonicalStatus.EXCEPTION, "Incorrect address / wrong pincode"),
            signal(CanonicalStatus.IN_TRANSIT, "Shipment redirected on new AWB"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.IN_TRANSIT,
            eventsChronological = events,
        )
        assertEquals("Shipment redirected", insight!!.headline)
        assertEquals(CanonicalStatus.REROUTED, insight.canonicalOverride)
    }

    @Test
    fun consigneeUnavailableAroundOfd_isDeliveryAttemptMissed() {
        val events = listOf(
            signal(CanonicalStatus.OUT_FOR_DELIVERY, "Shipment Out For Delivery"),
            signal(CanonicalStatus.FAILED, "Consignee Not Available"),
            signal(CanonicalStatus.OUT_FOR_DELIVERY, "Shipment Out For Delivery"),
            signal(CanonicalStatus.FAILED, "Consignee Not Available"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.FAILED,
            eventsChronological = events,
        )
        assertEquals("Delivery attempt missed", insight!!.headline)
        assertEquals(CanonicalStatus.ATTEMPT_MISSED, insight.canonicalOverride)
    }

    @Test
    fun unavailableThenOfd_isDeliveryAttemptMissed() {
        val events = listOf(
            signal(CanonicalStatus.FAILED, "Customer not available"),
            signal(CanonicalStatus.OUT_FOR_DELIVERY, "Out for delivery"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.OUT_FOR_DELIVERY,
            eventsChronological = events,
        )
        assertEquals("Delivery attempt missed", insight!!.headline)
        assertEquals(CanonicalStatus.ATTEMPT_MISSED, insight.canonicalOverride)
    }

    @Test
    fun ofdThenHub_isDeliveryRescheduled() {
        val events = listOf(
            signal(CanonicalStatus.OUT_FOR_DELIVERY, "Shipment Out For Delivery"),
            signal(CanonicalStatus.AT_HUB, "Shipment Arrived At Hub"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.AT_HUB,
            eventsChronological = events,
        )
        assertEquals("Delivery rescheduled", insight!!.headline)
        assertEquals(CanonicalStatus.RESCHEDULED, insight.canonicalOverride)
    }

    @Test
    fun ofdThenInTransit_isDeliveryRescheduled() {
        val events = listOf(
            signal(CanonicalStatus.OUT_FOR_DELIVERY, "OFD"),
            signal(CanonicalStatus.IN_TRANSIT, "Shipment Further Connected"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.IN_TRANSIT,
            eventsChronological = events,
        )
        assertEquals("Delivery rescheduled", insight!!.headline)
        assertEquals(CanonicalStatus.RESCHEDULED, insight.canonicalOverride)
    }

    @Test
    fun returnScans_isReturningToSender() {
        val events = listOf(
            signal(CanonicalStatus.FAILED, "Consignee Not Available"),
            signal(CanonicalStatus.RETURN_IN_PROGRESS, "Shipment Returning To Origin"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.RETURN_IN_PROGRESS,
            eventsChronological = events,
        )
        assertEquals("Returning to sender", insight!!.headline)
        assertEquals(CanonicalStatus.RETURN_IN_PROGRESS, insight.canonicalOverride)
    }

    @Test
    fun returnedStatus_isReturnedToSender() {
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.RETURNED,
            eventsChronological = emptyList(),
        )
        assertEquals("Returned to sender", insight!!.headline)
        assertEquals(CanonicalStatus.RETURNED, insight.canonicalOverride)
    }

    @Test
    fun rtoText_isReturningToSender() {
        val events = listOf(
            signal(CanonicalStatus.IN_TRANSIT, "RTO initiated"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.IN_TRANSIT,
            eventsChronological = events,
        )
        assertEquals("Returning to sender", insight!!.headline)
    }

    @Test
    fun plainInTransit_hasNoInsight() {
        val events = listOf(
            signal(CanonicalStatus.PICKED_UP, "Picked up"),
            signal(CanonicalStatus.IN_TRANSIT, "Shipment Further Connected"),
        )
        assertNull(
            ShipmentIntelligence.detect(
                status = CanonicalStatus.IN_TRANSIT,
                eventsChronological = events,
            ),
        )
    }

    @Test
    fun attemptMissedBeatsRescheduledWhenUnavailablePresent() {
        val events = listOf(
            signal(CanonicalStatus.OUT_FOR_DELIVERY, "Out for delivery"),
            signal(CanonicalStatus.FAILED, "Consignee Not Available"),
            signal(CanonicalStatus.AT_HUB, "Arrived at hub"),
        )
        val insight = ShipmentIntelligence.detect(
            status = CanonicalStatus.AT_HUB,
            eventsChronological = events,
        )
        assertEquals("Delivery attempt missed", insight!!.headline)
    }

    private fun signal(status: CanonicalStatus, description: String) =
        EventSignal(status, description)
}
