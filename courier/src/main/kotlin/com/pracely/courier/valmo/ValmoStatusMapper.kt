package com.pracely.courier.valmo

import com.pracely.domain.model.CanonicalStatus

/**
 * Maps Valmo `ORDER_*` status codes (and free-text display names) into the
 * locked canonical model.
 */
object ValmoStatusMapper {

    @Suppress("CyclomaticComplexMethod")
    fun map(raw: String?): CanonicalStatus {
        if (raw.isNullOrBlank()) return CanonicalStatus.UNKNOWN
        val s = raw.trim().uppercase().replace('-', '_')

        // Prefer exact API enums from the public track SPA.
        exactMatch(s)?.let { return it }

        val lower = raw.trim().lowercase().replace('_', ' ').replace('-', ' ')
        return when {
            lower.contains("cancel") -> CanonicalStatus.CANCELLED
            lower.contains("lost") -> CanonicalStatus.LOST

            lower.contains("return") && !lower.contains("returned") ->
                CanonicalStatus.RETURN_IN_PROGRESS
            lower.contains("returned") -> CanonicalStatus.RETURNED

            lower.contains("attempt") || lower.contains("undeliver") ||
                lower.contains("delivery failed") || lower.contains("failed") ->
                CanonicalStatus.FAILED

            lower.contains("delivered") -> CanonicalStatus.DELIVERED
            lower.contains("out for delivery") || lower.contains("ofd") ->
                CanonicalStatus.OUT_FOR_DELIVERY

            lower.contains("shipped") || lower.contains("in transit") ||
                lower.contains("dispatched") ->
                CanonicalStatus.IN_TRANSIT

            lower.contains("hub") || lower.contains("warehouse") ||
                lower.contains("facility") ->
                CanonicalStatus.AT_HUB

            lower.contains("picked") || lower.contains("pickup") ->
                CanonicalStatus.PICKED_UP

            lower.contains("confirm") || lower.contains("placed") ||
                lower.contains("created") || lower.contains("manifest") ->
                CanonicalStatus.CREATED

            else -> CanonicalStatus.UNKNOWN
        }
    }

    private fun exactMatch(code: String): CanonicalStatus? =
        when (code) {
            "ORDER_DELIVERED" -> CanonicalStatus.DELIVERED
            "ORDER_OUT_FOR_DELIVERY" -> CanonicalStatus.OUT_FOR_DELIVERY
            "ORDER_SHIPPED" -> CanonicalStatus.IN_TRANSIT
            "ORDER_CONFIRMED" -> CanonicalStatus.CREATED
            "ORDER_CANCELLED" -> CanonicalStatus.CANCELLED
            "ORDER_LOST" -> CanonicalStatus.LOST
            "ORDER_DELIVERY_FAILED" -> CanonicalStatus.FAILED
            "ORDER_DELIVERY_ATTEMPT_FAILED" -> CanonicalStatus.FAILED
            else -> null
        }
}
