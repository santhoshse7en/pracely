package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale

class ArrivalCopyTest {

    private val zone = ZoneOffset.UTC

    // Tuesday 14 November 2023, 12:00 UTC.
    private val now = at(14, 12)

    private val systemLocale = Locale.getDefault()

    // Some locales write "pm".
    @Before
    fun fixLocale() = Locale.setDefault(Locale.US)

    @After
    fun restoreLocale() = Locale.setDefault(systemLocale)

    @Test
    fun courierDateAndTime_areRepeatedAsGiven() {
        val arrival = arrival(at(15, 16))!!
        assertEquals("Expected tomorrow", arrival.headline)
        assertEquals("Before 4 PM", arrival.detail)
        assertEquals("Expected tomorrow before 4 PM", arrival.sentence)
    }

    @Test
    fun minutesInTheCourierTime_areKept() {
        assertEquals("Before 4:30 PM", arrival(at(15, 16, 30))!!.detail)
    }

    @Test
    fun dateWithoutATime_addsNoTime() {
        for (midnightOrDayEnd in listOf(at(15, 0), at(15, 23, 59))) {
            val arrival = arrival(midnightOrDayEnd)!!
            assertEquals("Expected tomorrow", arrival.sentence)
            assertNull(arrival.detail)
        }
    }

    @Test
    fun everyPastDate_isOverdue() {
        val expected = mapOf(
            at(13, 0) to "Expected yesterday",
            at(9, 0) to "Expected Thu, 9 Nov",
        )
        expected.forEach { (eta, headline) ->
            val arrival = arrival(eta)!!
            assertTrue(arrival.isOverdue)
            assertEquals(headline, arrival.headline)
            assertEquals("Now overdue", arrival.detail)
            assertEquals("$headline · now overdue", arrival.sentence)
        }
    }

    @Test
    fun todayWithoutATime_isNotOverdue() {
        assertFalse(arrival(at(14, 0))!!.isOverdue)
    }

    @Test
    fun todayAfterTheCourierTime_isOverdue() {
        assertTrue(arrival(at(14, 10))!!.isOverdue)
        assertFalse(arrival(at(14, 18))!!.isOverdue)
    }

    @Test
    fun withoutACourierDate_nothingIsPredicted() {
        CanonicalStatus.entries.forEach { status -> assertNull(arrival(null, status)) }
    }

    @Test
    fun finishedAndReturningPackages_haveNoArrival() {
        val done = CanonicalStatus.entries.filter { it.isTerminal } + CanonicalStatus.RETURN_IN_PROGRESS
        done.forEach { status -> assertNull(arrival(at(15, 16), status)) }
    }

    @Test
    fun missingDate_isSaidOnlyOnceTheCourierHasAnswered() {
        val status = CanonicalStatus.OUT_FOR_DELIVERY
        assertTrue(ArrivalCopy.isDateMissing(status, etaEpochMillis = null, hasCourierUpdate = true))
        assertFalse(ArrivalCopy.isDateMissing(status, etaEpochMillis = null, hasCourierUpdate = false))
        assertFalse(ArrivalCopy.isDateMissing(status, etaEpochMillis = now, hasCourierUpdate = true))
        assertFalse(ArrivalCopy.isDateMissing(CanonicalStatus.DELIVERED, null, hasCourierUpdate = true))
        assertFalse(ArrivalCopy.isDateMissing(CanonicalStatus.RETURN_IN_PROGRESS, null, hasCourierUpdate = true))
    }

    private fun arrival(eta: Long?, status: CanonicalStatus = CanonicalStatus.IN_TRANSIT) =
        ArrivalCopy.forShipment(status, eta, now, zone)

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2023, 11, day, hour, minute).toInstant(ZoneOffset.UTC).toEpochMilli()
}
