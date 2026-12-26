package com.pracely.courier.ekart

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
 * Ekart (Flipkart logistics) end-to-end provider.
 *
 * Track surface: `POST` to [TRACK_PATH] on ekartlogistics.com. The endpoint
 * is session-guarded: a GET of the public track page issues a session cookie and a
 * CSRF token (in a `<meta name="csrf-token">` tag) that the POST must echo back in
 * a `csrf-token` header. No account or client secret is involved — this is exactly
 * what the public website does.
 * AuthMode: NONE (session bootstrap only)
 * Website fallback: https://ekartlogistics.com/track/{trackingId}
 */
class EkartCourierProvider(
    private val httpClient: OkHttpClient,
    private val mapper: EkartResponseMapper = EkartResponseMapper(),
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Ekart
    override val displayName: String = "Ekart"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            KNOWN_PREFIXES.any { n.startsWith(it) } && n.matches(TRACKING_STRICT) ->
                DetectionConfidence.HIGH
            n.matches(TRACKING_STRICT) -> DetectionConfidence.MEDIUM
            n.matches(TRACKING_LOOSE) -> DetectionConfidence.LOW
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val trackingId = normalizeTracking(trackingNumber).uppercase()
            if (trackingId.isBlank()) {
                return@withContext Outcome.Failure(DomainError.Validation("Tracking number is empty"))
            }
            if (!trackingId.matches(TRACKING_LOOSE)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like an Ekart tracking ID"),
                )
            }

            try {
                val session = bootstrapSession(trackingId)
                    ?: return@withContext Outcome.Failure(
                        DomainError.Network("Couldn't start an Ekart tracking session"),
                    )

                val request = Request.Builder()
                    .url("$baseUrl$TRACK_PATH")
                    .post("""{"tracking_ids":"$trackingId"}""".toRequestBody(JSON_TYPE))
                    .header("Accept", "application/json")
                    .header("csrf-token", session.csrfToken)
                    .header("Cookie", session.cookieHeader)
                    .header("Origin", baseUrl)
                    .header("Referer", "$baseUrl/track/$trackingId")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body.string()
                    when {
                        response.code == 404 ->
                            Outcome.Failure(DomainError.NotFound("Tracking ID not found"))
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Ekart rate limited this device"))
                        response.code == 403 || response.code == 205 ->
                            Outcome.Failure(DomainError.Blocked("Ekart blocked the request"))
                        !response.isSuccessful ->
                            Outcome.Failure(DomainError.Network("Ekart HTTP ${response.code}"))
                        body.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Empty response from Ekart"))
                        else -> mapper.map(TrackingNumber(trackingId), body, System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Ekart"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Ekart track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String =
        "$DEFAULT_BASE_URL/track/${normalizeTracking(trackingNumber).uppercase()}"

    /** GET the public track page to obtain the session cookies and CSRF token. */
    private fun bootstrapSession(trackingId: String): Session? {
        val request = Request.Builder()
            .url("$baseUrl/track/$trackingId")
            .get()
            .header("Accept", "text/html")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val html = response.body.string()
            val token = CSRF_META.find(html)?.groupValues?.get(1) ?: return null
            val cookies = response.headers.values("Set-Cookie")
                .mapNotNull { it.substringBefore(';').takeIf { c -> c.contains('=') } }
            if (cookies.isEmpty()) return null
            return Session(csrfToken = token, cookieHeader = cookies.joinToString("; "))
        }
    }

    private data class Session(val csrfToken: String, val cookieHeader: String)

    companion object {
        const val DEFAULT_BASE_URL = "https://ekartlogistics.com"
        private const val TRACK_PATH = "/ekartlogistics-web-routes-api/ekartlogistics-web-proxy/trackings/v2"

        /** Flipkart-family prefixes seen in the wild. The ones starting with MY are Myntra orders. */
        private val KNOWN_PREFIXES =
            listOf("FMPC", "FMPP", "FMPR", "MYNT", "MYEP", "MYSP", "SRTP", "CNTD", "WSRC")

        /** Four letters + 10–13 digits, e.g. FMPC0000000001. */
        private val TRACKING_STRICT = Regex("^[A-Z]{4}\\d{10,13}$")
        private val TRACKING_LOOSE = Regex("^[A-Z]{2,5}[A-Z0-9]{8,18}$")

        private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()
        private val CSRF_META = Regex("name=\"csrf-token\"\\s+content=\"([^\"]+)\"")
    }
}
