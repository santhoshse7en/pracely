package com.pracely.courier.shreemaruti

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
 * Shree Maruti / SMILe end-to-end provider (DIRECT).
 *
 * Track surface mirrors the public consumer tracker at tracking.shreemaruti.com:
 * `GET https://apis.delcaper.com/tracking/v2/{AWB}` (same JSON the SMILe SPA uses;
 * prod SPA also points at `apis-hubops.innofulfill.com/tracking/v2`).
 *
 * No merchant secrets — empty `[]` means not found.
 *
 * AuthMode: NONE
 * Website: https://tracking.shreemaruti.com/{AWB}
 */
class ShreeMarutiCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: ShreeMarutiResponseMapper = ShreeMarutiResponseMapper(),
    private val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.ShreeMaruti
    override val displayName: String = "Shree Maruti"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            // Brand-prefixed AWBs (SM…) — distinctive vs Delhivery / Blue Dart.
            n.matches(AWB_SM_PREFIX) -> DetectionConfidence.HIGH
            // Numeric dockets overlap other couriers; stay MEDIUM so they win ties.
            n.matches(AWB_NUMERIC) -> DetectionConfidence.MEDIUM
            n.matches(AWB_ALNUM) -> DetectionConfidence.MEDIUM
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
            if (awb.length < 5) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a Shree Maruti AWB"),
                )
            }

            val request = Request.Builder()
                .url("$apiBaseUrl/${awb}")
                .get()
                .header("Accept", "application/json")
                .header("Origin", TRACKER_ORIGIN)
                .header("Referer", "$TRACKER_ORIGIN/")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    when {
                        response.code == 404 ->
                            Outcome.Failure(DomainError.NotFound("Tracking ID not found"))
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("Shree Maruti rate limited this device"))
                        response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("Shree Maruti blocked the request"))
                        !response.isSuccessful ->
                            Outcome.Failure(DomainError.Network("Shree Maruti HTTP ${response.code}"))
                        body.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Empty response from Shree Maruti"))
                        else -> mapper.map(TrackingNumber(awb), body, System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Shree Maruti"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Shree Maruti track failed", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String {
        val awb = normalizeTracking(trackingNumber).uppercase()
        return "$TRACKER_ORIGIN/$awb"
    }

    companion object {
        /** Public consumer track API used by shreemaruti.com + SMILe tracker. */
        const val DEFAULT_API_BASE_URL = "https://apis.delcaper.com/tracking/v2"
        const val TRACKER_ORIGIN = "https://tracking.shreemaruti.com"

        private val AWB_SM_PREFIX = Regex("^SM[A-Z0-9]{6,16}$")
        private val AWB_NUMERIC = Regex("^\\d{8,14}$")
        private val AWB_ALNUM = Regex("^[A-Z0-9]{6,18}$")
    }
}
