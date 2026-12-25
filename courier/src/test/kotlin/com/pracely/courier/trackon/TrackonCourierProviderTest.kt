package com.pracely.courier.trackon

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackonCourierProviderTest {

    private val provider = TrackonCourierProvider(OkHttpClient())
    private val requests = mutableListOf<Request>()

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
    fun access_isDirect() {
        assertEquals(CourierAccess.DIRECT, provider.access)
        assertTrue(provider.capabilities.contains(CourierCapability.TRACK))
    }

    @Test
    fun track_asksTrackonsPublicPage() {
        val outcome = track("100000000001", code = 200, body = fixture("delivered"))

        assertEquals("GET", requests.single().method)
        assertEquals(
            "https://www.trackon.in/courier-tracking?awb=100000000001",
            requests.single().url.toString(),
        )
        assertEquals(CanonicalStatus.DELIVERED, (outcome as Outcome.Success).value.status)
    }

    @Test
    fun track_reportsRefusalsAndOutages() {
        assertTrue(errorFor(403) is DomainError.Blocked)
        assertTrue(errorFor(429) is DomainError.Blocked)
        assertTrue(errorFor(503) is DomainError.Network)
    }

    @Test
    fun track_rejectsAnImpossibleNumberWithoutAskingTrackon() {
        val outcome = track("12", code = 200, body = "")
        assertTrue((outcome as Outcome.Failure).error is DomainError.Validation)
        assertTrue(requests.isEmpty())
    }

    private fun errorFor(code: Int) = (track("100000000001", code, "") as Outcome.Failure).error

    private fun track(number: String, code: Int, body: String) = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requests += chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(code).message("").body(body.toResponseBody()).build()
        }.build()
        TrackonCourierProvider(client).track(TrackingNumber(number))
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackon/$name.html")).readText()
}
