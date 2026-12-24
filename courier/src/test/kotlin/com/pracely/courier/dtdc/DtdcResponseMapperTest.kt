package com.pracely.courier.dtdc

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

class DtdcResponseMapperTest {
    private val mapper = DtdcResponseMapper()

    @Test
    fun deliveredFixture_mapsTerminalStatus() {
        val outcome = mapper.map(TrackingNumber("D1005560078"), fixture("success_delivered.json"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(4, snapshot.events.size)
        assertEquals(CanonicalStatus.CREATED, snapshot.events.first().status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertEquals(1_753_209_000_000L, snapshot.etaEpochMillis)
    }

    @Test
    fun inTransitFixture_prefersProviderRollup() {
        val outcome = mapper.map(TrackingNumber("D1005560078"), fixture("success_in_transit.json"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.IN_TRANSIT, snapshot.status)
        assertEquals(CanonicalStatus.AT_HUB, snapshot.events.last().status)
    }

    @Test
    fun notFoundFixture_returnsFailure() {
        val outcome = mapper.map(TrackingNumber("X000"), fixture("not_found.json"), 1_000L)
        assertTrue(outcome is Outcome.Failure)
        assertTrue((outcome as Outcome.Failure).error is DomainError.NotFound)
    }

    @Test
    fun malformedJson_returnsParseFailure() {
        val outcome = mapper.map(TrackingNumber("D1005560078"), "not json {", 1_000L)
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("dtdc/$name")!!.bufferedReader().readText()
}

class DtdcStatusMapperTest {
    @Test
    fun acceptsCanonicalNamesAndKeywords() {
        assertEquals(CanonicalStatus.DELIVERED, DtdcStatusMapper.map("DELIVERED"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, DtdcStatusMapper.map("Out for Delivery"))
        assertEquals(CanonicalStatus.CREATED, DtdcStatusMapper.map("Booked"))
    }
}

class DtdcCourierProviderTest {
    private val provider = DtdcCourierProvider()

    @Test
    fun metadata_isProxyRequiredWithTrack() {
        assertEquals(CourierAccess.PROXY_REQUIRED, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.TRACK))
        assertTrue(provider.capabilities.contains(CourierCapability.DETECT))
    }

    @Test
    fun detect_strictConsignmentIsHigh() {
        assertEquals(
            DetectionConfidence.HIGH,
            provider.detect(TrackingNumber("D1005560078")).confidence,
        )
    }

    @Test
    fun track_withoutProxyUrl_isUnsupported() {
        val outcome = kotlinx.coroutines.runBlocking {
            provider.track(TrackingNumber("D1005560078"))
        }
        assertTrue((outcome as Outcome.Failure).error is DomainError.Unsupported)
    }

    @Test
    fun websiteUrl_usesTrackYourShipment() {
        assertEquals(
            "https://www.dtdc.com/track-your-shipment/?awb=D1005560078",
            provider.trackingWebsiteUrl(TrackingNumber("D1005560078")),
        )
    }
}
