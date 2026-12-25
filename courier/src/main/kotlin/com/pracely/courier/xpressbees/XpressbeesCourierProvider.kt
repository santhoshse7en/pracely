package com.pracely.courier.xpressbees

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
 * Xpressbees: detection and a website link.
 *
 * Their website asks for a solved puzzle before every lookup, to keep automated
 * lookups out. Pracely respects that, so it never looks a package up in the app.
 *
 * AuthMode: NONE (website)
 * Website: https://www.xpressbees.com/shipment/tracking
 */
class XpressbeesCourierProvider : BaseCourierProvider() {
    override val id: CourierId = CourierId.Xpressbees
    override val displayName: String = "Xpressbees"
    override val access: CourierAccess = CourierAccess.UNSUPPORTED
    override val capabilities: Set<CourierCapability> = setOf(CourierCapability.DETECT)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult {
        val n = normalizeTracking(trackingNumber).uppercase()
        val confidence = when {
            n.matches(AWB_XB_PREFIX) -> DetectionConfidence.HIGH
            // Meesho / XB numeric AWBs are commonly 14–15 digits starting 133/134/143.
            n.matches(AWB_SERIES) -> DetectionConfidence.HIGH
            else -> DetectionConfidence.NONE
        }
        return DetectionResult(id, confidence)
    }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
        Outcome.Failure(
            DomainError.Unsupported(
                "Xpressbees status opens on their website. Your shipment stays saved here.",
            ),
        )

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String =
        "$TRACK_URL?awbNo=${normalizeTracking(trackingNumber).uppercase()}"

    companion object {
        const val TRACK_URL = "https://www.xpressbees.com/shipment/tracking"

        private val AWB_XB_PREFIX = Regex("^XB\\d{9,13}$")

        /** e.g. 14300000000001 (14) · 134000000000001 (15, Meesho SMS). */
        private val AWB_SERIES = Regex("^(133|134|143)\\d{11,12}$")
    }
}
