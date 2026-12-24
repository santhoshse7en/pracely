package com.pracely.courier.trackon

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackonCourierProviderTest {

    private val provider = TrackonCourierProvider()

    @Test
    fun shortNumeric_isHighConfidence() {
        val result = provider.detect(TrackingNumber("123456789"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun twelveDigit_isMedium() {
        // Yields to Delhivery HIGH on the same shape in the full registry.
        val result = provider.detect(TrackingNumber("123456789012"))
        assertEquals(DetectionConfidence.MEDIUM, result.confidence)
    }

    @Test
    fun tooShort_isNone() {
        val result = provider.detect(TrackingNumber("123456"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun websiteUrl_includesAwb() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("123456789"))
        assertTrue(url.contains("123456789"))
        assertTrue(url.startsWith("https://www.trackon.in/courier-tracking"))
    }

    @Test
    fun access_isWebsiteOnlyForNow() {
        assertEquals(CourierAccess.UNSUPPORTED, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.DETECT))
        assertTrue(!provider.capabilities.contains(CourierCapability.TRACK))
    }

    @Test
    fun track_returnsUnsupported() = runBlocking {
        val outcome = provider.track(TrackingNumber("123456789"))
        assertTrue((outcome as Outcome.Failure).error is DomainError.Unsupported)
    }
}
