package com.pracely.courier.bluedart

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fixtures are trimmed copies of real `/trackdartresultthirdparty` pages
 * (waybill 10000000003 and a synthetic not-found), pinning the markup shapes
 * the regex extraction depends on.
 */
class BlueDartResponseMapperTest {
    private val mapper = BlueDartResponseMapper()

    @Test
    fun deliveredFixture_mapsRollupEventsAndChronology() {
        val outcome = mapper.map(TrackingNumber("10000000003"), fixture("delivered.html"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value

        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertEquals("Shipment Delivered", snapshot.events.last().rawStatus)
        assertEquals("Memari", snapshot.events.last().location)

        // 32 scan rows on the real page (1 duplicate fingerprint); the 24-hr footer must not leak in.
        assertEquals(31, snapshot.events.size)
        val times = snapshot.events.mapNotNull { it.eventTimeEpochMillis }
        assertEquals(times, times.sorted())

        // Delivered shipments have no Expected Date of Delivery on the page.
        assertNull(snapshot.etaEpochMillis)
    }

    @Test
    fun deliveredFixture_mapsIntermediateScanVocabulary() {
        val outcome = mapper.map(TrackingNumber("10000000003"), fixture("delivered.html"), 1_000L)
        val events = (outcome as Outcome.Success).value.events
        val byRaw = events.associateBy { it.rawStatus }

        assertEquals(CanonicalStatus.IN_TRANSIT, byRaw.getValue("Shipment Further Connected").status)
        assertEquals(CanonicalStatus.AT_HUB, byRaw.getValue("Shipment Arrived At Hub").status)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, byRaw.getValue("Shipment Out For Delivery").status)
        assertEquals(CanonicalStatus.FAILED, byRaw.getValue("Consignee Not Available").status)
        assertEquals(
            CanonicalStatus.DELAYED,
            byRaw.getValue("Network Delay, Will Impact Timely Delivery").status,
        )
        assertEquals(
            CanonicalStatus.EXCEPTION,
            byRaw.getValue("Wrong Pincode, Will Impact Delivery").status,
        )
    }

    @Test
    fun redirectedFixture_oldAwbKeepsItsOwnScansAndSuccessor() {
        // Tracking the redirected (old) AWB must show THAT waybill's journey —
        // breathing space before the user continues onto the replacement.
        val outcome = mapper.map(TrackingNumber("10000000002"), fixture("redirected_in_transit.html"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value

        assertEquals(CanonicalStatus.REROUTED, snapshot.status)
        assertEquals(15, snapshot.events.size)
        assertEquals("Card Processing Cent", snapshot.events.first().location)
        assertEquals("Nagari", snapshot.events.last().location)
        assertEquals("Shipment Redirected On New Airway Bill", snapshot.events.last().rawStatus)
        val times = snapshot.events.mapNotNull { it.eventTimeEpochMillis }
        assertEquals(times, times.sorted())
        assertEquals("10000000001", snapshot.successorTrackingNumber?.value)
    }

    @Test
    fun redirectedFixture_trackingNewAwb_doesNotOfferSuccessor() {
        // Once the user continues onto the replacement AWB, the handoff must stop.
        val outcome = mapper.map(TrackingNumber("10000000001"), fixture("redirected_in_transit.html"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value
        assertNull(snapshot.successorTrackingNumber)
        assertEquals(2, snapshot.events.size)
        assertEquals("Nagari", snapshot.events.last().location)
        assertTrue(
            snapshot.events.none {
                it.description.contains("Redirected On New", ignoreCase = true)
            },
        )
    }

    @Test
    fun helpBlockAlone_isNotMistakenForNotFound() {
        // Every result page ships a hidden "no information on the Waybill" help
        // block; only the explicit "Records Not Found" alert may mean not-found.
        val outcome = mapper.map(TrackingNumber("10000000002"), fixture("redirected_in_transit.html"), 1_000L)
        assertTrue(outcome is Outcome.Success)
    }

    @Test
    fun notFoundFixture_returnsNotFound() {
        val outcome = mapper.map(TrackingNumber("12345678901"), fixture("not_found.html"), 1_000L)
        assertTrue((outcome as Outcome.Failure).error is DomainError.NotFound)
    }

    @Test
    fun unrelatedHtml_returnsParseFailure() {
        // A redesigned page must fail as Parse, never fabricate a snapshot.
        val outcome = mapper.map(
            TrackingNumber("10000000003"),
            "<!DOCTYPE html><html><body><h1>Welcome to Blue Dart</h1></body></html>",
            1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    @Test
    fun blankBody_returnsParseFailure() {
        val outcome = mapper.map(TrackingNumber("10000000003"), "   ", 1_000L)
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    @Test
    fun fingerprint_isStableAcrossIdenticalPages() {
        val a = mapper.map(TrackingNumber("10000000003"), fixture("delivered.html"), 1_000L)
        val b = mapper.map(TrackingNumber("10000000003"), fixture("delivered.html"), 2_000L)
        assertEquals(
            (a as Outcome.Success).value.contentFingerprint,
            (b as Outcome.Success).value.contentFingerprint,
        )
    }

    @Test
    fun fingerprint_changesWhenStatusChanges() {
        val transit = mapper.map(TrackingNumber("10000000002"), fixture("redirected_in_transit.html"), 1_000L)
        val delivered = mapper.map(TrackingNumber("10000000003"), fixture("delivered.html"), 1_000L)
        assertTrue(
            (transit as Outcome.Success).value.contentFingerprint !=
                (delivered as Outcome.Success).value.contentFingerprint,
        )
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("bluedart/$name")) {
            "Missing fixture bluedart/$name"
        }.bufferedReader().use { it.readText() }
}

class BlueDartStatusMapperTest {

    @Test
    fun rollupStatuses_mapToCanonical() {
        assertEquals(CanonicalStatus.DELIVERED, BlueDartStatusMapper.map("Shipment Delivered"))
        assertEquals(
            CanonicalStatus.IN_TRANSIT,
            BlueDartStatusMapper.map("In Transit Await Delivery Information"),
        )
        assertEquals(CanonicalStatus.CREATED, BlueDartStatusMapper.map("Online Shipment Booked"))
    }

    @Test
    fun scanTexts_mapToCanonical() {
        assertEquals(CanonicalStatus.AT_HUB, BlueDartStatusMapper.map("Shipment Arrived At Hub"))
        assertEquals(CanonicalStatus.AT_HUB, BlueDartStatusMapper.map("Shipment Arrived"))
        assertEquals(CanonicalStatus.IN_TRANSIT, BlueDartStatusMapper.map("Shipment Further Connected"))
        assertEquals(CanonicalStatus.IN_TRANSIT, BlueDartStatusMapper.map("Shipment Redirected On Same Awb"))
        assertEquals(
            CanonicalStatus.REROUTED,
            BlueDartStatusMapper.map("Shipment Redirected On New Airway Bill"),
        )
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, BlueDartStatusMapper.map("Shipment Out For Delivery"))
        assertEquals(CanonicalStatus.FAILED, BlueDartStatusMapper.map("Consignee Not Available"))
        assertEquals(
            CanonicalStatus.FAILED,
            BlueDartStatusMapper.map("Prohibited Area-Entry Restricted For Delivery"),
        )
        assertEquals(CanonicalStatus.PICKED_UP, BlueDartStatusMapper.map("Shipment Picked Up"))
        assertEquals(
            CanonicalStatus.RETURN_IN_PROGRESS,
            BlueDartStatusMapper.map("Returned To Origin"),
        )
    }

    @Test
    fun blankAndUnknown_mapToUnknown() {
        assertEquals(CanonicalStatus.UNKNOWN, BlueDartStatusMapper.map(null))
        assertEquals(CanonicalStatus.UNKNOWN, BlueDartStatusMapper.map(""))
        assertEquals(CanonicalStatus.UNKNOWN, BlueDartStatusMapper.map("Gibberish status"))
    }
}
