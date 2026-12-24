package com.pracely.courier.xpressbees

import com.pracely.courier.api.BaseCourierProvider
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.courier.DetectionResult
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Xpressbees end-to-end provider (DIRECT).
 *
 * Track surface mirrors the public website:
 * 1. `GET https://altcha-api.xbees.in/v1/challenge` — public ALTCHA PoW
 * 2. Solve PoW on-device (no secrets)
 * 3. `POST /api/tracking` with `{ awbNo, altchaPayload }`
 * 4. `GET /api/tracking/{shippingId}` for milestone history
 *
 * AuthMode: EPHEMERAL_CHALLENGE (public ALTCHA PoW, same as the browser widget)
 * Website fallback: https://www.xpressbees.com/shipment/tracking?awbNo=
 */
class XpressbeesCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: XpressbeesResponseMapper = XpressbeesResponseMapper(),
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val challengeUrl: String = DEFAULT_CHALLENGE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Xpressbees
    override val displayName: String = "Xpressbees"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            n.matches(AWB_XB_PREFIX) -> DetectionConfidence.HIGH
            // Meesho / XB numeric AWBs are commonly 14–15 digits starting 133/134/143.
            n.matches(AWB_SERIES) -> DetectionConfidence.HIGH
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    @Suppress("CyclomaticComplexMethod") // HTTP outcome → DomainError table.
    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val awb = normalizeTracking(trackingNumber).uppercase()
            if (awb.isBlank()) {
                return@withContext Outcome.Failure(DomainError.Validation("Tracking number is empty"))
            }
            if (!awb.matches(AWB_LOOSE)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like an Xpressbees AWB"),
                )
            }

            try {
                val altchaPayload = fetchAndSolveAltcha()
                    ?: return@withContext Outcome.Failure(
                        DomainError.Blocked("Couldn't complete Xpressbees tracking challenge"),
                    )

                val listBody = postTrackingList(awb, altchaPayload)
                when {
                    listBody.code == 404 ->
                        return@withContext Outcome.Failure(DomainError.NotFound("Tracking ID not found"))
                    listBody.code == 429 ->
                        return@withContext Outcome.Failure(DomainError.Blocked("Xpressbees rate limited this device"))
                    listBody.code == 400 && listBody.body.contains("recaptcha", ignoreCase = true) ->
                        return@withContext Outcome.Failure(
                            DomainError.Blocked("Xpressbees rejected the tracking challenge"),
                        )
                    listBody.code !in 200..299 ->
                        return@withContext Outcome.Failure(DomainError.Network("Xpressbees HTTP ${listBody.code}"))
                    listBody.body.isBlank() ->
                        return@withContext Outcome.Failure(DomainError.Parse("Empty response from Xpressbees"))
                }

                val shippingId = mapper.shippingIdFromList(listBody.body, awb) ?: awb
                val history = getTrackingHistory(shippingId)
                val historyBody = when {
                    history.code in 200..299 && history.body.isNotBlank() &&
                        !history.body.trimStart().startsWith("<") -> history.body
                    else -> """{"status":null,"data":[]}"""
                }

                mapper.map(
                    trackingNumber = TrackingNumber(awb),
                    historyBody = historyBody,
                    listBody = listBody.body,
                    fetchedAt = System.currentTimeMillis(),
                )
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Xpressbees"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Xpressbees track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String =
        "$DEFAULT_BASE_URL/shipment/tracking?awbNo=${normalizeTracking(trackingNumber).uppercase()}"

    private fun fetchAndSolveAltcha(): String? {
        val request = Request.Builder()
            .url(challengeUrl)
            .get()
            .header("Accept", "application/json")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            return XpressbeesAltchaSolver.solveChallengeJson(body)
        }
    }

    private fun postTrackingList(awb: String, altchaPayload: String): HttpBody {
        val json = """{"awbNo":"$awb","altchaPayload":"$altchaPayload"}"""
        val request = Request.Builder()
            .url("$baseUrl/api/tracking")
            .post(json.toRequestBody(JSON_TYPE))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("Origin", baseUrl)
            .header("Referer", trackingWebsiteUrl(TrackingNumber(awb)))
            .build()
        httpClient.newCall(request).execute().use { response ->
            return HttpBody(response.code, response.body?.string().orEmpty())
        }
    }

    private fun getTrackingHistory(shippingId: String): HttpBody {
        val request = Request.Builder()
            .url("$baseUrl/api/tracking/$shippingId")
            .get()
            .header("Accept", "application/json")
            .header("Origin", baseUrl)
            .header("Referer", "$baseUrl/shipment/tracking")
            .build()
        httpClient.newCall(request).execute().use { response ->
            return HttpBody(response.code, response.body?.string().orEmpty())
        }
    }

    private data class HttpBody(val code: Int, val body: String)

    companion object {
        const val DEFAULT_BASE_URL = "https://www.xpressbees.com"
        const val DEFAULT_CHALLENGE_URL = "https://altcha-api.xbees.in/v1/challenge"

        private val AWB_XB_PREFIX = Regex("^XB\\d{9,13}$")

        /** e.g. 14330915212100 (14) · 134096116240415 (15, Meesho SMS). */
        private val AWB_SERIES = Regex("^(133|134|143)\\d{11,12}$")
        private val AWB_LOOSE = Regex("^(?:XB\\d{9,13}|(?:133|134|143)\\d{11,12}|\\d{12,16})$")

        private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
