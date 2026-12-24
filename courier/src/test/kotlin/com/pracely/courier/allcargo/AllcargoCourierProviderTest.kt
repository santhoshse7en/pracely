package com.pracely.courier.allcargo

import com.pracely.courier.gati.GatiResponseMapper
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AllcargoCourierProviderTest {

    private val provider = AllcargoCourierProvider()

    @Test
    fun nineDigit_isHighConfidence() {
        val result = provider.detect(TrackingNumber("409143138"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun elevenDigit_isNotAllcargo() {
        val result = provider.detect(TrackingNumber("36127498223"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun websiteUrl_pointsAtAllcargo() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("409143138"))
        assertTrue(url.contains("409143138"))
        assertTrue(url.startsWith("https://www.allcargologistics.com/track-shipment"))
    }

    @Test
    fun access_isDirectWithTrack() {
        assertEquals(CourierAccess.DIRECT, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.TRACK))
    }

    @Test
    fun sharedMapper_tagsSnapshotAsAllcargo() {
        val body = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("gati/success_delivered.json"),
        ).bufferedReader().use { it.readText() }
        val outcome = GatiResponseMapper().map(
            TrackingNumber("409143138"),
            body,
            fetchedAt = 1_000L,
            courierId = CourierId.Allcargo,
        )
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CourierId.Allcargo, snapshot.courierId)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
    }
}
