package com.pracely.domain.copy

import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Top-of-detail hero that answers "where is my parcel?" in one glance.
 */
data class PackageStatusHero(
    val eyebrow: String,
    val place: String,
    val expectation: String?,
)

object PackageStatusHeroCopy {

    fun forShipment(
        path: JourneyPath,
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): PackageStatusHero? {
        val current = path.stops.firstOrNull { it.isCurrent }
            ?: path.stops.lastOrNull { it.reached }
            ?: return null

        val (eyebrow, place) = when {
            status == CanonicalStatus.DELIVERED ->
                "Your package was delivered" to
                    if (current.kind == JourneyStopKind.HOME) "Home" else current.label

            status == CanonicalStatus.OUT_FOR_DELIVERY ||
                status == CanonicalStatus.ATTEMPT_MISSED ->
                "Your package is out for delivery" to current.label

            status == CanonicalStatus.RETURN_IN_PROGRESS ->
                "Your package is returning" to current.label

            status == CanonicalStatus.RETURNED ->
                "Back with sender" to current.label

            current.kind == JourneyStopKind.PICKED_UP ->
                "Your package was picked up" to current.label

            current.kind == JourneyStopKind.LOCAL_DELIVERY ->
                "Your package is near you" to current.label

            else -> "Your package is in" to current.label
        }

        return PackageStatusHero(
            eyebrow = eyebrow,
            place = place,
            expectation = expectationLine(status, etaEpochMillis, nowEpochMillis, zone),
        )
    }

    private fun expectationLine(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long,
        zone: ZoneId,
    ): String? {
        if (status.isTerminal) return null
        val confidence = ArrivalConfidenceCopy.forShipment(
            status = status,
            etaEpochMillis = etaEpochMillis,
            nowEpochMillis = nowEpochMillis,
            zone = zone,
        ) ?: return null

        if (confidence.headline.equals("Running late", ignoreCase = true)) {
            return confidence.detail ?: "Expected delivery delayed"
        }

        val day = confidence.headline.removePrefix("Likely ").trim()
        val before = beforeWindow(confidence.detail, etaEpochMillis, zone)
        return when {
            day.equals("Today", ignoreCase = true) && before != null ->
                "Expected today before $before"
            day.equals("Tomorrow", ignoreCase = true) && before != null ->
                "Expected tomorrow before $before"
            day.equals("Today", ignoreCase = true) -> "Expected today"
            day.equals("Tomorrow", ignoreCase = true) -> "Expected tomorrow"
            before != null -> "Expected $day before $before"
            else -> "Expected $day"
        }
    }

    @Suppress("ReturnCount") // Guard clauses return early by design.
    private fun beforeWindow(detail: String?, etaEpochMillis: Long?, zone: ZoneId): String? {
        if (detail != null) {
            when {
                detail.contains("Usually by ", ignoreCase = true) ->
                    return detail.substringAfter("Usually by ", "").trim().ifBlank { null }
                detail.contains("Usually delivered by ", ignoreCase = true) ->
                    return detail.substringAfter("Usually delivered by ", "").trim().ifBlank { null }
            }
        }
        if (etaEpochMillis == null) return null
        val time = Instant.ofEpochMilli(etaEpochMillis).atZone(zone).toLocalTime()
        if (time == LocalTime.MIDNIGHT) return null
        return time.format(DateTimeFormatter.ofPattern("h a"))
    }
}
