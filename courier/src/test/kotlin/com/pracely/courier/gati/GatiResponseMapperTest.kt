package com.pracely.courier.gati

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GatiResponseMapperTest {
    private val mapper = GatiResponseMapper()

    @Test
    fun deliveredFixture_mapsFullTimelineChronological() {
        val outcome = mapper.map(
            TrackingNumber("400000001"),
            fixture("success_delivered.json"),
            fetchedAt = 1_000L,
        )
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(11, snapshot.events.size)
        assertEquals(CanonicalStatus.CREATED, snapshot.events.first().status)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, snapshot.events[snapshot.events.size - 2].status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertNotNull(snapshot.etaEpochMillis)
        val times = snapshot.events.mapNotNull { it.eventTimeEpochMillis }
        assertEquals(times, times.sorted())
        assertTrue(snapshot.events.any { it.location?.contains("Hyderabad", ignoreCase = true) == true })
    }

    @Test
    fun notFound_returnsFailure() {
        val outcome = mapper.map(
            TrackingNumber("999999999"),
            fixture("not_found.json"),
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.NotFound)
    }

    @Test
    fun htmlBody_returnsParseFailure() {
        val outcome = mapper.map(
            TrackingNumber("400000001"),
            "<html>spa</html>",
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("gati/$name")) {
            "Missing fixture gati/$name"
        }.bufferedReader().use { it.readText() }
}

class GatiStatusMapperTest {
    @Test
    fun mapsStatusesAndMilestoneCodes() {
        assertEquals(CanonicalStatus.DELIVERED, GatiStatusMapper.map("Delivered"))
        assertEquals(CanonicalStatus.DELIVERED, GatiStatusMapper.map("DDLVD"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, GatiStatusMapper.map("Out For Delivery"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, GatiStatusMapper.map("DPDCC"))
        assertEquals(CanonicalStatus.AT_HUB, GatiStatusMapper.map("Arrived At Destination"))
        assertEquals(CanonicalStatus.IN_TRANSIT, GatiStatusMapper.map("Departed From Origin"))
        assertEquals(CanonicalStatus.CREATED, GatiStatusMapper.map("Shipment Booked"))
        assertEquals(CanonicalStatus.CREATED, GatiStatusMapper.map("DCRE"))
    }
}

class GatiCourierProviderTest {

    private val provider = GatiCourierProvider()

    @Test
    fun nineDigit_isHighConfidence() {
        val result = provider.detect(TrackingNumber("400000001"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun eightDigit_isMedium() {
        val result = provider.detect(TrackingNumber("40000000"))
        assertEquals(DetectionConfidence.MEDIUM, result.confidence)
    }

    @Test
    fun elevenDigit_isNotGati() {
        val result = provider.detect(TrackingNumber("10000000002"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun websiteUrl_includesDocket() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("400000001"))
        assertTrue(url.contains("400000001"))
        assertTrue(url.startsWith("https://www.gati.com/"))
    }

    @Test
    fun access_isDirectWithTrack() {
        assertEquals(CourierAccess.DIRECT, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.TRACK))
    }
}
