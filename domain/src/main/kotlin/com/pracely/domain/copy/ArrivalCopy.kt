package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The courier's own arrival date in words. It never adds a day, a time or a
 * likelihood the courier didn't give.
 *
 * Expected tomorrow
 * Before 4 PM
 */
data class Arrival(
    val headline: String,
    val detail: String?,
    val isOverdue: Boolean,
) {
    /** One line: "Expected tomorrow before 4 PM", "Expected Thu, 9 Nov · now overdue". */
    val sentence: String
        get() = when {
            detail == null -> headline
            isOverdue -> "$headline · ${detail.replaceFirstChar(Char::lowercase)}"
            else -> "$headline ${detail.replaceFirstChar(Char::lowercase)}"
        }
}

object ArrivalCopy {

    const val NO_DATE = "No date from courier"

    // Couriers that only know the day send 23:59 as often as midnight.
    private val dayEnd = LocalTime.of(23, 59)

    /** Null when there is nothing to wait for, or the courier gave no date. */
    fun forShipment(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Arrival? {
        if (etaEpochMillis == null || !isAwaitingArrival(status)) return null
        val eta = Instant.ofEpochMilli(etaEpochMillis).atZone(zone)
        val today = Instant.ofEpochMilli(nowEpochMillis).atZone(zone).toLocalDate()
        val time = eta.toLocalTime().takeIf { it != LocalTime.MIDNIGHT && it < dayEnd }
        val isOverdue = eta.toLocalDate() < today || (time != null && etaEpochMillis < nowEpochMillis)
        val day = dayLabel(etaEpochMillis, nowEpochMillis, zone)
        return Arrival(
            headline = "Expected ${if (day in relativeDays) day.lowercase() else day}",
            detail = when {
                isOverdue -> "Now overdue"
                time != null -> "Before ${time.format(timeFormatter(time))}"
                else -> null
            },
            isOverdue = isOverdue,
        )
    }

    /**
     * True when the courier has answered but gave no date. Before its first answer
     * we simply don't know yet, so that isn't blamed on the courier.
     */
    fun isDateMissing(status: CanonicalStatus, etaEpochMillis: Long?, hasCourierUpdate: Boolean): Boolean =
        etaEpochMillis == null && hasCourierUpdate && isAwaitingArrival(status)

    /** "Today", "Tomorrow", "Yesterday" or "Thu, 9 Nov". */
    internal fun dayLabel(epochMillis: Long, nowEpochMillis: Long, zone: ZoneId): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowEpochMillis).atZone(zone).toLocalDate()
        return when (date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
        }
    }

    private val relativeDays = setOf("Today", "Tomorrow", "Yesterday")

    private fun isAwaitingArrival(status: CanonicalStatus): Boolean =
        !status.isTerminal && status != CanonicalStatus.RETURN_IN_PROGRESS

    private fun timeFormatter(time: LocalTime): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (time.minute == 0) "h a" else "h:mm a")
}
