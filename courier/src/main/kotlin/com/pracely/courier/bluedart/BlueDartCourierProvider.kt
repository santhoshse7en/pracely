package com.pracely.courier.bluedart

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
 * Blue Dart end-to-end provider.
 *
 * Track surface: the public third-party result page
 * `GET /trackdartresultthirdparty?trackFor=0&trackNo=` on bluedart.com — the
 * same server-rendered page Blue Dart hands out for external deep links. No
 * key, no session, no JavaScript. The licensed ShipmentTrack XML API stays off
 * the table (PRIVACY.md: no client secrets in the APK).
 * AuthMode: NONE
 * Website fallback: https://www.bluedart.com/tracking?trackFor=0&trackNo={awb}
 */
class BlueDartCourierProvider(
    private val httpClient: OkHttpClient,
    private val mapper: BlueDartResponseMapper = BlueDartResponseMapper(),
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.BlueDart
    override val displayName: String = "Blue Dart"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber)
        val confidence = when {
            // Blue Dart's standard AWB is 11 digits (e.g. 36127498223); Delhivery
            // starts at 12, so an 11-digit numeric routes here with confidence.
            n.matches(AWB_11_DIGITS) -> DetectionConfidence.HIGH
            // Older 10-digit AWBs exist too; no other courier claims them strongly.
            n.matches(AWB_10_DIGITS) -> DetectionConfidence.MEDIUM
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val awb = normalizeTracking(trackingNumber)
            if (awb.isBlank()) {
                return@withContext Outcome.Failure(DomainError.Validation("Tracking number is empty"))
            }
            if (!awb.matches(AWB_LOOSE)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a Blue Dart waybill"),
                )
            }

            val url = baseUrl.toHttpUrl().newBuilder()
                .addPathSegment("trackdartresultthirdparty")
                .addQueryParameter("trackFor", "0")
                .addQueryParameter("trackNo", awb)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "text/html")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    when {
                        response.code == 404 ->
                            Outcome.Failure(DomainError.NotFound("Waybill not found"))
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Blue Dart rate limited this device"))
                        response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("Blue Dart blocked the request"))
                        !response.isSuccessful ->
                            Outcome.Failure(DomainError.Network("Blue Dart HTTP ${response.code}"))
                        body.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Empty response from Blue Dart"))
                        else -> mapper.map(TrackingNumber(awb), body, System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Blue Dart"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Blue Dart track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String =
        "$DEFAULT_BASE_URL/tracking?trackFor=0&trackNo=${normalizeTracking(trackingNumber)}"

    companion object {
        const val DEFAULT_BASE_URL = "https://www.bluedart.com"

        private val AWB_10_DIGITS = Regex("^\\d{10}$")
        private val AWB_11_DIGITS = Regex("^\\d{11}$")
        private val AWB_LOOSE = Regex("^\\d{9,12}$")
    }
}
