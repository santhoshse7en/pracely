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

/**
 * Trackon provider — detection + website deep link (for now).
 *
 * Public tracking is a CSRF-protected HTML form POST to
 * `https://www.trackon.in/courier-tracking-Multi` (same surface as the website
 * multi-AWB tool). There is no stable key-free JSON API. A DIRECT HTML mapper
 * is next once a live success response is captured as a fixture; until then
 * in-app refresh opens Trackon's tracking page.
 *
 * AWB shape (website validation): 7–12 characters, typically numeric.
 * AuthMode: NONE (website)
 */
class TrackonCourierProvider : BaseCourierProvider() {
    override val id: CourierId = CourierId.Trackon
    override val displayName: String = "Trackon"
    override val access: CourierAccess = CourierAccess.UNSUPPORTED
    override val capabilities: Set<CourierCapability> = setOf(CourierCapability.DETECT)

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
        Outcome.Failure(
            DomainError.Unsupported(
                "Trackon status opens on their website. Your shipment stays saved here.",
            ),
        )

    override fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String {
        val awb = normalizeTracking(trackingNumber)
        return "$TRACK_URL?awb=$awb"
    }

    companion object {
        const val TRACK_URL = "https://www.trackon.in/courier-tracking"

        /** Shorter numeric AWBs — Trackon's distinctive range vs Blue Dart / Delhivery. */
        private val AWB_SHORT = Regex("^\\d{7,9}$")

        /** Website accepts 7–12 chars (see GlobalValidation.js minlength / maxlength). */
        private val AWB_LOOSE = Regex("^[A-Z0-9]{7,12}$")
    }
}
