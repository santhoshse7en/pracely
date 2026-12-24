package com.pracely.courier.shreemaruti

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShreeMarutiResponseMapperTest {
    private val mapper = ShreeMarutiResponseMapper()

    @Test
    fun deliveredFixture_mapsChronologicalTimeline() {
        val outcome = mapper.map(
            TrackingNumber("SM1000021123"),
            fixture("success_delivered.json"),
            fetchedAt = 1_000L,
        )
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(6, snapshot.events.size)
        assertEquals(CanonicalStatus.CREATED, snapshot.events.first().status)
        assertEquals(CanonicalStatus.PICKED_UP, snapshot.events[1].status)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, snapshot.events[snapshot.events.size - 2].status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        val times = snapshot.events.mapNotNull { it.eventTimeEpochMillis }
        assertEquals(times, times.sorted())
    }

    @Test
    fun notFoundArray_returnsFailure() {
        val outcome = mapper.map(
            TrackingNumber("ABCDEFGHIJ"),
            fixture("not_found.json"),
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.NotFound)
    }

    @Test
    fun htmlBody_returnsParseFailure() {
        val outcome = mapper.map(
            TrackingNumber("SM1000021123"),
            "<html>spa</html>",
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("shreemaruti/$name")) {
            "Missing fixture shreemaruti/$name"
        }.bufferedReader().use { it.readText() }
}

class ShreeMarutiStatusMapperTest {
    @Test
    fun mapsStatusCodes() {
        assertEquals(CanonicalStatus.DELIVERED, ShreeMarutiStatusMapper.map("delivered"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, ShreeMarutiStatusMapper.map("out_for_delivery"))
        assertEquals(CanonicalStatus.PICKED_UP, ShreeMarutiStatusMapper.map("pickup_completed"))
        assertEquals(CanonicalStatus.AT_HUB, ShreeMarutiStatusMapper.map("inscan_at_hub"))
        assertEquals(CanonicalStatus.AT_HUB, ShreeMarutiStatusMapper.map("reachedathub"))
        assertEquals(CanonicalStatus.IN_TRANSIT, ShreeMarutiStatusMapper.map("intransittohub"))
        assertEquals(CanonicalStatus.CREATED, ShreeMarutiStatusMapper.map("pickup_awaited"))
        assertEquals(CanonicalStatus.FAILED, ShreeMarutiStatusMapper.map("not_picked_up"))
    }
}

class ShreeMarutiCourierProviderTest {

    private val provider = ShreeMarutiCourierProvider()

    @Test
    fun smPrefix_isHighConfidence() {
        val result = provider.detect(TrackingNumber("SM1000021123"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun numeric_isMedium() {
        val result = provider.detect(TrackingNumber("1000021123"))
        assertEquals(DetectionConfidence.MEDIUM, result.confidence)
    }

    @Test
    fun websiteUrl_pointsAtSmileTracker() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("SM1000021123"))
        assertTrue(url.contains("SM1000021123"))
        assertTrue(url.startsWith("https://tracking.shreemaruti.com/"))
    }

    @Test
    fun access_isDirectWithTrack() {
        assertEquals(CourierAccess.DIRECT, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.TRACK))
    }
}
