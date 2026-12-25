package com.pracely.courier.xpressbees

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XpressbeesCourierProviderTest {

    private val provider = XpressbeesCourierProvider()

    @Test
    fun opensOnTheWebsite_andOnlyDetectsInApp() {
        assertEquals(CourierId.Xpressbees, provider.id)
        assertEquals("Xpressbees", provider.displayName)
        assertEquals(CourierAccess.UNSUPPORTED, provider.access)
        assertEquals(setOf(CourierCapability.DETECT), provider.capabilities)
    }

    @Test
    fun knownSeries_areHigh() {
        listOf("134000000000001", "14300000000001", "XB0000000001").forEach { number ->
            assertEquals(number, DetectionConfidence.HIGH, provider.detect(TrackingNumber(number)).confidence)
        }
    }

    @Test
    fun otherNumbers_areNone() {
        listOf("12345", "100000000000001").forEach { number ->
            assertEquals(number, DetectionConfidence.NONE, provider.detect(TrackingNumber(number)).confidence)
        }
    }

    @Test
    fun websiteUrl_includesAwb() {
        assertEquals(
            "https://www.xpressbees.com/shipment/tracking?awbNo=134000000000001",
            provider.trackingWebsiteUrl(TrackingNumber("134000000000001")),
        )
    }

    @Test
    fun track_isUnsupported() = runBlocking {
        val outcome = provider.track(TrackingNumber("134000000000001"))
        assertTrue((outcome as Outcome.Failure).error is DomainError.Unsupported)
    }
}
