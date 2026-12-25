package com.pracely.core.repository

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.ZonedDateTime

/**
 * First and last millisecond of today on this phone, again whenever the day or time zone changes.
 * Looks at the clock every minute instead of sleeping until midnight, because a long delay
 * stands still while the phone is asleep.
 */
internal fun currentDayMillis(now: () -> ZonedDateTime = ZonedDateTime::now): Flow<LongRange> = flow {
    while (true) {
        val time = now()
        val start = time.toLocalDate().atStartOfDay(time.zone)
        val end = time.toLocalDate().plusDays(1).atStartOfDay(time.zone)
        emit(start.toInstant().toEpochMilli() until end.toInstant().toEpochMilli())
        val untilMidnight = Duration.between(time, end).toMillis()
        delay(untilMidnight.coerceIn(1L, CLOCK_CHECK_MS))
    }
}.distinctUntilChanged()

private const val CLOCK_CHECK_MS = 60_000L
