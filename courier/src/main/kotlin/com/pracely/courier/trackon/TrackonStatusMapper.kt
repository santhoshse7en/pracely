package com.pracely.courier.trackon

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Trackon status and event text into the locked canonical model.
 *
 * Trackon doesn't publish its wording, so these are the usual Indian courier
 * terms. Anything unfamiliar stays UNKNOWN and is shown in Trackon's own words.
 */
object TrackonStatusMapper {

    // Status mappers are keyword tables by design; cyclomatic complexity is nominal.
    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase()

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST

            RTO.containsMatchIn(s) || s.contains("return") ->
                if (s.contains("delivered") || s.contains("completed")) {
                    CanonicalStatus.RETURNED
                } else {
                    CanonicalStatus.RETURN_IN_PROGRESS
                }

            s.contains("undeliver") || s.contains("not deliver") || s.contains("non deliver") ||
                s.contains("attempt") || s.contains("refused") || s.contains("not available") ->
                CanonicalStatus.FAILED

            s.contains("out for delivery") -> CanonicalStatus.OUT_FOR_DELIVERY
            s.contains("delivered") -> CanonicalStatus.DELIVERED
            s.contains("delay") -> CanonicalStatus.DELAYED
            s.contains("on hold") || s.contains("misroute") -> CanonicalStatus.EXCEPTION

            s.contains("in transit") || s.contains("in-transit") || s.contains("dispatched") ||
                s.contains("departed") || s.contains("forwarded") ->
                CanonicalStatus.IN_TRANSIT

            s.contains("arrived") || s.contains("received at") || s.contains("at hub") ->
                CanonicalStatus.AT_HUB

            s.contains("picked") || s.contains("pickup") -> CanonicalStatus.PICKED_UP
            s.contains("booked") || s.contains("manifest") -> CanonicalStatus.CREATED
            else -> CanonicalStatus.UNKNOWN
        }
    }

    private val RTO = Regex("\\brto\\b")
}
