package com.pracely.courier.trackon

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
 * Trackon end-to-end provider.
 *
 * Track surface: the public tracking page, `GET /courier-tracking?awb=`. It is
 * rendered on the server and needs no key, session or JavaScript.
 * AuthMode: NONE
 * Website fallback: the same page.
 *
 * AWB shape: 7–12 characters, typically numeric.
 */
class TrackonCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: TrackonResponseMapper = TrackonResponseMapper(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Trackon
    override val displayName: String = "Trackon"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            // 7–9 digits collide less with Blue Dart (10–11) / Delhivery (12+).
            n.matches(AWB_SHORT) -> DetectionConfidence.HIGH
            n.matches(AWB_LOOSE) -> DetectionConfidence.MEDIUM
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val awb = normalizeTracking(trackingNumber).uppercase()
            if (!awb.matches(AWB_LOOSE)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a Trackon tracking number"),
                )
            }

            val request = Request.Builder()
                .url(pageUrl(awb))
                .get()
                .header("Accept", "text/html")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    when {
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Trackon rate limited this device"))
                        response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("Trackon blocked the request"))
                        !response.isSuccessful ->
                            Outcome.Failure(DomainError.Network("Trackon HTTP ${response.code}"))
                        else ->
                            mapper.map(TrackingNumber(awb), response.body.string(), System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Trackon"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Trackon track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String =
        pageUrl(normalizeTracking(trackingNumber))

    private fun pageUrl(awb: String): String =
        TRACK_URL.toHttpUrl().newBuilder().addQueryParameter("awb", awb).build().toString()

    companion object {
        const val TRACK_URL = "https://www.trackon.in/courier-tracking"

        /** Shorter numeric AWBs — Trackon's distinctive range vs Blue Dart / Delhivery. */
        private val AWB_SHORT = Regex("^\\d{7,9}$")
        private val AWB_LOOSE = Regex("^[A-Z0-9]{7,12}$")
    }
}
