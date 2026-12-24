package com.pracely.courier.stcourier

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StCourierCourierProviderTest {

    private val provider = StCourierCourierProvider()

    @Test
    fun idAndAccess() {
        assertEquals(CourierId.StCourier, provider.id)
        assertEquals("ST Courier", provider.displayName)
        assertEquals(CourierAccess.UNSUPPORTED, provider.access)
    }

    @Test
    fun numericAwb_isMedium() {
        val result = provider.detect(TrackingNumber("12345678901"))
        assertEquals(DetectionConfidence.MEDIUM, result.confidence)
    }

    @Test
    fun stPrefix_isHigh() {
        val result = provider.detect(TrackingNumber("ST1234567890"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun shortNumber_isNone() {
        val result = provider.detect(TrackingNumber("12345"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun websiteUrl_includesAwb() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("12345678901"))
        assertTrue(url.contains("awb_no=12345678901"))
        assertTrue(url.startsWith(StCourierCourierProvider.TRACK_URL))
    }

    @Test
    fun track_isUnsupported() = runBlocking {
        val outcome = provider.track(TrackingNumber("12345678901"))
        assertTrue(outcome is Outcome.Failure)
        assertTrue((outcome as Outcome.Failure).error is DomainError.Unsupported)
    }
}
