package com.pracely.core.repository

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class CurrentDayTest {

    private val india = ZoneId.of("Asia/Kolkata")

    @Test
    fun movesToTheNextDayAtMidnight() = runTest {
        val opened = ZonedDateTime.of(2026, 7, 21, 23, 58, 30, 0, india)

        currentDayMillis { opened.plusNanos(currentTime * 1_000_000) }.test {
            assertEquals(day(LocalDate.of(2026, 7, 21), india), awaitItem())
            advanceTimeBy(89_000)
            expectNoEvents()
            advanceTimeBy(1_001)
            assertEquals(day(LocalDate.of(2026, 7, 22), india), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun followsAChangedTimeZone() = runTest {
        var time = ZonedDateTime.of(2026, 7, 21, 12, 0, 0, 0, india)

        currentDayMillis { time }.test {
            awaitItem()
            val london = ZoneId.of("Europe/London")
            time = time.withZoneSameInstant(london)
            advanceTimeBy(60_001)
            assertEquals(day(LocalDate.of(2026, 7, 21), london), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun aDayWithAClockChangeEndsAtItsRealMidnight() = runTest {
        val london = ZoneId.of("Europe/London")
        val shortDay = ZonedDateTime.of(2026, 3, 29, 12, 0, 0, 0, london)

        currentDayMillis { shortDay }.test {
            val range = awaitItem()
            assertEquals(23L * 3_600_000, range.last - range.first + 1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun day(date: LocalDate, zone: ZoneId): LongRange =
        date.atStartOfDay(zone).toInstant().toEpochMilli() until
            date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
}
