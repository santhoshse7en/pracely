package com.pracely.courier.dtdc

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps DTDC / proxy status strings into the locked canonical model.
 * Keep keyword tables aligned with proxy/src/status.ts.
 */
object DtdcStatusMapper {

    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN

        // Proxy returns CanonicalStatus.name — accept those first.
        runCatching { CanonicalStatus.valueOf(raw.trim().uppercase()) }
            .getOrNull()
            ?.let { return it }

        val s = raw.trim().lowercase()
        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST
            s.contains("rto") || s.contains("return to origin") ||
                (
                    s.contains("return") && (
                        s.contains("transit") || s.contains("process") || s.contains("initiated")
                        )
                    ) ->
                CanonicalStatus.RETURN_IN_PROGRESS
            s.contains("returned") || s.contains("return delivered") ||
                s.contains("reverse delivered") ->
                CanonicalStatus.RETURNED
            s.contains("delivered") && !s.contains("undeliver") -> CanonicalStatus.DELIVERED
            s.contains("out for delivery") || s.contains("ofd") ||
                s.contains("dispatched for delivery") ||
                s.contains("with delivery associate") ->
                CanonicalStatus.OUT_FOR_DELIVERY
            s.contains("attempt missed") ||
                (s.contains("attempt") && s.contains("miss")) ->
                CanonicalStatus.ATTEMPT_MISSED
            s.contains("failed") || s.contains("undeliver") || s.contains("not delivered") ||
                s.contains("delivery attempt") || s.contains("consignee unavailable") ->
                CanonicalStatus.FAILED
            s.contains("reschedul") -> CanonicalStatus.RESCHEDULED
            s.contains("reroute") || s.contains("rebook") -> CanonicalStatus.REROUTED
            s.contains("delay") -> CanonicalStatus.DELAYED
            s.contains("exception") || s.contains("on hold") ||
                (s.contains("address") && s.contains("issue")) ->
                CanonicalStatus.EXCEPTION
            s.contains("hub") || s.contains("facility") || s.contains("warehouse") ||
                s.contains("arrived at") ->
                CanonicalStatus.AT_HUB
            s.contains("picked") || s.contains("pickup") || s.contains("collected") ->
                CanonicalStatus.PICKED_UP
            s.contains("in transit") || s.contains("transit") || s.contains("dispatched") ||
                s.contains("departed") || s.contains("connected") ->
                CanonicalStatus.IN_TRANSIT
            s.contains("manifest") || s.contains("created") || s.contains("booked") ||
                s.contains("shipment information") || s.contains("pending pickup") ||
                s.contains("soft data") || s.contains("uploaded") ->
                CanonicalStatus.CREATED
            else -> CanonicalStatus.UNKNOWN
        }
    }
}
