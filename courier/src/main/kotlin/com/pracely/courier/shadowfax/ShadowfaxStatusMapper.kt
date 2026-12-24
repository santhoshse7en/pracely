package com.pracely.courier.shadowfax

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Shadowfax `status_id` / `final_status` / `main_status` strings into the
 * locked canonical model.
 */
object ShadowfaxStatusMapper {

    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase().replace('_', ' ').replace('-', ' ')

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST

            // In-progress returns before completed "Returned…".
            s.contains("getting returned") || s.contains("returning") ||
                s.contains("rto") || s.contains("return to origin") ||
                (s.contains("return") && !s.contains("returned")) ->
                CanonicalStatus.RETURN_IN_PROGRESS

            s.contains("returned") ||
                (s.contains("return") && (s.contains("delivered") || s.contains("completed"))) ->
                CanonicalStatus.RETURNED

            s.contains("undeliver") || s.contains("delivery failed") ||
                s.contains("not deliver") || s.contains("ndr") ||
                s.contains("failed") || s.contains("attempt") ->
                CanonicalStatus.FAILED

            s.contains("delivered") || s == "dlvd" -> CanonicalStatus.DELIVERED

            s.contains("out for delivery") || s.contains("ofd") ->
                CanonicalStatus.OUT_FOR_DELIVERY

            s.contains("in transit") || s.contains("intransit") ||
                s.contains("dispatched") || s.contains("connected") ->
                CanonicalStatus.IN_TRANSIT

            s.contains("at hub") || s.contains("reached hub") ||
                s.contains("warehouse") || s.contains("facility") ->
                CanonicalStatus.AT_HUB

            s.contains("picked") || s.contains("pickup done") ||
                s.contains("pick done") ->
                CanonicalStatus.PICKED_UP

            s.contains("manifest") || s.contains("created") ||
                s.contains("order placed") || s.contains("assigned") ||
                s.contains("pending pickup") || s.contains("out for pickup") ->
                CanonicalStatus.CREATED

            s.contains("delay") -> CanonicalStatus.DELAYED
            s.contains("damage") || s.contains("exception") || s.contains("on hold") ->
                CanonicalStatus.EXCEPTION

            else -> CanonicalStatus.UNKNOWN
        }
    }
}
