package com.pracely.courier.zopoxo

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ZopoxoCourierProviderTest {

    private val requests = mutableListOf<Request>()

    @Test
    fun number_isNeverClaimed() {
        val result = ZopoxoCourierProvider().detect(TrackingNumber(AWB))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun track_findsTheShopThenItsScans() {
        val snapshot = (track(LINK, SHOP, fixture("delivered")) as Outcome.Success).value

        assertEquals(
            listOf(
                "https://adminapi.zopoxo.com/api/services/app/OpenApis/GetOrderDetails?awbnumber=$AWB",
                "https://api.zopoxo.com/api/services/app/OpenApis/GetBrandTrackingDetails?tenantid=$GUID",
                "https://api.zopoxo.com/api/services/app/OpenApis/GetTrackingWithAwbOrOrderName" +
                    "?awbororderID=$AWB&tenantID=7",
            ),
            requests.map { it.url.toString() },
        )
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(
            listOf(
                CanonicalStatus.CREATED,
                CanonicalStatus.PICKED_UP,
                CanonicalStatus.AT_HUB,
                CanonicalStatus.IN_TRANSIT,
                CanonicalStatus.DELAYED,
                CanonicalStatus.AT_HUB,
                CanonicalStatus.OUT_FOR_DELIVERY,
                CanonicalStatus.DELIVERED,
            ),
            snapshot.events.map { it.status },
        )
        assertEquals("SAMPLE AREA, BENGALURU, KARNATAKA", snapshot.events.last().location)
        assertEquals(
            Instant.parse("2026-01-05T12:30:00Z").toEpochMilli(),
            snapshot.events.last().eventTimeEpochMillis,
        )
    }

    @Test
    fun unknownNumber_isNotFoundAfterOneLookup() {
        assertTrue(errorFor(reply("\"\"")) is DomainError.NotFound)
        assertEquals(1, requests.size)
    }

    @Test
    fun bookedWithoutScans_isKnownButHasNoStatus() {
        for (none in listOf("null", "[]")) {
            val snapshot = (track(LINK, SHOP, reply(none)) as Outcome.Success).value
            assertEquals(CanonicalStatus.UNKNOWN, snapshot.status)
            assertTrue(snapshot.events.isEmpty())
        }
    }

    @Test
    fun unfamiliarReply_isNeverCalledNotFound() {
        val unfamiliar = listOf(
            arrayOf("<html></html>"),
            arrayOf("{}"),
            arrayOf(reply("null")),
            arrayOf(reply("\"https://zopoxo.com/\"")),
            arrayOf("""{"result":"","success":false}"""),
            arrayOf(LINK, reply("null")),
            arrayOf(LINK, reply("""{"tenantID":"x"}""")),
            arrayOf(LINK, SHOP, reply("{}")),
            arrayOf(LINK, SHOP, reply("[{}]")),
        )
        unfamiliar.forEach { bodies ->
            assertTrue(bodies.last(), errorFor(*bodies) is DomainError.Parse)
        }
    }

    @Test
    fun refusalsAndOutages_areReported() {
        assertTrue(errorFor("", code = 403) is DomainError.Blocked)
        assertTrue(errorFor("", code = 429) is DomainError.Blocked)
        assertTrue(errorFor("", code = 500) is DomainError.Network)
    }

    @Test
    fun impossibleNumber_isRejectedWithoutAskingZopoxo() {
        val outcome = track(LINK, number = "12")
        assertTrue((outcome as Outcome.Failure).error is DomainError.Validation)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun website_isThePageThatTakesANumber() {
        val url = ZopoxoCourierProvider().trackingWebsiteUrl(TrackingNumber(AWB))
        assertEquals("https://zopoxo.com/track-order/", url)
        assertFalse(url.contains(AWB))
    }

    @Test
    fun statusWording_doesNotMistakeAPromiseOrFailureForADelivery() {
        mapOf(
            "SHIPMENT UNDELIVERED" to CanonicalStatus.FAILED,
            "Consignee not available" to CanonicalStatus.FAILED,
            "Shipment will be delivered tomorrow" to CanonicalStatus.UNKNOWN,
            "RTO DELIVERED" to CanonicalStatus.RETURNED,
            "Returned to origin" to CanonicalStatus.RETURN_IN_PROGRESS,
            "Out for pickup" to CanonicalStatus.CREATED,
            "Something new" to CanonicalStatus.UNKNOWN,
        ).forEach { (text, expected) -> assertEquals(text, expected, ZopoxoStatusMapper.map(text)) }
    }

    private fun errorFor(vararg bodies: String, code: Int = 200) =
        (track(*bodies, code = code) as Outcome.Failure).error

    private fun track(vararg bodies: String, number: String = AWB, code: Int = 200): Outcome<TrackingSnapshot> =
        runBlocking {
            requests.clear()
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                val body = bodies[requests.size]
                requests += chain.request()
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(code).message("").body(body.toResponseBody()).build()
            }.build()
            ZopoxoCourierProvider(client).track(TrackingNumber(number))
        }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/zopoxo/$name.json")).readText()

    private companion object {
        const val AWB = "00000000001"
        const val GUID = "00000000-0000-0000-0000-000000000001"
        val LINK = reply("\"https://trackorder.zopoxo.com/#/tracking/order?awbnumber=$AWB&guid=$GUID\"")
        val SHOP = reply("""{"tenantID":7,"tenantGUID":"$GUID"}""")

        fun reply(result: String) = """{"result":$result,"success":true,"error":null}"""
    }
}
