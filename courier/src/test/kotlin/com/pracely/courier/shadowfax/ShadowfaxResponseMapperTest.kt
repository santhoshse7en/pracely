package com.pracely.courier.shadowfax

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

class ShadowfaxResponseMapperTest {
    private val mapper = ShadowfaxResponseMapper()

    @Test
    fun deliveredFixture_mapsFullTimeline() {
        val outcome = mapper.map(
            TrackingNumber("SF0000000001SIN"),
            fixture("success_delivered.json"),
            fetchedAt = 1_000L,
        )
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(5, snapshot.events.size)
        assertEquals(CanonicalStatus.CREATED, snapshot.events.first().status)
        assertEquals(CanonicalStatus.PICKED_UP, snapshot.events[1].status)
        assertEquals(CanonicalStatus.IN_TRANSIT, snapshot.events[2].status)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, snapshot.events[3].status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertNotNull(snapshot.etaEpochMillis)
        val times = snapshot.events.mapNotNull { it.eventTimeEpochMillis }
        assertEquals(times, times.sorted())
    }

    @Test
    fun rtoFixture_prefersReturnInProgressOverFailed() {
        val outcome = mapper.map(
            TrackingNumber("SF0000000001SIN"),
            fixture("success_rto.json"),
            fetchedAt = 1_000L,
        )
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.RETURN_IN_PROGRESS, snapshot.status)
        assertEquals(CanonicalStatus.RETURN_IN_PROGRESS, snapshot.events.last().status)
    }

    @Test
    fun notFound_returnsFailure() {
        val outcome = mapper.map(
            TrackingNumber("SF0000000000XXX"),
            fixture("not_found.json"),
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.NotFound)
    }

    @Test
    fun htmlBody_returnsParseFailure() {
        val outcome = mapper.map(
            TrackingNumber("SF0000000001SIN"),
            "<html>spa</html>",
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("shadowfax/$name")) {
            "Missing fixture shadowfax/$name"
        }.bufferedReader().use { it.readText() }
}

class ShadowfaxStatusMapperTest {
    @Test
    fun mapsCommonStatuses() {
        assertEquals(CanonicalStatus.DELIVERED, ShadowfaxStatusMapper.map("Delivered"))
        assertEquals(CanonicalStatus.DELIVERED, ShadowfaxStatusMapper.map("delivered"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, ShadowfaxStatusMapper.map("Out for Delivery"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, ShadowfaxStatusMapper.map("out_for_delivery"))
        assertEquals(CanonicalStatus.IN_TRANSIT, ShadowfaxStatusMapper.map("In Transit"))
        assertEquals(CanonicalStatus.PICKED_UP, ShadowfaxStatusMapper.map("Picked Up"))
        assertEquals(CanonicalStatus.CREATED, ShadowfaxStatusMapper.map("Order Placed"))
        assertEquals(CanonicalStatus.FAILED, ShadowfaxStatusMapper.map("Delivery Failed"))
        assertEquals(
            CanonicalStatus.RETURN_IN_PROGRESS,
            ShadowfaxStatusMapper.map("The shipment is getting returned to origin"),
        )
        assertEquals(CanonicalStatus.RETURNED, ShadowfaxStatusMapper.map("Returned to Origin"))
    }
}

class ShadowfaxCourierProviderTest {

    private val provider = ShadowfaxCourierProvider()

    @Test
    fun sfWithSuffix_isHighConfidence() {
        val result = provider.detect(TrackingNumber("SF0000000001SIN"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun rPrefixWithSuffix_isHighConfidence() {
        val result = provider.detect(TrackingNumber("R000000001KR"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun sfDigitsOnly_isMedium() {
        val result = provider.detect(TrackingNumber("SF123456789012"))
        assertEquals(DetectionConfidence.MEDIUM, result.confidence)
    }

    @Test
    fun lowercase_isNormalized() {
        val result = provider.detect(TrackingNumber("sf891398043kak"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun delhiveryShape_isNotShadowfax() {
        val result = provider.detect(TrackingNumber("100000000001"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun websiteUrl_pointsAtNewTracker() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("SF0000000001SIN"))
        assertTrue(url.contains("SF0000000001SIN"))
        assertTrue(url.startsWith("https://tracker.shadowfax.in/"))
    }

    @Test
    fun access_isDirectWithTrack() {
        assertEquals(CourierAccess.DIRECT, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.TRACK))
    }
}
