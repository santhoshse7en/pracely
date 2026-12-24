package com.pracely.domain.copy

import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingEvent

enum class JourneySummaryKind {
    PICKED_UP,
    AIR,
    FACILITIES,
    ATTEMPTS,
    NUMBER_CHANGED,
    RETURNING,
    DELIVERED,
}

data class JourneySummaryLine(
    val kind: JourneySummaryKind,
    val text: String,
)

/**
 * Five-second shipment readout — hubs, air, attempts — without reading every scan.
 */
object JourneySummaryCopy {

    fun lines(
        path: JourneyPath,
        events: List<TrackingEvent>,
        trackingNumberChanged: Boolean,
    ): List<JourneySummaryLine> {
        if (path.stops.isEmpty() && events.isEmpty() && !trackingNumberChanged) {
            return emptyList()
        }

        val lines = mutableListOf<JourneySummaryLine>()

        if (wasPickedUp(path, events)) {
            lines += JourneySummaryLine(JourneySummaryKind.PICKED_UP, "Picked up")
        }
        if (path.hasReached(JourneyStopKind.AIRPORT)) {
            lines += JourneySummaryLine(JourneySummaryKind.AIR, "Air transport")
        }

        facilitiesLine(path)?.let { lines += it }

        val attempts = events.count(::isDeliveryAttempt)
        if (attempts > 0) {
            lines += JourneySummaryLine(
                JourneySummaryKind.ATTEMPTS,
                if (attempts == 1) "1 delivery attempt" else "$attempts delivery attempts",
            )
        }

        if (trackingNumberChanged || events.any { it.status == CanonicalStatus.REROUTED }) {
            lines += JourneySummaryLine(JourneySummaryKind.NUMBER_CHANGED, "Tracking number changed")
        }
        outcomeLine(path, events)?.let { lines += it }

        return lines
    }

    private fun wasPickedUp(path: JourneyPath, events: List<TrackingEvent>): Boolean =
        path.hasReached(JourneyStopKind.PICKED_UP) ||
            events.any {
                it.status == CanonicalStatus.PICKED_UP || "picked" in it.description.lowercase()
            }

    private fun facilitiesLine(path: JourneyPath): JourneySummaryLine? {
        val facilities = path.stops.count {
            (it.kind == JourneyStopKind.HUB || it.kind == JourneyStopKind.AIRPORT) && it.reached
        }
        return when (facilities) {
            0 -> null
            1 -> JourneySummaryLine(JourneySummaryKind.FACILITIES, "1 facility")
            else -> JourneySummaryLine(JourneySummaryKind.FACILITIES, "$facilities facilities")
        }
    }

    private fun isDeliveryAttempt(event: TrackingEvent): Boolean {
        val lower = event.description.lowercase()
        return event.status == CanonicalStatus.ATTEMPT_MISSED ||
            event.status == CanonicalStatus.RESCHEDULED ||
            ("attempt" in lower && "delivery" in lower) ||
            "consignee not available" in lower
    }

    /** A return always wins over "Delivered" — delivery back to the sender isn't a delivery. */
    private fun outcomeLine(path: JourneyPath, events: List<TrackingEvent>): JourneySummaryLine? {
        val returning = path.isReturnJourney ||
            events.any {
                it.status == CanonicalStatus.RETURN_IN_PROGRESS || it.status == CanonicalStatus.RETURNED
            }
        val delivered = path.hasReached(JourneyStopKind.HOME) ||
            events.any { it.status == CanonicalStatus.DELIVERED }
        return when {
            returning -> JourneySummaryLine(JourneySummaryKind.RETURNING, "Returning to sender")
            delivered -> JourneySummaryLine(JourneySummaryKind.DELIVERED, "Delivered")
            else -> null
        }
    }

    private fun JourneyPath.hasReached(kind: JourneyStopKind): Boolean =
        stops.any { it.kind == kind && it.reached }
}
