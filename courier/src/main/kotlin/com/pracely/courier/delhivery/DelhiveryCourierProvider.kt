package com.pracely.courier.delhivery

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
import java.util.concurrent.TimeUnit

/**
 * Delhivery end-to-end provider.
 *
 * Track surface: public web API `GET /v3/unified-tracking-new?wbn=` (no client secrets in APK).
 * Requires Origin/Referer headers — Delhivery retired `dlv-web-api.delhivery.com`.
 * AuthMode: NONE
 * Website fallback: https://www.delhivery.com/track-v2/package/{wbn}
 */
class DelhiveryCourierProvider(
    private val httpClient: OkHttpClient = defaultClient(),
    private val mapper: DelhiveryResponseMapper = DelhiveryResponseMapper(),
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Delhivery
    override val displayName: String = "Delhivery"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber)
        val confidence = when {
            // Xpressbees Meesho-series AWBs (133/134/143…) look numeric like Delhivery;
            // leave them for Xpressbees HIGH rather than claiming STRICT here.
            n.matches(XPRESSBEES_SERIES) -> DetectionConfidence.NONE
            n.matches(WAYBILL_STRICT) -> DetectionConfidence.HIGH
            n.matches(WAYBILL_LOOSE) -> DetectionConfidence.MEDIUM
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val waybill = normalizeTracking(trackingNumber)
            if (waybill.isBlank()) {
                return@withContext Outcome.Failure(DomainError.Validation("Tracking number is empty"))
            }
            if (!waybill.matches(WAYBILL_LOOSE)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a Delhivery waybill"),
                )
            }

            val url = baseUrl.toHttpUrl().newBuilder()
                .addPathSegments("v3/unified-tracking-new")
                .addQueryParameter("wbn", waybill)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .header("Origin", DELHIVERY_ORIGIN)
                .header("Referer", trackingWebsiteUrl(trackingNumber))
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    when {
                        response.code == 404 ->
                            Outcome.Failure(DomainError.NotFound("Waybill not found"))
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Delhivery rate limited this device"))
                        response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("Delhivery blocked the request"))
                        !response.isSuccessful ->
                            Outcome.Failure(
                                DomainError.Network("Delhivery HTTP ${response.code}"),
                            )
                        body.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Empty response from Delhivery"))
                        else -> mapper.map(TrackingNumber(waybill), body, System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Delhivery"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Delhivery track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String =
        "https://www.delhivery.com/track-v2/package/${normalizeTracking(trackingNumber)}"

    companion object {
        const val DEFAULT_BASE_URL = "https://dlv-api.delhivery.com"
        private const val DELHIVERY_ORIGIN = "https://www.delhivery.com"

        /**
         * Delhivery waybills are 12–15 digits. 11-digit numerics are Blue Dart's
         * standard AWB shape, so Delhivery must not claim them strongly.
         */
        private val WAYBILL_STRICT = Regex("^\\d{12,15}$")
        private val WAYBILL_LOOSE = Regex("^[A-Za-z0-9]{10,20}$")

        /** Shared with Xpressbees — Meesho/XB numeric series. */
        private val XPRESSBEES_SERIES = Regex("^(133|134|143)\\d{11,12}$")

        fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()
    }
}
