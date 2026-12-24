package com.pracely.domain.intelligence

import com.pracely.domain.model.CanonicalStatus

/**
 * Return-specific reading — reason, headline, and ETA framing for reverse journeys.
 */
data class ReturnInsight(
    val headline: String,
    val detail: String,
    val reason: String?,
    val reasonProvided: Boolean,
    val estimatedReturn: String?,
)

object ReturnInsightBuilder {

    fun build(
        status: CanonicalStatus,
        events: List<EventSignal>,
        etaEpochMillis: Long?,
    ): ReturnInsight? {
        if (status != CanonicalStatus.RETURN_IN_PROGRESS && status != CanonicalStatus.RETURNED) {
            return null
        }
        val reason = detectReason(events)
        val reasonProvided = reason != null
        return when (status) {
            CanonicalStatus.RETURNED -> ReturnInsight(
                headline = "Returned to sender",
                detail = "Delivered back to the sender",
                reason = reason,
                reasonProvided = reasonProvided,
                estimatedReturn = null,
            )
            CanonicalStatus.RETURN_IN_PROGRESS -> ReturnInsight(
                headline = "Returning to sender",
                detail = "Delivery couldn't be completed.",
                reason = reason,
                reasonProvided = reasonProvided,
                estimatedReturn = formatEstimatedReturn(etaEpochMillis),
            )
            else -> null
        }
    }

    @Suppress("CyclomaticComplexMethod") // Ordered keyword table — first match wins.
    fun detectReason(events: List<EventSignal>): String? {
        val texts = events.map { it.description.lowercase() }
        return when {
            texts.any {
                it.contains("consignee not available") ||
                    it.contains("customer not available") ||
                    it.contains("customer unavailable") ||
                    it.contains("not available at") ||
                    it.contains("premises closed")
            } -> "Customer unavailable"
            texts.any {
                it.contains("wrong pincode") ||
                    it.contains("incorrect address") ||
                    it.contains("address incomplete") ||
                    it.contains("invalid address")
            } -> "Address incomplete"
            texts.any {
                it.contains("cancelled by") ||
                    it.contains("cancelled by customer") ||
                    it.contains("order cancel") ||
                    it.contains("refused")
            } -> "Cancelled by customer"
            texts.any { it.contains("rto") || it.contains("return to origin") } ->
                "Return initiated by courier"
            else -> null
        }
    }

    fun reasonLabel(reason: String?): String =
        reason ?: "Reason unavailable"

    private fun formatEstimatedReturn(etaEpochMillis: Long?): String? {
        if (etaEpochMillis == null) return "2–4 days"
        val days = ((etaEpochMillis - System.currentTimeMillis()) / 86_400_000.0).coerceAtLeast(0.0)
        return when {
            days < 1.0 -> "Today"
            days < 2.0 -> "1–2 days"
            days < 4.0 -> "2–4 days"
            else -> "${days.toInt()} days"
        }
    }
}
