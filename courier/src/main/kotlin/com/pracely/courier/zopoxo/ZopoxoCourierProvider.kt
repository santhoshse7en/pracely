package com.pracely.courier.zopoxo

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
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Zopoxo end-to-end provider. Shops book parcels through Zopoxo, and a partner
 * courier such as Blue Dart carries them.
 *
 * Track surface: the three public lookups Zopoxo's own Track Order page makes, in
 * order: number → shop code, shop code → shop number, number and shop → scans.
 * AuthMode: NONE
 * Website fallback: the Track Order page, where the number has to be typed in.
 *
 * AWB shape: the partner courier's, so a number alone never points to Zopoxo.
 */
class ZopoxoCourierProvider(
    private val httpClient: OkHttpClient = OkHttpClient(),
    private val mapper: ZopoxoResponseMapper = ZopoxoResponseMapper(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BaseCourierProvider() {

    override val id: CourierId = CourierId.Zopoxo
    override val displayName: String = "Zopoxo"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> = setOf(CourierCapability.TRACK)

    /** The number belongs to the courier carrying the parcel. Zopoxo comes from its links and messages. */
    override fun detect(trackingNumber: TrackingNumber): DetectionResult =
        DetectionResult(id, DetectionConfidence.NONE)

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        withContext(ioDispatcher) {
            val awb = normalizeTracking(trackingNumber).uppercase()
            if (!awb.matches(AWB_LOOSE)) {
                return@withContext Outcome.Failure(
                    DomainError.Validation("Doesn't look like a Zopoxo tracking number"),
                )
            }
            try {
                lookUp(awb)
            } catch (_: IOException) {
                Outcome.Failure(DomainError.Network("Couldn't reach Zopoxo"))
            } catch (
                @Suppress("TooGenericExceptionCaught") t: Throwable,
            ) {
                Outcome.Failure(DomainError.Unknown("Zopoxo track failed", t))
            }
        }

    private fun lookUp(awb: String): Outcome<TrackingSnapshot> =
        get(SHOP_CODE_URL.with("awbnumber" to awb)).then(mapper::shopCode)
            .then { code -> get(SHOP_URL.with("tenantid" to code)) }.then(mapper::shopNumber)
            .then { shop -> get(SCANS_URL.with("awbororderID" to awb, "tenantID" to shop)) }
            .then { body -> mapper.map(TrackingNumber(awb), body, System.currentTimeMillis()) }

    private fun get(url: HttpUrl): Outcome<String> {
        val request = Request.Builder().url(url).get().header("Accept", "application/json").build()
        return httpClient.newCall(request).execute().use { response ->
            when {
                response.code == 429 ->
                    Outcome.Failure(DomainError.Blocked("Zopoxo rate limited this device"))
                response.code == 403 ->
                    Outcome.Failure(DomainError.Blocked("Zopoxo blocked the request"))
                !response.isSuccessful ->
                    Outcome.Failure(DomainError.Network("Zopoxo HTTP ${response.code}"))
                else -> Outcome.Success(response.body.string())
            }
        }
    }

    private fun <A, B> Outcome<A>.then(next: (A) -> Outcome<B>): Outcome<B> = when (this) {
        is Outcome.Success -> next(value)
        is Outcome.Failure -> this
    }

    private fun String.with(vararg query: Pair<String, String>): HttpUrl =
        toHttpUrl().newBuilder().apply {
            query.forEach { (name, value) -> addQueryParameter(name, value) }
        }.build()

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String = WEBSITE_URL

    companion object {
        /** A link straight to a package needs the shop code too, so this is the page that takes a number. */
        const val WEBSITE_URL = "https://zopoxo.com/track-order/"

        private const val SERVICE = "api/services/app/OpenApis"
        const val SHOP_CODE_URL = "https://adminapi.zopoxo.com/$SERVICE/GetOrderDetails"
        const val SHOP_URL = "https://api.zopoxo.com/$SERVICE/GetBrandTrackingDetails"
        const val SCANS_URL = "https://api.zopoxo.com/$SERVICE/GetTrackingWithAwbOrOrderName"

        private val AWB_LOOSE = Regex("^[A-Z0-9]{8,24}$")
    }
}
