package com.pracely.domain.extraction

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * The arrival a delivery message states itself: "will be delivered by 11pm today",
 * "arriving tomorrow", "delivery by Mon, 28 Dec".
 *
 * Only a day the message names counts. Messages that name two, talk about a return or a failed
 * delivery, or whose moment has already passed give nothing, because a wrong date is worse than none.
 */
internal object PromisedArrival {

    /** "Today" is read against [nowEpochMillis]. A day without a time is stored as 23:59, as couriers do. */
    fun find(text: String, nowEpochMillis: Long, zone: ZoneId): Long? {
        val now = Instant.ofEpochMilli(nowEpochMillis).atZone(zone)
        return SENTENCE_END.split(text)
            .filterNot { NOT_A_PROMISE.containsMatchIn(it) }
            .flatMap { sentence -> PROMISE.findAll(sentence) }
            .mapNotNull { match -> arrival(match, now.toLocalDate(), zone) }
            .distinct()
            .singleOrNull()
            ?.takeIf { it > nowEpochMillis }
    }

    private fun arrival(match: MatchResult, today: LocalDate, zone: ZoneId): Long? {
        val groups = match.groupValues.drop(1)
        val timeFirst = groups.take(TIME_GROUPS)
        val day = groups.drop(TIME_GROUPS).take(DAY_GROUPS)
        val timeLast = groups.drop(TIME_GROUPS + DAY_GROUPS)
        val stated = listOf(timeFirst, timeLast).firstOrNull { it.first().isNotEmpty() }
        val date = day(day, today) ?: return null
        val time = if (stated == null) DAY_ONLY else time(stated) ?: return null
        return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
    }

    private fun time(groups: List<String>): LocalTime? {
        val (hourText, minuteText, half) = groups
        val hour = hourText.toInt().takeIf { it in 1..NOON } ?: return null
        val minute = minuteText.ifEmpty { "0" }.toInt().takeIf { it < MINUTES_IN_HOUR } ?: return null
        val isMorning = half.startsWith("a", ignoreCase = true)
        // "12 am today" can mean either end of the day.
        if (hour == NOON && isMorning) return null
        return LocalTime.of(hour % NOON + if (isMorning) 0 else NOON, minute)
    }

    private fun day(groups: List<String>, today: LocalDate): LocalDate? {
        val (dayFirst, monthLast) = groups.drop(1)
        val (monthFirst, dayLast, year) = groups.drop(DAY_FIRST_GROUPS)
        return when (groups.first().lowercase()) {
            "today" -> today
            "tomorrow" -> today.plusDays(1)
            else -> dated(
                day = dayFirst.ifEmpty { dayLast }.toInt(),
                month = monthLast.ifEmpty { monthFirst },
                year = year.toIntOrNull(),
                today = today,
            )
        }
    }

    /** Without a year, the one that puts the date nearest to today: "2 Jan" in December is next week. */
    private fun dated(day: Int, month: String, year: Int?, today: LocalDate): LocalDate? {
        val number = Month.entries.first { it.name.startsWith(month.take(MONTH_LETTERS), ignoreCase = true) }
        val years = year?.let(::listOf) ?: listOf(today.year - 1, today.year, today.year + 1)
        return years
            .mapNotNull {
                try {
                    LocalDate.of(it, number, day)
                } catch (_: DateTimeException) {
                    null
                }
            }
            .minByOrNull { abs(ChronoUnit.DAYS.between(today, it)) }
            ?.takeIf { it <= today.plusDays(MAX_DAYS_AHEAD) }
    }

    private const val TIME_GROUPS = 3
    private const val DAY_GROUPS = 6
    private const val DAY_FIRST_GROUPS = 3
    private const val NOON = 12
    private const val MINUTES_IN_HOUR = 60
    private const val MONTH_LETTERS = 3
    private const val MAX_DAYS_AHEAD = 90L
    private val DAY_ONLY = LocalTime.of(23, 59)

    private val SENTENCE_END = Regex("""(?<![ap]\.m)[.!?]\s+|\n\s*\n""", RegexOption.IGNORE_CASE)

    private val NOT_A_PROMISE = Regex(
        """\b(?:not|unable|cannot|\w+n['’]t|failed|unsuccessful|attempted|""" +
            """missed|cancelled|canceled|return\w*|refund\w*)\b""",
        RegexOption.IGNORE_CASE,
    )

    /** Only these words may stand between "delivered" and the day, so "delivery on orders placed today" is out. */
    private const val FILLER =
        """(?:[\s:,\-]+(?:is|are|on|by|before|latest|expected|estimated|scheduled|date|""" +
            """for|to|you|at|your|address))*[\s:,\-]+"""
    private const val TIME = """(\d{1,2})(?:[:.](\d{2}))?\s*([ap])\.?m\b\.?"""
    private const val MONTH =
        """(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sept?(?:ember)?|""" +
            """oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)"""
    private const val DAY =
        """(?:(?:mon|tue|wed|thu|fri|sat|sun)[a-z]*[\s,]+)?""" +
            """(?:\b(today|tomorrow)\b|(?:(\d{1,2})(?:st|nd|rd|th)?[\s\-]+$MONTH\b|""" +
            """$MONTH\s+(\d{1,2})(?:st|nd|rd|th)?\b)""" +
            """(?:[\s,\-]+(20\d{2})\b)?)"""

    private val PROMISE = Regex(
        """\b(?:be\s+delivered|deliver|delivery|arriving|arrives?)$FILLER""" +
            """(?:$TIME[\s,]+(?:on\s+)?)?$DAY(?:[\s,]+(?:by|before)\s+$TIME)?""",
        RegexOption.IGNORE_CASE,
    )
}
