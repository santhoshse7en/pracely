package com.pracely.courier.delhivery

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DelhiveryResponseMapperTest {
    private val mapper = DelhiveryResponseMapper()

    @Test
    fun inTransitFixture_prefersProviderRollupOverLastScan() {
        // Rollup says "In Transit" while the latest scan is a hub arrival;
        // STATUS_SYSTEM.md §5 makes the rollup authoritative.
        val outcome = mapper.map(TrackingNumber("123456789012"), fixture("success_in_transit.json"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.IN_TRANSIT, snapshot.status)
        assertEquals(3, snapshot.events.size)
        assertEquals(CanonicalStatus.CREATED, snapshot.events.first().status)
        assertEquals(CanonicalStatus.AT_HUB, snapshot.events.last().status)
        assertNotNull("expectedDeliveryDate must parse into an ETA", snapshot.etaEpochMillis)
    }

    @Test
    fun deliveredFixture_mapsTerminalStatus() {
        val outcome = mapper.map(TrackingNumber("987654321098"), fixture("success_delivered.json"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertEquals(CanonicalStatus.PICKED_UP, snapshot.events.first().status)
    }

    @Test
    fun notFoundFixture_returnsFailure() {
        val outcome = mapper.map(TrackingNumber("000"), fixture("not_found.json"), 1_000L)
        assertTrue(outcome is Outcome.Failure)
    }

    @Test
    fun returnedFixture_mapsReverseFlowAsReturned() {
        val outcome = mapper.map(TrackingNumber("100000000000001"), fixture("success_returned.json"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.RETURNED, snapshot.status)
        assertEquals(1, snapshot.events.size)
        assertEquals("Package returned", snapshot.events.first().description)
        assertEquals("Greater Thane", snapshot.events.first().location)
    }

    @Test
    fun malformedJson_returnsParseFailure() {
        val outcome = mapper.map(TrackingNumber("123456789012"), "not json {", 1_000L)
        val error = (outcome as Outcome.Failure).error
        assertTrue(error is DomainError.Parse)
    }

    @Test
    fun unmappableRollup_fallsBackToLastScan() {
        val body = """
            {
              "data": [{
                "status": "Some future status Delhivery invents",
                "scans": [{
                  "scanDateTime": "2026-07-12T14:05:00",
                  "scanType": "DL",
                  "scan": "Delivered",
                  "cityLocation": "Noida"
                }]
              }]
            }
        """.trimIndent()
        val snapshot = (mapper.map(TrackingNumber("123456789012"), body, 1_000L) as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
    }

    @Test
    fun statusWithoutScans_synthesizesSingleEvent() {
        val body = """{"data": [{"status": "Out for Delivery"}]}"""
        val snapshot = (mapper.map(TrackingNumber("123456789012"), body, 1_000L) as Outcome.Success).value
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, snapshot.status)
        assertEquals(1, snapshot.events.size)
    }

    @Test
    fun contentFingerprint_isStableAcrossIdenticalPayloads() {
        val body = fixture("success_in_transit.json")
        val first = (mapper.map(TrackingNumber("123456789012"), body, 1_000L) as Outcome.Success).value
        val second = (mapper.map(TrackingNumber("123456789012"), body, 9_999L) as Outcome.Success).value
        assertEquals(first.contentFingerprint, second.contentFingerprint)
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("delhivery/$name")) {
            "Missing fixture delhivery/$name"
        }.bufferedReader().use { it.readText() }
}

class DelhiveryStatusMapperTest {
    @Test
    fun mapsCommonStatuses() {
        assertEquals(CanonicalStatus.DELIVERED, DelhiveryStatusMapper.map("Delivered"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, DelhiveryStatusMapper.map("Out for Delivery"))
        assertEquals(CanonicalStatus.PICKED_UP, DelhiveryStatusMapper.map("Picked Up"))
        assertEquals(CanonicalStatus.RETURN_IN_PROGRESS, DelhiveryStatusMapper.map("RTO In Transit"))
        assertEquals(CanonicalStatus.CREATED, DelhiveryStatusMapper.map("Manifest uploaded"))
        assertEquals(CanonicalStatus.FAILED, DelhiveryStatusMapper.map("Consignee unavailable"))
        assertEquals(CanonicalStatus.CANCELLED, DelhiveryStatusMapper.map("Shipment Cancelled"))
        assertEquals(CanonicalStatus.AT_HUB, DelhiveryStatusMapper.map("Arrived at Delhivery hub"))
    }

    @Test
    fun unknownInput_neverThrows_fallsBackToUnknown() {
        assertEquals(CanonicalStatus.UNKNOWN, DelhiveryStatusMapper.map(null))
        assertEquals(CanonicalStatus.UNKNOWN, DelhiveryStatusMapper.map(""))
        assertEquals(CanonicalStatus.UNKNOWN, DelhiveryStatusMapper.map("weird new status 42"))
    }

    @Test
    fun scanTypeShortCodesWin() {
        assertEquals(CanonicalStatus.DELIVERED, DelhiveryStatusMapper.mapScanType("DL", null, null))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, DelhiveryStatusMapper.mapScanType("OF", null, null))
        assertEquals(CanonicalStatus.PICKED_UP, DelhiveryStatusMapper.mapScanType("PP", null, null))
        // UD is generic: falls back to text, then IN_TRANSIT.
        assertEquals(CanonicalStatus.IN_TRANSIT, DelhiveryStatusMapper.mapScanType("UD", "gibberish", null))
        assertEquals(
            CanonicalStatus.AT_HUB,
            DelhiveryStatusMapper.mapScanType("UD", "Pending", "Arrived at Delhivery hub"),
        )
    }
}

class DelhiveryCourierProviderTest {
    private val provider = DelhiveryCourierProvider()

    @Test
    fun detect_digitWaybillIsHighConfidence() {
        assertEquals(DetectionConfidence.HIGH, provider.detect(TrackingNumber("123456789012")).confidence)
    }

    @Test
    fun detect_xpressbeesMeeshoSeries_isNotClaimed() {
        assertEquals(DetectionConfidence.NONE, provider.detect(TrackingNumber("134000000000001")).confidence)
    }

    @Test
    fun detect_alphanumericIsMediumConfidence() {
        assertEquals(DetectionConfidence.MEDIUM, provider.detect(TrackingNumber("AB1234567890")).confidence)
    }

    @Test
    fun detect_shortInputIsNone() {
        assertEquals(DetectionConfidence.NONE, provider.detect(TrackingNumber("123")).confidence)
    }

    @Test
    fun websiteUrl_pointsAtPublicTrackingPage() {
        assertEquals(
            "https://www.delhivery.com/track-v2/package/123456789012",
            provider.trackingWebsiteUrl(TrackingNumber(" 123456789012 ")),
        )
    }
}
