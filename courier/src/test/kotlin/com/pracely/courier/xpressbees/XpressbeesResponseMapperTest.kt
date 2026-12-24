package com.pracely.courier.xpressbees

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class XpressbeesResponseMapperTest {
    private val mapper = XpressbeesResponseMapper()

    @Test
    fun deliveredHistory_mapsFullTimeline() {
        val outcome = mapper.map(
            TrackingNumber("134096116240415"),
            historyBody = fixture("success_history.json"),
            listBody = fixture("success_list.json"),
            fetchedAt = 1_000L,
        )
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(6, snapshot.events.size)
        assertEquals(CanonicalStatus.CREATED, snapshot.events.first().status)
        assertEquals(CanonicalStatus.PICKED_UP, snapshot.events[1].status)
        assertEquals(CanonicalStatus.IN_TRANSIT, snapshot.events[2].status)
        assertEquals(CanonicalStatus.AT_HUB, snapshot.events[3].status)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, snapshot.events[4].status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertEquals("BLR/VGP/LMI - BANGALORE", snapshot.events.last().location)
        assertNotNull(snapshot.etaEpochMillis)
        val times = snapshot.events.mapNotNull { it.eventTimeEpochMillis }
        assertEquals(times, times.sorted())
    }

    @Test
    fun notFound_returnsFailure() {
        val outcome = mapper.map(
            TrackingNumber("000"),
            historyBody = fixture("not_found.json"),
            listBody = null,
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.NotFound)
    }

    @Test
    fun shippingIdFromList_readsDomesticRow() {
        val id = mapper.shippingIdFromList(fixture("success_list.json"), "134096116240415")
        assertEquals("134096116240415", id)
    }

    @Test
    fun htmlBody_returnsParseFailure() {
        val outcome = mapper.map(
            TrackingNumber("134096116240415"),
            historyBody = "<html>spa</html>",
            fetchedAt = 1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("xpressbees/$name")) {
            "Missing fixture xpressbees/$name"
        }.bufferedReader().use { it.readText() }
}

class XpressbeesStatusMapperTest {
    @Test
    fun mapsWebsiteMilestones() {
        assertEquals(CanonicalStatus.CREATED, XpressbeesStatusMapper.map("Data Received"))
        assertEquals(CanonicalStatus.PICKED_UP, XpressbeesStatusMapper.map("PickDone"))
        assertEquals(CanonicalStatus.IN_TRANSIT, XpressbeesStatusMapper.map("InTransit"))
        assertEquals(CanonicalStatus.AT_HUB, XpressbeesStatusMapper.map("Reached at Destination"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, XpressbeesStatusMapper.map("Out for Delivery"))
        assertEquals(CanonicalStatus.DELIVERED, XpressbeesStatusMapper.map("Delivered"))
        assertEquals(CanonicalStatus.RETURN_IN_PROGRESS, XpressbeesStatusMapper.map("Return to Origin"))
        assertEquals(CanonicalStatus.RETURNED, XpressbeesStatusMapper.map("Returned Back to Origin"))
    }
}

class XpressbeesAltchaSolverTest {
    @Test
    fun solvesKnownChallenge() {
        val salt = "testsalt"
        val number = 42
        val challenge = sha256("$salt$number")
        val json = """
            {
              "algorithm":"SHA-256",
              "challenge":"$challenge",
              "maxnumber":100,
              "salt":"$salt",
              "signature":"sig"
            }
        """.trimIndent()
        val payload = XpressbeesAltchaSolver.solveChallengeJson(json)
        assertNotNull(payload)
        val decoded = String(java.util.Base64.getDecoder().decode(payload))
        assertTrue(decoded.contains("\"number\":42"))
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}

class XpressbeesCourierProviderTest {
    private val provider = XpressbeesCourierProvider()

    @Test
    fun detect_meeshoSeriesIsHigh() {
        assertEquals(
            com.pracely.domain.courier.DetectionConfidence.HIGH,
            provider.detect(TrackingNumber("134096116240415")).confidence,
        )
    }

    @Test
    fun websiteUrl_includesAwb() {
        assertEquals(
            "https://www.xpressbees.com/shipment/tracking?awbNo=134096116240415",
            provider.trackingWebsiteUrl(TrackingNumber("134096116240415")),
        )
    }

    @Test
    fun access_isDirectWithTrack() {
        assertEquals(com.pracely.domain.model.CourierAccess.DIRECT, provider.access)
        assertTrue(provider.capabilities.contains(com.pracely.domain.model.CourierCapability.TRACK))
    }
}
