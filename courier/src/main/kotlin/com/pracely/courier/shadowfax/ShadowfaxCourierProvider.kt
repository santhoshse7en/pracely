package com.pracely.courier.shadowfax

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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Shadowfax end-to-end provider (DIRECT).
 *
 * Track surface mirrors the public consumer tracker:
 * 1. `GET https://tracker.shadowfax.in/` — issues `sfxTrackStaticToken` cookie
 * 2. `GET https://saruman.shadowfax.in/web_app/delivery/track/{AWB}/`
 *    with `Authorization: Token <sfxTrackStaticToken>`
 *
 * This is the same public client token the website uses — not a merchant Flash
 * API key. No secrets ship in the APK.
 *
 * AuthMode: NONE (session bootstrap only)
 * Website fallback: https://tracker.shadowfax.in/?awb=
 */
class ShadowfaxCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: ShadowfaxResponseMapper = ShadowfaxResponseMapper(),
    private val trackerUrl: String = DEFAULT_TRACKER_URL,
    private val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Shadowfax
    override val displayName: String = "Shadowfax"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            // Official support guidance: SF********** or R********** (often + letter suffix).
            n.matches(AWB_SF_STRICT) || n.matches(AWB_R_STRICT) -> DetectionConfidence.HIGH
            n.matches(AWB_SF_LOOSE) || n.matches(AWB_R_LOOSE) -> DetectionConfidence.MEDIUM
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
            if (!awb.matches(AWB_ANY)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a Shadowfax AWB"),
                )
            }

            try {
                val token = bootstrapStaticToken()
                    ?: return@withContext Outcome.Failure(
                        DomainError.Network("Couldn't start a Shadowfax tracking session"),
                    )

                val request = Request.Builder()
                    .url("$apiBaseUrl/web_app/delivery/track/$awb/")
                    .get()
                    .header("Accept", "application/json")
                    .header("Authorization", "Token $token")
                    .header("Origin", trackerUrl.trimEnd('/'))
                    .header("Referer", "$trackerUrl?awb=$awb")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    when {
                        response.code == 401 || response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("Shadowfax rejected the tracking session"))
                        response.code == 404 ->
                            Outcome.Failure(DomainError.NotFound("Tracking ID not found"))
                        response.code == 400 -> {
                            // Shadowfax returns 400 + message for unknown AWBs.
                            val mapped = mapper.map(TrackingNumber(awb), body, System.currentTimeMillis())
                            if (mapped is Outcome.Failure && mapped.error is DomainError.NotFound) {
                                mapped
                            } else {
                                Outcome.Failure(DomainError.NotFound("Tracking ID not found on Shadowfax"))
                            }
                        }
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Shadowfax rate limited this device"))
                        !response.isSuccessful ->
                            Outcome.Failure(DomainError.Network("Shadowfax HTTP ${response.code}"))
                        body.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Empty response from Shadowfax"))
                        else -> mapper.map(TrackingNumber(awb), body, System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Shadowfax"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Shadowfax track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String {
        val awb = normalizeTracking(trackingNumber).uppercase()
        return "$DEFAULT_TRACKER_URL?awb=$awb"
    }

    /** GET the public tracker SPA to obtain `sfxTrackStaticToken` from Set-Cookie. */
    private fun bootstrapStaticToken(): String? {
        val request = Request.Builder()
            .url(trackerUrl)
            .get()
            .header("Accept", "text/html,application/xhtml+xml")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            for (cookie in response.headers.values("Set-Cookie")) {
                val token = STATIC_TOKEN_COOKIE.find(cookie)?.groupValues?.get(1)
                if (!token.isNullOrBlank()) return token
            }
            // Fallback: some CDN responses embed the public client token in the SPA shell.
            val html = response.body?.string().orEmpty()
            return STATIC_TOKEN_EMBED.find(html)?.groupValues?.get(1)
        }
    }

    companion object {
        const val DEFAULT_TRACKER_URL = "https://tracker.shadowfax.in/"
        const val DEFAULT_API_BASE_URL = "https://saruman.shadowfax.in"

        /** e.g. SF3487236798SIN, SF891398043KAK */
        private val AWB_SF_STRICT = Regex("^SF\\d{8,13}[A-Z]{2,3}$")

        /** e.g. R2191503893FPL, R612267653KR */
        private val AWB_R_STRICT = Regex("^R\\d{8,12}[A-Z]{2,3}$")
        private val AWB_SF_LOOSE = Regex("^SF\\d{8,15}$")
        private val AWB_R_LOOSE = Regex("^R\\d{9,14}$")
        private val AWB_ANY = Regex("^(?:SF\\d{8,15}[A-Z]{0,3}|R\\d{8,14}[A-Z]{0,3})$")

        /** Cookie may arrive as `sfxTrackStaticToken=…` or with spaces around `=`. */
        private val STATIC_TOKEN_COOKIE =
            Regex("""sfxTrackStaticToken\s*=\s*([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE)
        private val STATIC_TOKEN_EMBED =
            Regex(
                """sfxTrackStaticToken["']?\s*[:=]\s*["']([A-Za-z0-9]+)["']""",
                RegexOption.IGNORE_CASE,
            )
    }
}
