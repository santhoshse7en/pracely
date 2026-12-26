package com.pracely.courier.zopoxo

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps scan text from Zopoxo's partner couriers into the locked canonical model.
 *
 * The scans seen so far use Blue Dart's wording. The rest are the usual Indian
 * courier terms, and anything unfamiliar stays UNKNOWN in the courier's own words.
 */
object ZopoxoStatusMapper {

    // Status mappers are keyword tables by design; cyclomatic complexity is nominal.
    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase()

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            LOST.containsMatchIn(s) -> CanonicalStatus.LOST

            RTO.containsMatchIn(s) || s.contains("return") ->
                if (s.contains("delivered") || s.contains("completed")) {
                    CanonicalStatus.RETURNED
                } else {
                    CanonicalStatus.RETURN_IN_PROGRESS
                }

            s.contains("undeliver") || s.contains("not deliver") || s.contains("attempt") ||
                s.contains("refused") || s.contains("not available") || s.contains("closed") ||
                s.contains("prohibited area") || s.contains("entry restricted") ->
                CanonicalStatus.FAILED

            s.contains("out for delivery") -> CanonicalStatus.OUT_FOR_DELIVERY
            DELIVERED.containsMatchIn(s) -> CanonicalStatus.DELIVERED
            s.contains("delay") -> CanonicalStatus.DELAYED

            s.contains("on hold") || s.contains("wrong pincode") || s.contains("misroute") ||
                s.contains("incorrect address") ->
                CanonicalStatus.EXCEPTION

            s.contains("further connected") || s.contains("in transit") || s.contains("in-transit") ||
                s.contains("departed") || s.contains("dispatched") || s.contains("forwarded") ->
                CanonicalStatus.IN_TRANSIT

            s.contains("arrived") || s.contains("received at") || s.contains("at hub") ->
                CanonicalStatus.AT_HUB

            s.contains("picked up") || s.contains("pickup done") || s.contains("pickup completed") ->
                CanonicalStatus.PICKED_UP
            s.contains("booked") || s.contains("manifest") || s.contains("pickup") -> CanonicalStatus.CREATED
            else -> CanonicalStatus.UNKNOWN
        }
    }

    private val RTO = Regex("\\brto\\b")
    private val LOST = Regex("\\blost\\b")

    /** Not "to be delivered" or "will be delivered". */
    private val DELIVERED = Regex("(?<!\\bbe )\\bdelivered\\b")
}
