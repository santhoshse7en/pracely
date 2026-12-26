package com.pracely.courier.ekart

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Ekart status strings (rollups like `OUT_FOR_DELIVERY` and scan texts like
 * "Received at MotherHub BLR") into the locked canonical model.
 */
object EkartStatusMapper {

    // Status mappers are keyword tables by design; cyclomatic complexity is nominal.
    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase().replace('_', ' ')

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST

            // Returns: "Marked RTO", "RTO_INITIATED", "Return accepted", "RTO Delivered".
            s.contains("rto") || s.contains("return") ->
                if (s.contains("delivered") || s.contains("completed") || s.contains("accepted")) {
                    CanonicalStatus.RETURNED
                } else {
                    CanonicalStatus.RETURN_IN_PROGRESS
                }

            s.contains("delivered") && !s.contains("undeliver") && !s.contains("not deliver") ->
                CanonicalStatus.DELIVERED

            s.contains("out for delivery") || s.contains("ofd") ->
                CanonicalStatus.OUT_FOR_DELIVERY

            // "Unsuccessful Delivery Attempt (No response from customer)".
            s.contains("unsuccessful") || s.contains("undelivered") || s.contains("not delivered") ||
                s.contains("delivery attempt") || s.contains("failed") ->
                CanonicalStatus.FAILED

            s.contains("delay") -> CanonicalStatus.DELAYED

            s.contains("exception") || s.contains("on hold") || s.contains("held up") ->
                CanonicalStatus.EXCEPTION

            // "Dispatched to MotherHub DEL" means moving toward a hub, so the
            // dispatch/transit check must run before the hub-arrival check.
            s.contains("dispatched") || s.contains("in transit") || s.contains("intransit") ||
                s.contains("departed") || s.contains("connected") || s.contains("moving") ->
                CanonicalStatus.IN_TRANSIT

            // "Received at MotherHub BLR", "Received at FC".
            s.contains("motherhub") || s.contains("received at") || s.contains("reached hub") ||
                s.contains("at hub") || s.contains("facility") ->
                CanonicalStatus.AT_HUB

            s.contains("picked") || s.contains("pick up from seller") ||
                s.contains("pickup from seller") || s.contains("pickup complete") ->
                CanonicalStatus.PICKED_UP

            // "Shipment Created", "Out For Pickup", "Pending".
            s.contains("shipment created") || s.contains("created") || s.contains("manifested") ||
                s.contains("out for pickup") || s.contains("pickup scheduled") || s.contains("expected") ->
                CanonicalStatus.CREATED

            else -> CanonicalStatus.UNKNOWN
        }
    }
}
