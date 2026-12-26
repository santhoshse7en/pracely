package com.pracely.domain.extraction

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.merchant.Merchant
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber

/**
 * Everything the extraction engine could learn from one piece of user input
 * (pasted text, shared SMS, courier URL, bare tracking number).
 */
data class ShipmentCandidate(
    val trackingNumber: TrackingNumber?,
    val courierId: CourierId?,
    val courierConfidence: DetectionConfidence,
    val merchant: Merchant?,
    val orderId: String?,
    /** Human title suggestion, e.g. the merchant order ("Nykaa order"). */
    val suggestedTitle: String?,
    /** Status the source text claims ("out for delivery today"); informational only. */
    val statusHint: CanonicalStatus?,
    /** The arrival the message itself promises ("by 11pm today"); never worked out from anything else. */
    val promisedArrivalEpochMillis: Long? = null,
) {
    val isTrackable: Boolean get() = trackingNumber != null && courierId != null

    val isEmpty: Boolean
        get() = trackingNumber == null && merchant == null && orderId == null

    companion object {
        val EMPTY = ShipmentCandidate(
            trackingNumber = null,
            courierId = null,
            courierConfidence = DetectionConfidence.NONE,
            merchant = null,
            orderId = null,
            suggestedTitle = null,
            statusHint = null,
        )
    }
}
