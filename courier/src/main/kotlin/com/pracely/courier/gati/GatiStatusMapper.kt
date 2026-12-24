package com.pracely.courier.gati

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Gati `docketStatus` / `intransitStatus` / milestone codes into the
 * locked canonical model.
 */
object GatiStatusMapper {

    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val code = raw.trim().uppercase()
        exactMatch(code)?.let { return it }

        val s = raw.trim().lowercase().replace('_', ' ').replace('-', ' ')
        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST

            s.contains("rto") || s.contains("return to origin") ||
                (s.contains("return") && !s.contains("returned")) ->
                CanonicalStatus.RETURN_IN_PROGRESS
            s.contains("returned") -> CanonicalStatus.RETURNED

            s.contains("undeliver") || s.contains("delivery failed") ||
                s.contains("attempt") || s.contains("failed") ->
                CanonicalStatus.FAILED

            s.contains("delivered") -> CanonicalStatus.DELIVERED
            s.contains("out for delivery") || s.contains("ofd") ->
                CanonicalStatus.OUT_FOR_DELIVERY

            s.contains("arrived at destination") || s.contains("received at") ||
                s.contains("at hub") || s.contains("destination") ->
                CanonicalStatus.AT_HUB

            s.contains("departed") || s.contains("out for next") ||
                s.contains("in transit") || s.contains("connected") ->
                CanonicalStatus.IN_TRANSIT

            s.contains("picked") || s.contains("pickup") ->
                CanonicalStatus.PICKED_UP

            s.contains("booked") || s.contains("created") || s.contains("manifest") ->
                CanonicalStatus.CREATED

            s.contains("misrout") || s.contains("exception") || s.contains("hold") ->
                CanonicalStatus.EXCEPTION

            else -> CanonicalStatus.UNKNOWN
        }
    }

    private fun exactMatch(code: String): CanonicalStatus? =
        when (code) {
            "DDLVD" -> CanonicalStatus.DELIVERED
            "DPDCC" -> CanonicalStatus.OUT_FOR_DELIVERY
            "DKTAD" -> CanonicalStatus.AT_HUB
            "DCRE" -> CanonicalStatus.CREATED
            "TCSOU", "TCSEO", "TCAER" -> CanonicalStatus.IN_TRANSIT
            else -> null
        }
}
