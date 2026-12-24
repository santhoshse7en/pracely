package com.pracely.courier.valmo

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

class ValmoResponseMapperTest {
    private val mapper = ValmoResponseMapper()

    @Test
    fun deliveredFixture_mapsTimelineAndSkipsPlaceholders() {
        val outcome = mapper.map(
            TrackingNumber("VL0079830856386"),
            fixture("success_delivered.json"),
            fetchedAt = 1_000L,
        )
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertTrue(snapshot.events.size >= 4)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertTrue(snapshot.events.none { it.description.contains("Future placeholder") })
        val times = snapshot.events.mapNotNull { it.eventTimeEpochMillis }
        assertEquals(times, times.sorted())
        assertTrue(snapshot.events.any { it.description.contains("Picked up", ignoreCase = true) })
        assertTrue(snapshot.events.any { it.description.contains("hub", ignoreCase = true) })
    }

    @Test
    fun notFound_returnsFailure() {
        val outcome = mapper.map(
            TrackingNumber("VL0000000000000"),
            fixture("not_found.json"),
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.NotFound)
    }

    @Test
    fun htmlBody_returnsParseFailure() {
        val outcome = mapper.map(
            TrackingNumber("VL0079830856386"),
            "<html>spa</html>",
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("valmo/$name")) {
            "Missing fixture valmo/$name"
        }.bufferedReader().use { it.readText() }
}

class ValmoStatusMapperTest {
    @Test
    fun mapsOrderEnums() {
        assertEquals(CanonicalStatus.DELIVERED, ValmoStatusMapper.map("ORDER_DELIVERED"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, ValmoStatusMapper.map("ORDER_OUT_FOR_DELIVERY"))
        assertEquals(CanonicalStatus.IN_TRANSIT, ValmoStatusMapper.map("ORDER_SHIPPED"))
        assertEquals(CanonicalStatus.CREATED, ValmoStatusMapper.map("ORDER_CONFIRMED"))
        assertEquals(CanonicalStatus.CANCELLED, ValmoStatusMapper.map("ORDER_CANCELLED"))
        assertEquals(CanonicalStatus.LOST, ValmoStatusMapper.map("ORDER_LOST"))
        assertEquals(CanonicalStatus.FAILED, ValmoStatusMapper.map("ORDER_DELIVERY_FAILED"))
        assertEquals(CanonicalStatus.FAILED, ValmoStatusMapper.map("ORDER_DELIVERY_ATTEMPT_FAILED"))
    }

    @Test
    fun mapsDisplayNames() {
        assertEquals(CanonicalStatus.DELIVERED, ValmoStatusMapper.map("Delivered"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, ValmoStatusMapper.map("Out for Delivery"))
        assertEquals(CanonicalStatus.AT_HUB, ValmoStatusMapper.map("Arrived at Valmo hub"))
        assertEquals(CanonicalStatus.PICKED_UP, ValmoStatusMapper.map("Picked up from seller"))
    }
}

class ValmoCourierProviderTest {

    private val provider = ValmoCourierProvider()

    @Test
    fun vlForward_isHighConfidence() {
        val result = provider.detect(TrackingNumber("VL0079830856386"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun vlrReturn_isHighConfidence() {
        val result = provider.detect(TrackingNumber("VLR082366337922"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun lowercase_isNormalized() {
        val result = provider.detect(TrackingNumber("vl0079830856386"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun delhiveryShape_isNotValmo() {
        val result = provider.detect(TrackingNumber("190418298282"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun websiteUrl_pointsAtTrackPath() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("VL0079830856386"))
        assertTrue(url.contains("VL0079830856386"))
        assertTrue(url.startsWith("https://www.valmo.in/track/"))
    }

    @Test
    fun access_isDirectWithTrack() {
        assertEquals(CourierAccess.DIRECT, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.TRACK))
    }
}
