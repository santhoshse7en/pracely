package com.pracely.courier.stcourier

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
 * ST Courier (ST Courier Pvt Ltd) — detection + website deep link.
 *
 * Public tracking is a session/cookie HTML form POST to
 * `https://stcourier.com/track/doCheck` (no stable key-free JSON API).
 * Until a DIRECT HTML/JSON mapper ships with fixtures, in-app refresh opens
 * their tracking page.
 *
 * AWB shape: typically 10–12 digit numeric (often 11). Overlaps Blue Dart —
 * ST stays MEDIUM so Blue Dart keeps auto-detect for bare 11-digit AWBs;
 * SMS that names “ST Courier” still routes via [ShipmentExtractor] aliases.
 *
 * AuthMode: NONE (website)
 * Website: https://www.stcourier.com/track/shipment
 */
class StCourierCourierProvider : BaseCourierProvider() {
    override val id: CourierId = CourierId.StCourier
    override val displayName: String = "ST Courier"
    override val access: CourierAccess = CourierAccess.UNSUPPORTED
    override val capabilities: Set<CourierCapability> = setOf(CourierCapability.DETECT)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            // Brand-prefixed dockets if present in the wild.
            n.matches(AWB_ST_PREFIX) -> DetectionConfidence.HIGH
            // Typical numeric AWBs — MEDIUM so Blue Dart (11-digit HIGH) wins bare paste.
            n.matches(AWB_NUMERIC) -> DetectionConfidence.MEDIUM
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        Outcome.Failure(
            DomainError.Unsupported(
                "ST Courier status opens on their website. Your shipment stays saved here.",
            ),
        )

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String {
        val awb = normalizeTracking(trackingNumber)
        return "$TRACK_URL?awb_no=$awb"
    }

    companion object {
        const val TRACK_URL = "https://www.stcourier.com/track/shipment"

        private val AWB_ST_PREFIX = Regex("^ST[A-Z0-9]{6,14}$")
        private val AWB_NUMERIC = Regex("^\\d{10,12}$")
    }
}
