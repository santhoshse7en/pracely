package com.pracely.domain.copy

import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingEvent

data class JourneySummaryLine(
    val emoji: String,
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

        val pickedUp = path.stops.any {
            it.kind == JourneyStopKind.PICKED_UP && it.reached
        } || events.any {
            it.status == CanonicalStatus.PICKED_UP ||
                "picked" in it.description.lowercase()
        }
        if (pickedUp) {
            lines += JourneySummaryLine("📦", "Picked up")
        }

        val flew = path.stops.any {
            it.kind == JourneyStopKind.AIRPORT && it.reached
        }
        if (flew) {
            lines += JourneySummaryLine("✈", "Air transport")
        }

        val facilities = path.stops.count {
            (it.kind == JourneyStopKind.HUB || it.kind == JourneyStopKind.AIRPORT) && it.reached
        }
        if (facilities > 0) {
            lines += JourneySummaryLine(
                "🏢",
                if (facilities == 1) "1 facility" else "$facilities facilities",
            )
        }

        val attempts = events.count { event ->
            val lower = event.description.lowercase()
            event.status == CanonicalStatus.ATTEMPT_MISSED ||
                event.status == CanonicalStatus.RESCHEDULED ||
                ("attempt" in lower && "delivery" in lower) ||
                "consignee not available" in lower
        }
        if (attempts > 0) {
            lines += JourneySummaryLine(
                "🚚",
                if (attempts == 1) "1 delivery attempt" else "$attempts delivery attempts",
            )
        }

        if (trackingNumberChanged ||
            events.any { it.status == CanonicalStatus.REROUTED }
        ) {
            lines += JourneySummaryLine("🔄", "Tracking number changed")
        }

        if (path.isReturnJourney ||
            events.any {
                it.status == CanonicalStatus.RETURN_IN_PROGRESS ||
                    it.status == CanonicalStatus.RETURNED
            }
        ) {
            lines += JourneySummaryLine("↩", "Returning to sender")
        } else if (path.stops.any { it.kind == JourneyStopKind.HOME && it.reached } ||
            events.any { it.status == CanonicalStatus.DELIVERED }
        ) {
            lines += JourneySummaryLine("🏠", "Delivered")
        }

        return lines
    }
}
