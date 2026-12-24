package com.pracely.domain.intelligence

import com.pracely.domain.model.CanonicalStatus

/**
 * A user-facing reading of the journey — plain language over courier jargon.
 * Computed from the event sequence; never invents facts the scans don't support.
 */
data class ShipmentInsight(
    val headline: String,
    val detail: String?,
    /**
     * When non-null, refresh should persist this status so Home (which doesn't
     * load the full timeline) shows the same friendly reading.
     */
    val canonicalOverride: CanonicalStatus? = null,
)

/** Minimal event signal the intelligence layer needs — status + free text. */
data class EventSignal(
    val status: CanonicalStatus,
    val description: String,
)

/**
 * Pattern detector that turns raw scan sequences into meanings people understand.
 *
 * Examples:
 * - Wrong pincode → Redirected → New AWB → "Shipment redirected"
 * - OFD → Unavailable → OFD → "Delivery attempt missed"
 * - OFD → Hub → "Delivery rescheduled"
 * - Return scans → "Returning to sender"
 */
object ShipmentIntelligence {

    fun detect(
        status: CanonicalStatus,
        eventsChronological: List<EventSignal>,
        hasSuccessorAwb: Boolean = false,
    ): ShipmentInsight? {
        val fromPatterns = detectReturning(status, eventsChronological)
            ?: detectRerouted(status, eventsChronological, hasSuccessorAwb)
            ?: detectAttemptMissed(eventsChronological)
            ?: detectRescheduled(eventsChronological)
        if (fromPatterns != null) return fromPatterns

        // Soften terminal-ish statuses that already map cleanly.
        return when (status) {
            CanonicalStatus.REROUTED -> ShipmentInsight(
                headline = "Shipment redirected",
                detail = "Courier created a new tracking number. We'll continue following it automatically.",
            )
            CanonicalStatus.RETURN_IN_PROGRESS -> ShipmentInsight(
                headline = "Returning to sender",
                detail = "The courier couldn't complete delivery. " +
                    "This package is now travelling back to the sender.",
            )
            CanonicalStatus.ATTEMPT_MISSED -> ShipmentInsight(
                headline = "Delivery attempt missed",
                detail = "The courier couldn't complete delivery — they'll try again",
            )
            CanonicalStatus.RESCHEDULED -> ShipmentInsight(
                headline = "Delivery rescheduled",
                detail = "Out for delivery was pulled back to a hub",
            )
            else -> null
        }
    }

    /** Preferred label for UI: insight headline, else canonical display label. */
    fun headline(
        status: CanonicalStatus,
        eventsChronological: List<EventSignal> = emptyList(),
        hasSuccessorAwb: Boolean = false,
        fallback: (CanonicalStatus) -> String,
    ): String =
        detect(status, eventsChronological, hasSuccessorAwb)?.headline ?: fallback(status)

    private fun detectReturning(
        status: CanonicalStatus,
        events: List<EventSignal>,
    ): ShipmentInsight? {
        if (status == CanonicalStatus.RETURNED) {
            return ShipmentInsight(
                headline = "Returned to sender",
                detail = "Delivered back to the sender",
                canonicalOverride = CanonicalStatus.RETURNED,
            )
        }
        val returnish = status == CanonicalStatus.RETURN_IN_PROGRESS ||
            events.takeLast(6).any { signal ->
                val t = signal.description.lowercase()
                signal.status == CanonicalStatus.RETURN_IN_PROGRESS ||
                    signal.status == CanonicalStatus.RETURNED ||
                    t.contains("rto") ||
                    t.contains("return to") ||
                    t.contains("returned to") ||
                    t.contains("returning to") ||
                    (t.contains("return") && !t.contains("out for"))
            }
        if (!returnish) return null
        return ShipmentInsight(
            headline = "Returning to sender",
            detail = "The courier couldn't complete delivery. " +
                "This package is now travelling back to the sender.",
            canonicalOverride = CanonicalStatus.RETURN_IN_PROGRESS,
        )
    }

