package com.pracely.courier.delhivery

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Delhivery scan/status strings into the locked canonical model.
 */
object DelhiveryStatusMapper {

    // Status mappers are keyword tables by design; cyclomatic complexity is nominal.
    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().lowercase()

        return when {
            s.contains("cancel") -> CanonicalStatus.CANCELLED
            s.contains("lost") -> CanonicalStatus.LOST
            s.contains("rto") || s.contains("return to origin") ||
                s.contains("returned to shipper") || s.contains("return delivered") ->
                if (s.contains("in transit") || s.contains("pending") || s.contains("initiated")) {
                    CanonicalStatus.RETURN_IN_PROGRESS
                } else {
                    CanonicalStatus.RETURNED
                }
            s.contains("return") && (s.contains("transit") || s.contains("process")) ->
                CanonicalStatus.RETURN_IN_PROGRESS
            // Reverse terminal: pill "Return", hq DTO, seller handoff DELIVERED_SELLER.
            s == "returned" || s == "return" || s == "dto" ||
                s.contains("returned") || s.contains("reverse delivered") ||
                s.contains("delivered_seller") || s.contains("return accepted") ->
                CanonicalStatus.RETURNED
            s.contains("delivered") && !s.contains("undeliver") -> CanonicalStatus.DELIVERED
            s.contains("out for delivery") || s.contains("ofd") ||
                s.contains("dispatched for delivery") || s.contains("with delivery associate") ->
                CanonicalStatus.OUT_FOR_DELIVERY
            s.contains("failed") || s.contains("undelivered") || s.contains("not delivered") ||
                s.contains("delivery attempt") || s.contains("consignee unavailable") ->
                CanonicalStatus.FAILED
            s.contains("delay") || s.contains("held") && s.contains("delay") ->
                CanonicalStatus.DELAYED
            s.contains("exception") || s.contains("on hold") || hasAddressIssue(s) ->
                CanonicalStatus.EXCEPTION
            s.contains("hub") || s.contains("facility") || s.contains("warehouse") ||
                s.contains("arrived at") && s.contains("center") ->
                CanonicalStatus.AT_HUB
            s.contains("picked") || s.contains("pickup") || s.contains("collected") ->
                CanonicalStatus.PICKED_UP
            s.contains("in transit") || s.contains("transit") || s.contains("dispatched") ||
                s.contains("departed") || s.contains("connected") ->
                CanonicalStatus.IN_TRANSIT
            s.contains("manifest") || s.contains("created") || s.contains("booked") ||
                s.contains("shipment information received") || s.contains("pending pickup") ||
                s.contains("soft data") || s.contains("uploaded") ->
                CanonicalStatus.CREATED
            else -> CanonicalStatus.UNKNOWN
        }
    }

    @Suppress("ReturnCount") // Scan-type shortcuts return early on purpose.
    fun mapScanType(scanType: String?, scanText: String?, instructions: String?): CanonicalStatus {
        val type = scanType?.trim()?.uppercase().orEmpty()
        val fromText = map(listOfNotNull(scanText, instructions).joinToString(" "))
        when (type) {
            "DL" -> {
                // Reverse deliveries reuse scanType DL with DTO / return copy.
                if (fromText == CanonicalStatus.RETURNED ||
                    fromText == CanonicalStatus.RETURN_IN_PROGRESS
                ) {
                    return fromText
                }
                if (scanText.equals("DTO", ignoreCase = true)) {
                    return CanonicalStatus.RETURNED
                }
                return CanonicalStatus.DELIVERED
            }
            "OF" -> return CanonicalStatus.OUT_FOR_DELIVERY
            "UD" -> {
                return if (fromText == CanonicalStatus.UNKNOWN) CanonicalStatus.IN_TRANSIT else fromText
            }
            "RT", "RTO" -> return CanonicalStatus.RETURN_IN_PROGRESS
            "DTO" -> return CanonicalStatus.RETURNED
            "CN" -> return CanonicalStatus.CANCELLED
            "PP", "PU" -> return CanonicalStatus.PICKED_UP
        }
        return map(listOfNotNull(scanText, instructions, scanType).joinToString(" "))
    }

    private fun hasAddressIssue(s: String): Boolean =
        s.contains("address") &&
            (s.contains("issue") || s.contains("incorrect") || s.contains("incomplete"))
}
