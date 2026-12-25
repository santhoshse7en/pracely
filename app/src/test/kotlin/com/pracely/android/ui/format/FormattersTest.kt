package com.pracely.android.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    private val now = System.currentTimeMillis()
    private val threeDaysAgo = now - 3 * 24 * 3_600_000L

    @Test
    fun overADayAgo_namesTheDay_soItCannotReadAsToday() {
        val dated = formatLastUpdated(threeDaysAgo)
        assertEquals(dated, formatShortRelativeAgo(threeDaysAgo, now))
        assertEquals(dated, formatRelativeAgo(threeDaysAgo, now))
    }

    @Test
    fun withinADay_staysRelative() {
        assertEquals("5 min ago", formatShortRelativeAgo(now - 5 * 60_000L, now))
    }
}
