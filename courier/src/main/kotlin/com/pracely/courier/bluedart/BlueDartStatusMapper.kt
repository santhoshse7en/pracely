package com.pracely.courier.bluedart

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Blue Dart status strings (rollups like "Shipment Delivered" and scan
 * texts like "Shipment Further Connected") into the locked canonical model.
 * Vocabulary pinned by fixtures in src/test/resources/bluedart.
 */
object BlueDartStatusMapper {

    // Status mappers are keyword tables by design; cyclomatic complexity is nominal.
    @Suppress("CyclomaticComplexMethod", "ReturnCount")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase()

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST

            // "Returned To Origin", "RTO", "Returned to Shipper".
            s.contains("rto") || s.contains("returned to") || s.contains("return to") ->
                if (s.contains("delivered") || s.contains("completed")) {
                    CanonicalStatus.RETURNED
                } else {
                    CanonicalStatus.RETURN_IN_PROGRESS
                }

            s.contains("delivered") && !s.contains("undeliver") && !s.contains("not deliver") ->
                CanonicalStatus.DELIVERED

            s.contains("out for delivery") -> CanonicalStatus.OUT_FOR_DELIVERY

            // "Consignee Not Available", "Premises Closed", "Delivery Attempted",
            // "Prohibited Area-Entry Restricted For Delivery".
            s.contains("consignee not available") || s.contains("premises closed") ||
                s.contains("office closed") || s.contains("refused") ||
                s.contains("undelivered") || s.contains("not delivered") ||
                s.contains("attempt") || s.contains("prohibited area") ||
                s.contains("entry restricted") ->
                CanonicalStatus.FAILED

            // "Network Delay, Will Impact Timely Delivery".
            s.contains("delay") -> CanonicalStatus.DELAYED

            // "Wrong Pincode, Will Impact Delivery", "Shipment On Hold".
            s.contains("wrong pincode") || s.contains("on hold") || s.contains("held") ||
                s.contains("impact delivery") || s.contains("incorrect address") ->
                CanonicalStatus.EXCEPTION

            // "Shipment Redirected On New Airway Bill" — courier rebooked the
            // consignment. Surface as REROUTED so the UI can explain destination change.
            s.contains("redirected on new") || s.contains("new airway") ->
                CanonicalStatus.REROUTED

            // "Shipment Further Connected", "In Transit Await Delivery Information",
            // "Shipment Redirected On Same Awb", "Shipment Forwarded".
            s.contains("further connected") || s.contains("in transit") ||
                s.contains("redirected") || s.contains("forwarded") || s.contains("departed") ->
                CanonicalStatus.IN_TRANSIT

            // "Shipment Arrived At Hub", "Shipment Arrived".
            s.contains("arrived") || s.contains("at hub") || s.contains("received at") ->
                CanonicalStatus.AT_HUB

            s.contains("picked") || s.contains("pickup") -> CanonicalStatus.PICKED_UP

            // "Online Shipment Booked", "Shipment Booked", "AWB Registered".
            s.contains("booked") || s.contains("registered") || s.contains("soft data") ||
                s.contains("awaited") ->
                CanonicalStatus.CREATED

            else -> CanonicalStatus.UNKNOWN
        }
    }
}
