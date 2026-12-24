package com.pracely.courier.xpressbees

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Xpressbees milestone / scan labels into the locked canonical model.
 * Labels come from the public track SPA (e.g. PickDone, InTransit, OFD).
 */
object XpressbeesStatusMapper {

    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase()
            .replace('_', ' ')
            .replace('-', ' ')

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST

            s.contains("return") || s.contains("rto") ->
                if (s.contains("delivered") || s.contains("completed") ||
                    s.contains("returned back")
                ) {
                    CanonicalStatus.RETURNED
                } else {
                    CanonicalStatus.RETURN_IN_PROGRESS
                }

            s.contains("undeliver") || s.contains("not deliver") ||
                s.contains("delivery attempt") || s.contains("failed") ||
                s.contains("consignee unavailable") ->
                CanonicalStatus.FAILED

            s.contains("delivered") || s == "dlvd" -> CanonicalStatus.DELIVERED

            s.contains("out for delivery") || s.contains("ofd") ->
                CanonicalStatus.OUT_FOR_DELIVERY

            s.contains("reached at destination") || s.contains("at destination") ||
                s.contains("reached hub") || s.contains("at hub") ->
                CanonicalStatus.AT_HUB

            s.contains("intransit") || s.contains("in transit") ||
                s.contains("warehouse handover") || s.contains("connected") ->
                CanonicalStatus.IN_TRANSIT

            s.contains("pickdone") || s.contains("pick done") ||
                s.contains("picked") || s.contains("pickup done") ||
                s.contains("shipment picked") ->
                CanonicalStatus.PICKED_UP

            s.contains("data received") || s.contains("pending") ||
                s.contains("manifest") || s.contains("created") ||
                s.contains("out for pickup") || s.contains("outforpickup") ||
                s.contains("inscan pending") ->
                CanonicalStatus.CREATED

            s.contains("delay") -> CanonicalStatus.DELAYED
            s.contains("damage") || s.contains("exception") || s.contains("on hold") ->
                CanonicalStatus.EXCEPTION

            else -> CanonicalStatus.UNKNOWN
        }
    }
}
