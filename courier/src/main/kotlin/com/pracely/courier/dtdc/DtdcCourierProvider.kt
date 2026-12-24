package com.pracely.courier.dtdc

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
 * DTDC provider — in-app track via Pracely thin proxy (merchant API).
 *
 * Device never holds `x-access-token` / api-key (PRIVACY.md).
 * AuthMode: PROXY_SECRET (proxy-side ACCESS_TOKEN)
 *
 * Website fallback remains available when the proxy is unset or unavailable.
 */
class DtdcCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: DtdcResponseMapper = DtdcResponseMapper(),
    private val proxyBaseUrl: String = "",
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Dtdc
    override val displayName: String = "DTDC"
    override val access: CourierAccess = CourierAccess.PROXY_REQUIRED
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT, CourierCapability.ETA)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            n.matches(CONSIGNMENT_STRICT) -> DetectionConfidence.HIGH
            n.matches(CONSIGNMENT_LOOSE) -> DetectionConfidence.LOW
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
            if (!awb.matches(CONSIGNMENT_LOOSE) && !awb.matches(CONSIGNMENT_STRICT)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a DTDC consignment number"),
                )
            }

            val base = proxyBaseUrl.trim().trimEnd('/')
            if (base.isBlank()) {
                return@withContext Outcome.Failure(
                    DomainError.Unsupported(
                        "DTDC status opens on their website. Your shipment stays saved here.",
                    ),
                )
            }

            val url = base.toHttpUrl().newBuilder()
                .addPathSegments("v1/track/dtdc")
                .addQueryParameter("awb", awb)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    when {
                        response.code == 404 ->
                            if (body.isNotBlank()) {
                                mapper.map(TrackingNumber(awb), body, System.currentTimeMillis())
                            } else {
                                Outcome.Failure(DomainError.NotFound("Shipment not found on DTDC"))
                            }
                        response.code == 429 ->
                            Outcome.Failure(DomainError.Blocked("DTDC rate limited this device"))
                        response.code == 403 ->
                            Outcome.Failure(DomainError.Blocked("DTDC blocked the request"))
                        response.code == 503 ->
                            Outcome.Failure(
                                DomainError.Unsupported(
                                    "DTDC status opens on their website. Your shipment stays saved here.",
                                ),
                            )
                        !response.isSuccessful && body.isBlank() ->
                            Outcome.Failure(DomainError.Network("Couldn't reach DTDC right now"))
                        body.isBlank() ->
                            Outcome.Failure(DomainError.Parse("Couldn't read DTDC tracking data"))
                        else -> mapper.map(TrackingNumber(awb), body, System.currentTimeMillis())
                    }
                }
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach DTDC right now"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Couldn't update DTDC right now", t))
            }
        }

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String =
        "https://www.dtdc.com/track-your-shipment/?awb=${normalizeTracking(trackingNumber).uppercase()}"

    companion object {
        private val CONSIGNMENT_STRICT = Regex("^[A-Z]\\d{8,10}$")
        private val CONSIGNMENT_LOOSE = Regex("^[A-Z][A-Z0-9]{7,11}$")
    }
}
