package com.pracely.domain.copy

import com.pracely.domain.journey.FacilityCatalog
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.repository.ShipmentCounts

/**
 * Home briefing — calm delivery context, not a badge count.
 *
 * 2 active
 * Next arrival · Today
 * 1 returning
 */
data class HomeWeatherBrief(
    val greeting: String,
    val summary: String,
    val nextStopLabel: String?,
    val nextStopPlace: String?,
    /** Linear-style pulse when exactly one package is in flight. */
    val travelFocus: HomeTravelFocus? = null,
)

data class HomeTravelFocus(
    val arrivalLine: String?,
    val progress: Float,
)

object HomeWeatherCopy {

    private const val TITLE = "Deliveries"

    fun brief(
        counts: ShipmentCounts,
        leadStatus: CanonicalStatus? = null,
        leadLocation: String? = null,
        leadEtaEpochMillis: Long? = null,
        @Suppress("UNUSED_PARAMETER") hour: Int = 12,
    ): HomeWeatherBrief {
        if (counts.active == 0 && counts.completed == 0) {
            return HomeWeatherBrief(
                greeting = TITLE,
                summary = "",
                nextStopLabel = null,
                nextStopPlace = null,
            )
        }
        if (counts.active == 0) {
            return HomeWeatherBrief(
                greeting = TITLE,
                summary = "All caught up",
                nextStopLabel = null,
                nextStopPlace = null,
            )
        }

        val summary = inboxSummary(counts)

        val place = leadLocation?.trim()?.takeIf { it.isNotEmpty() }?.let(FacilityCatalog::displayLabel)

        // Prefer a real place over ETA jargon ("should have arrived").
        val travelFocus = if (counts.active == 1 && place == null) {
            leadStatus?.takeUnless { it.isTerminal }?.let { status ->
                HomeTravelFocus(
                    arrivalLine = arrivalLine(status, leadEtaEpochMillis),
                    progress = JourneyProgress.fraction(status) ?: 0.35f,
                )
            }
        } else {
            null
        }

        return HomeWeatherBrief(
            greeting = TITLE,
            summary = summary,
            nextStopLabel = if (place != null) "📍 Next stop" else null,
            nextStopPlace = place,
            travelFocus = travelFocus,
        )
    }

    private fun inboxSummary(counts: ShipmentCounts): String {
        val parts = mutableListOf<String>()
        parts += if (counts.active == 1) {
            "📦 1 active"
        } else {
            "📦 ${counts.active} active"
        }
        if (counts.arrivingToday > 0) {
            parts += if (counts.arrivingToday == 1) {
                "1 arriving today"
            } else {
                "${counts.arrivingToday} arriving today"
            }
        }
        if (counts.returning > 0) {
            parts += if (counts.returning == 1) {
                "↩ 1 returning"
            } else {
                "↩ ${counts.returning} returning"
            }
        }
        return parts.joinToString(" • ")
    }

    /** "Arrives tomorrow" — warmer than "Expected tomorrow". */
    fun arrivalLine(status: CanonicalStatus, etaEpochMillis: Long?): String? {
        val confidence = ArrivalConfidenceCopy.forShipment(status, etaEpochMillis) ?: return null
        return when {
            confidence.headline.equals("Running late", ignoreCase = true) ->
                "Running late"
            confidence.headline.equals("Today", ignoreCase = true) -> "Arrives today"
            confidence.headline.equals("Tomorrow", ignoreCase = true) -> "Arrives tomorrow"
            confidence.headline.startsWith("Likely ") ->
                "Arrives ${confidence.headline.removePrefix("Likely ").lowercase()}"
            else -> "Arrives ${confidence.headline.lowercase()}"
        }
    }

}
