package com.pracely.courier.allcargo

import com.pracely.courier.api.BaseCourierProvider
import com.pracely.courier.gati.GatiResponseMapper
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
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Allcargo Logistics end-to-end provider (DIRECT).
 *
 * After the Allcargo ↔ Gati Express merger, domestic docket tracking uses the
 * same public mobile JSON as Gati:
 * `POST https://www.gati.com/gwebforms/GatijsonDktTrack3.jsp` (`dktno=`).
 *
 * This provider is a separate brand entry (logo + display name) so packages
 * labeled Allcargo still detect cleanly; the track surface is shared, no
 * merchant secrets.
 *
 * AuthMode: NONE
 * Website: https://www.allcargologistics.com/track-shipment
 */
class AllcargoCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: GatiResponseMapper = GatiResponseMapper(),
    private val trackUrl: String = DEFAULT_TRACK_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Allcargo
    override val displayName: String = "Allcargo"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber)
        val confidence = when {
            // Same 9-digit docket shape as Gati Express; Gati is registered
            // first so it wins auto-detect ties — user can still pick Allcargo.
            n.matches(DKT_9) -> DetectionConfidence.HIGH
            n.matches(DKT_8) -> DetectionConfidence.MEDIUM
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val dkt = normalizeTracking(trackingNumber)
            if (dkt.isBlank()) {
                return@withContext Outcome.Failure(DomainError.Validation("Tracking number is empty"))
            }
            if (!dkt.matches(DKT_LOOSE)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like an Allcargo docket"),
                )
            }

            val body = FormBody.Builder()
                .add("dktno", dkt)
                .build()
            val request = Request.Builder()
                .url(trackUrl)
                .post(body)
                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Origin", ALLCARGO_ORIGIN)
                .header("Referer", "$ALLCARGO_ORIGIN/track-shipment")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    when {
                        response.code == 404 ->
                            Outcome.Failure(DomainError.NotFound("Docket not found"))
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Allcargo rate limited this device"))
                        response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("Allcargo blocked the request"))
                        !response.isSuccessful ->
                            Outcome.Failure(DomainError.Network("Allcargo HTTP ${response.code}"))
                        responseBody.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Empty response from Allcargo"))
                        else -> mapper.map(
                            TrackingNumber(dkt),
                            responseBody,
                            System.currentTimeMillis(),
                            courierId = CourierId.Allcargo,
                        )
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Allcargo"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Allcargo track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String {
        val dkt = normalizeTracking(trackingNumber)
        return "$WEBSITE_TRACK?dktno=$dkt"
    }

    companion object {
        const val DEFAULT_TRACK_URL = "https://www.gati.com/gwebforms/GatijsonDktTrack3.jsp"
        const val ALLCARGO_ORIGIN = "https://www.allcargologistics.com"
        const val WEBSITE_TRACK = "https://www.allcargologistics.com/track-shipment"

        private val DKT_9 = Regex("^\\d{9}$")
        private val DKT_8 = Regex("^\\d{8}$")
        private val DKT_LOOSE = Regex("^\\d{8,10}$")
    }
}
