@file:Suppress("MatchingDeclarationName")

package com.pracely.android.feature.shipmentdetail

import com.pracely.android.ui.format.formatClockTime
import com.pracely.domain.copy.ScanStoryTranslator
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.displayLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** One courier scan in plain words. [index] counts from the newest. */
internal data class ScanLine(
    val index: Int,
    val status: CanonicalStatus,
    val title: String,
    val subtitle: String?,
    val original: String?,
    val day: String,
    val startsDay: Boolean,
    val time: String?,
) {
    val isSetback: Boolean get() = status in setbacks
}

private val setbacks = setOf(
    CanonicalStatus.ATTEMPT_MISSED,
    CanonicalStatus.FAILED,
    CanonicalStatus.EXCEPTION,
    CanonicalStatus.DELAYED,
    CanonicalStatus.RESCHEDULED,
    CanonicalStatus.LOST,
)

private val dayFormat = DateTimeFormatter.ofPattern("d MMM")

internal fun scanLines(
    newestFirst: List<TrackingEvent>,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): List<ScanLine> {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    fun dayOf(event: TrackingEvent): LocalDate? =
        event.eventTimeEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    return newestFirst.mapIndexed { index, event ->
        val story = ScanStoryTranslator.translate(
            status = event.status,
            description = event.description.ifBlank { event.status.displayLabel() },
            location = event.location,
            nextLocation = newestFirst.getOrNull(index - 1)?.location,
        )
        val day = dayOf(event)
        ScanLine(
            index = index,
            status = event.status,
            title = story.title,
            subtitle = story.subtitle,
            original = story.originalMessage?.takeIf { !it.equals(story.title, ignoreCase = true) },
            day = when (day) {
                null -> ""
                today -> "Today"
                today.minusDays(1) -> "Yesterday"
                else -> day.format(dayFormat)
            },
            startsDay = day != null && (index == 0 || dayOf(newestFirst[index - 1]) != day),
            time = formatClockTime(event.eventTimeEpochMillis),
        )
    }
}

/** The next stop in the user's words; null when the journey is over or has stalled. */
internal fun nextStop(facts: PackageFacts): String? {
    val shipment = facts.shipment
    val isOver = shipment.status.isTerminal || shipment.manualDelivered || shipment.status in setbacks
    return when {
        isOver -> null
        facts.path.isReturnJourney -> "back to the sender"
        facts.path.stops.none { !it.reached && !it.isCurrent } -> null
        else -> when (facts.path.stops.first { !it.reached && !it.isCurrent }.kind) {
            JourneyStopKind.LOCAL_DELIVERY -> "the delivery center near you"
            JourneyStopKind.HOME -> "your door"
            else -> facts.path.stops.first { !it.reached && !it.isCurrent }.label
        }
    }
}
