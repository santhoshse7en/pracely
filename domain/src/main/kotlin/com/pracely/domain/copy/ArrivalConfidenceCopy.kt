package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Certainty over countdown — people care more about confidence than "ETA".
 *
 * Tomorrow
 * 97% confidence
 *
 * Likely Tomorrow
 * Usually delivered by 4 PM
 */
data class ArrivalConfidence(
    val headline: String,
    val detail: String?,
)

object ArrivalConfidenceCopy {

    fun forShipment(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): ArrivalConfidence? {
        if (status.isTerminal) return null
        val day = dayLabel(etaEpochMillis, nowEpochMillis, zone)
        val score = confidencePercent(status, day != null)

        return when {
            day == "Yesterday" -> ArrivalConfidence(
                headline = "Running late",
                detail = "Expected delivery delayed",
            )
            day != null && score >= 90 -> ArrivalConfidence(
                headline = day,
                detail = "$score% confidence",
            )
            day != null && score >= 75 -> ArrivalConfidence(
                headline = "Likely $day",
                detail = usualWindow(day, etaEpochMillis, zone),
            )
            day != null -> ArrivalConfidence(
                headline = "Likely $day",
                detail = "Timing still settling",
            )
            status == CanonicalStatus.OUT_FOR_DELIVERY -> ArrivalConfidence(
                headline = "Today",
                detail = "97% confidence",
            )
            status == CanonicalStatus.ATTEMPT_MISSED || status == CanonicalStatus.RESCHEDULED ->
                ArrivalConfidence(
                    headline = "Likely Tomorrow",
                    detail = "Usually delivered by 4 PM",
                )
            else -> null
        }
    }

    @Suppress("CyclomaticComplexMethod") // Exhaustive enum → value table; complexity is nominal.
    private fun confidencePercent(status: CanonicalStatus, hasEta: Boolean): Int = when (status) {
        CanonicalStatus.OUT_FOR_DELIVERY -> if (hasEta) 97 else 94
        CanonicalStatus.AT_HUB -> if (hasEta) 88 else 78
        CanonicalStatus.IN_TRANSIT, CanonicalStatus.PICKED_UP -> if (hasEta) 82 else 70
        CanonicalStatus.REROUTED, CanonicalStatus.RESCHEDULED -> if (hasEta) 68 else 55
        CanonicalStatus.DELAYED, CanonicalStatus.ATTEMPT_MISSED -> if (hasEta) 60 else 48
        CanonicalStatus.CREATED -> if (hasEta) 65 else 40
        else -> if (hasEta) 72 else 50
    }

    private fun dayLabel(etaEpochMillis: Long?, now: Long, zone: ZoneId): String? {
        if (etaEpochMillis == null) return null
        val date = Instant.ofEpochMilli(etaEpochMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return when (date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM"))
        }
    }

    private fun usualWindow(day: String, etaEpochMillis: Long?, zone: ZoneId): String {
        if (etaEpochMillis != null) {
            val time = Instant.ofEpochMilli(etaEpochMillis).atZone(zone).toLocalTime()
            if (time != LocalTime.MIDNIGHT) {
                val fmt = java.time.format.DateTimeFormatter.ofPattern("h a")
                return "Usually by ${time.format(fmt)}"
            }
        }
        return when (day) {
            "Today" -> "Usually delivered by 8 PM"
            "Tomorrow" -> "Usually delivered by 4 PM"
            else -> "Usually delivered by evening"
        }
    }
}
