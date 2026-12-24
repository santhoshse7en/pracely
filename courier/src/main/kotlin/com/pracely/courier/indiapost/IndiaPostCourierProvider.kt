package com.pracely.courier.indiapost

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

/**
 * India Post provider — detection + website deep link only.
 *
 * Official Track & Trace is CAPTCHA-gated on the public portal, and CEPT REST
 * APIs are for contractual customers (credentials + IP allowlists). There is no
 * stable key-free JSON surface safe to call from the APK (`PRIVACY.md`). Until
 * a thin Pracely proxy (or official public track API) exists, in-app refresh is
 * unsupported and the app opens India Post's article result page.
 *
 * AuthMode: CONTRACT (CEPT) — proxy-side, future
 */
class IndiaPostCourierProvider : BaseCourierProvider() {
    override val id: CourierId = CourierId.IndiaPost
    override val displayName: String = "India Post"
    override val access: CourierAccess = CourierAccess.PROXY_REQUIRED
    override val capabilities: Set<CourierCapability> = setOf(CourierCapability.DETECT)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            // UPU S10: 2 letters + 9 digits + 2 letters (e.g. EE123456789IN, RX…).
            n.matches(ARTICLE_STRICT) -> DetectionConfidence.HIGH
            // Same shape with a hyphen or space often typed from receipts.
            n.replace(Regex("[\\s-]"), "").matches(ARTICLE_STRICT) -> DetectionConfidence.MEDIUM
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        Outcome.Failure(
            DomainError.Unsupported(
                "India Post status opens on their website. Your shipment stays saved here.",
            ),
        )

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String {
        val article = normalizeTracking(trackingNumber).uppercase().replace(Regex("[\\s-]"), "")
        return "https://www.indiapost.gov.in/track-result/article-number/$article"
    }

    companion object {
        /** e.g. EE123456789IN, EM403807171IN, RA123456789IN, CP123456789IN */
        private val ARTICLE_STRICT = Regex("^[A-Z]{2}\\d{9}[A-Z]{2}$")
    }
}
