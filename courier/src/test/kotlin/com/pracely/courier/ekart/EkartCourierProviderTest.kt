package com.pracely.courier.ekart

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Test

class EkartCourierProviderTest {

    @Test
    fun detect_isCertainAboutMyntraNumbers() {
        val provider = EkartCourierProvider(OkHttpClient())
        listOf("MYEP0000000001", "mysp0000000001").forEach {
            assertEquals(it, DetectionConfidence.HIGH, provider.detect(TrackingNumber(it)).confidence)
        }
    }

    @Test
    fun track_sendsTheSessionToEkartsTrackingAddress() {
        val site = FakeEkartSite()
        val provider = EkartCourierProvider(OkHttpClient.Builder().addInterceptor(site).build())

        val outcome = runBlocking { provider.track(TrackingNumber("fmpc0000000001")) }

        val lookup = site.requests.last()
        assertEquals("POST", lookup.method)
        assertEquals(
            "https://ekartlogistics.com/ekartlogistics-web-routes-api/ekartlogistics-web-proxy/trackings/v2",
            lookup.url.toString(),
        )
        assertEquals("""{"tracking_ids":"FMPC0000000001"}""", lookup.bodyText())
        assertEquals("token-1", lookup.header("csrf-token"))
        assertEquals("session=abc; session.sig=def", lookup.header("Cookie"))
        assertEquals(CanonicalStatus.DELIVERED, (outcome as Outcome.Success).value.status)
    }

    /** Answers like ekartlogistics.com: a page with a session, then the tracking data. */
    private class FakeEkartSite : Interceptor {
        val requests = mutableListOf<Request>()

        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request().also(requests::add)
            val reply = Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
            return if (request.url.encodedPath.endsWith("/trackings/v2")) {
                reply.body(DELIVERED.toResponseBody("application/json".toMediaType())).build()
            } else {
                reply
                    .addHeader("Set-Cookie", "session=abc; path=/; httponly")
                    .addHeader("Set-Cookie", "session.sig=def; path=/; httponly")
                    .body(PAGE.toResponseBody("text/html".toMediaType()))
                    .build()
            }
        }
    }

    private fun Request.bodyText(): String = Buffer().also { body?.writeTo(it) }.readUtf8()

    private companion object {
        const val PAGE = """<html><head><meta name="csrf-token" content="token-1" /></head></html>"""
        const val DELIVERED =
            """{"FMPC0000000001":{"shipmentTrackingDetails":[{"date":1784275140000,"statusDetails":"Delivered"}]}}"""
    }
}
