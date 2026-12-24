package com.pracely.courier.shreemaruti

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Shree Maruti / SMILe Delcaper status codes into the locked canonical model.
 */
object ShreeMarutiStatusMapper {

    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase().replace('-', '_').replace(' ', '_')

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST

            s.contains("rto") || s.contains("return_to_origin") ||
                (s.contains("return") && !s.contains("returned")) ->
                CanonicalStatus.RETURN_IN_PROGRESS
            s.contains("returned") -> CanonicalStatus.RETURNED

            s.contains("undeliver") || s.contains("delivery_failed") ||
                s.contains("failed") || s.contains("not_picked") ->
                CanonicalStatus.FAILED

            s == "delivered" || s.contains("delivered") -> CanonicalStatus.DELIVERED

            s.contains("out_for_delivery") || s == "ofd" ->
                CanonicalStatus.OUT_FOR_DELIVERY

            s.contains("pickup_completed") || s.contains("picked_up") ||
                s.contains("pickup_done") ->
                CanonicalStatus.PICKED_UP

            s.contains("inscan_at_hub") || s.contains("inscanned_at_cp") ||
                s.contains("reachedathub") || s.contains("reached_at_hub") ||
                s.contains("at_hub") || s.contains("at_cp") ->
                CanonicalStatus.AT_HUB

            s.contains("intransittohub") || s.contains("in_transit") ||
                s.contains("outscan_at_hub") || s.contains("added_to_bag") ||
                s.contains("connected") ->
                CanonicalStatus.IN_TRANSIT

            s.contains("pickup_awaited") || s.contains("pickup_scheduled") ||
                s.contains("pickup_pending") || s.contains("created") ||
                s.contains("booked") || s.contains("manifest") ->
                CanonicalStatus.CREATED

            s.contains("exception") || s.contains("hold") || s.contains("delay") ->
                CanonicalStatus.EXCEPTION

            else -> CanonicalStatus.UNKNOWN
        }
    }

    /** Human label for timeline copy: `out_for_delivery` → `Out for delivery`. */
    fun displayLabel(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.trim().replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    }
}
