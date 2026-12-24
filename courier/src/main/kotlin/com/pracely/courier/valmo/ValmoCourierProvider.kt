package com.pracely.courier.valmo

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
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Valmo end-to-end provider (DIRECT).
 *
 * Track surface mirrors the public consumer tracker at valmo.in:
 * `GET /api/valmo-web/track-order?request_id=&tracking_id=`
 *
 * No merchant secrets — same public BFF the website SPA calls.
 * Website fallback: https://www.valmo.in/track/{AWB}
 */
class ValmoCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: ValmoResponseMapper = ValmoResponseMapper(),
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Valmo
    override val displayName: String = "Valmo"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            n.matches(AWB_VL_STRICT) || n.matches(AWB_VLR_STRICT) -> DetectionConfidence.HIGH
            n.matches(AWB_VL_LOOSE) || n.matches(AWB_VLR_LOOSE) -> DetectionConfidence.MEDIUM
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val awb = normalizeTracking(trackingNumber).uppercase()
            if (awb.isBlank()) {
                return@withContext Outcome.Failure(DomainError.Validation("Tracking number is empty"))
            }
            if (!awb.matches(AWB_ANY)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a Valmo AWB"),
                )
            }

            val url = baseUrl.toHttpUrl().newBuilder()
                .addPathSegments("api/valmo-web/track-order")
                .addQueryParameter("request_id", System.currentTimeMillis().toString())
                .addQueryParameter("tracking_id", awb)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .header("Origin", VALMO_ORIGIN)
                .header("Referer", "$VALMO_ORIGIN/track")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    when {
                        response.code == 404 ->
                            Outcome.Failure(DomainError.NotFound("Tracking ID not found"))
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Valmo rate limited this device"))
                        response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("Valmo blocked the request"))
                        !response.isSuccessful ->
                            Outcome.Failure(DomainError.Network("Valmo HTTP ${response.code}"))
                        body.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Empty response from Valmo"))
                        else -> mapper.map(TrackingNumber(awb), body, System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Valmo"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Valmo track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String {
        val awb = normalizeTracking(trackingNumber).uppercase()
        return "$VALMO_ORIGIN/track/$awb"
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://www.valmo.in"
        const val VALMO_ORIGIN = "https://www.valmo.in"

        /** Forward shipments: VL + 10–16 digits (e.g. VL0079830856386). */
        private val AWB_VL_STRICT = Regex("^VL\\d{10,16}$")

        /** Return shipments: VLR + 10–16 digits (e.g. VLR082366337922). */
        private val AWB_VLR_STRICT = Regex("^VLR\\d{10,16}$")
        private val AWB_VL_LOOSE = Regex("^VL\\d{8,18}$")
        private val AWB_VLR_LOOSE = Regex("^VLR\\d{8,18}$")
        private val AWB_ANY = Regex("^VLR?\\d{8,18}$")
    }
}