    @Suppress("ReturnCount") // Evidence checks return on first match.
    private fun detectRerouted(
        status: CanonicalStatus,
        events: List<EventSignal>,
        hasSuccessorAwb: Boolean,
    ): ShipmentInsight? {
        if (status == CanonicalStatus.REROUTED || hasSuccessorAwb) {
            return ShipmentInsight(
                headline = "Shipment redirected",
                detail = "Courier created a new tracking number. We'll continue following it automatically.",
                canonicalOverride = CanonicalStatus.REROUTED,
            )
        }
        val texts = events.map { it.description.lowercase() }
        val addressIssue = texts.any {
            it.contains("wrong pincode") ||
                it.contains("incorrect address") ||
                it.contains("address incomplete") ||
                (it.contains("address") && it.contains("impact"))
        }
        val redirected = texts.any {
            it.contains("redirected") ||
                it.contains("new airway") ||
                it.contains("new awb")
        }
        if (addressIssue && redirected) {
            return ShipmentInsight(
                headline = "Shipment redirected",
                detail = "Address issue detected. Courier created a new tracking number — " +
                    "we'll continue following it automatically.",
                canonicalOverride = CanonicalStatus.REROUTED,
            )
        }
        if (addressIssue) {
            return ShipmentInsight(
                headline = "Address issue detected",
                detail = "Delivery may be delayed.",
            )
        }
        if (redirected) {
            return ShipmentInsight(
                headline = "Shipment redirected",
                detail = "Courier created a new tracking number. We'll continue following it automatically.",
                canonicalOverride = CanonicalStatus.REROUTED,
            )
        }
        return null
    }

    /**
     * Out for delivery → failed/unavailable → (optionally OFD again).
     * Two missed attempts around OFD also count.
     */
    private fun detectAttemptMissed(events: List<EventSignal>): ShipmentInsight? {
        if (events.size < 2) return null
        val recent = events.takeLast(8)
        val ofdIndices = recent.mapIndexedNotNull { i, s ->
            i.takeIf { s.status == CanonicalStatus.OUT_FOR_DELIVERY || ofdText(s.description) }
        }
        if (ofdIndices.isEmpty()) return null

        val unavailableAfterOfd = ofdIndices.any { ofdIndex ->
            recent.drop(ofdIndex + 1).any { unavailable(it) }
        }
        val ofdAfterUnavailable = recent.mapIndexedNotNull { i, s ->
            i.takeIf { unavailable(s) }
        }.any { missIndex ->
            recent.drop(missIndex + 1).any {
                it.status == CanonicalStatus.OUT_FOR_DELIVERY || ofdText(it.description)
            }
        }

        if (!unavailableAfterOfd && !ofdAfterUnavailable) return null
        // Prefer this over a bare FAILED / OFD reading.
        return ShipmentInsight(
            headline = "Delivery attempt missed",
            detail = "The courier couldn't complete delivery — they'll try again",
            canonicalOverride = CanonicalStatus.ATTEMPT_MISSED,
        )
    }

    /**
     * Out for delivery, then back at a hub / in transit without delivery —
     * the attempt was pulled and will be re-attempted later.
     */
    private fun detectRescheduled(events: List<EventSignal>): ShipmentInsight? {
        if (events.size < 2) return null
        val recent = events.takeLast(6)
        val lastOfd = recent.indexOfLast {
            it.status == CanonicalStatus.OUT_FOR_DELIVERY || ofdText(it.description)
        }
        val after = if (lastOfd < 0 || lastOfd == recent.lastIndex) {
            emptyList()
        } else {
            recent.drop(lastOfd + 1)
        }
        val pulledBack = after.isNotEmpty() &&
            after.none { it.status == CanonicalStatus.DELIVERED } &&
            after.none { unavailable(it) } &&
            after.any {
                it.status == CanonicalStatus.AT_HUB ||
                    it.status == CanonicalStatus.IN_TRANSIT ||
                    it.status == CanonicalStatus.DELAYED ||
                    hubText(it.description)
            }
        if (!pulledBack) return null
        return ShipmentInsight(
            headline = "Delivery rescheduled",
            detail = "Out for delivery was pulled back to a hub",
            canonicalOverride = CanonicalStatus.RESCHEDULED,
        )
    }

    private fun unavailable(signal: EventSignal): Boolean {
        if (signal.status == CanonicalStatus.FAILED) return true
        val t = signal.description.lowercase()
        return t.contains("consignee not available") ||
            t.contains("customer not available") ||
            t.contains("not available") ||
            t.contains("premises closed") ||
            t.contains("office closed") ||
            t.contains("refused") ||
            t.contains("no response") ||
            t.contains("undelivered") ||
            t.contains("delivery attempted") ||
            t.contains("delivery attempt") ||
            t.contains("attempted delivery")
    }

    private fun ofdText(description: String): Boolean {
        val t = description.lowercase()
        return t.contains("out for delivery") || t.contains("ofd")
    }

    private fun hubText(description: String): Boolean {
        val t = description.lowercase()
        return t.contains("arrived") ||
            t.contains("at hub") ||
            t.contains("received at") ||
            t.contains("reached hub")
    }
}
