package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class HomeCardCopyTest {

    @Test
    fun returningPackage_showsBadgeAndStatus() {
        val snapshot = HomeCardCopy.snapshot(
            status = CanonicalStatus.RETURN_IN_PROGRESS,
            rawLocation = "Thane",
        )
        assertTrue(snapshot.showReturningBadge)
        assertTrue(snapshot.statusLine.contains("Returning to sender"))
        assertEquals("Thane", snapshot.locationLine)
    }

    @Test
    fun atHub_isEventFirst() {
        val snapshot = HomeCardCopy.snapshot(
            status = CanonicalStatus.AT_HUB,
            rawLocation = "Bengaluru Hub",
        )
        assertTrue(snapshot.statusLine.startsWith("Reached "))
        assertTrue(snapshot.statusLine.contains("Bengaluru"))
        assertNull(snapshot.locationLine)
    }

    @Test
    fun outForDelivery_usesPartnerLanguage() {
        assertEquals(
            "Out with delivery partner",
            HomeCardCopy.statusLine(CanonicalStatus.OUT_FOR_DELIVERY),
        )
    }

    @Test
    fun overdueLine_namesTheCourierDate() {
        val now = 1_700_000_000_000L
        val fiveDaysAgo = now - 5 * 86_400_000L
        val line = HomeCardCopy.overdueLine(CanonicalStatus.IN_TRANSIT, fiveDaysAgo, now, ZoneOffset.UTC)
        assertEquals("Expected Thu, 9 Nov · now overdue", line)
    }

    @Test
    fun overdueLine_isHiddenWhenNotOverdue() {
        val now = 1_700_000_000_000L
        assertNull(HomeCardCopy.overdueLine(CanonicalStatus.IN_TRANSIT, now + 86_400_000L, now))
        assertNull(HomeCardCopy.overdueLine(CanonicalStatus.IN_TRANSIT, null, now))
        assertNull(HomeCardCopy.overdueLine(CanonicalStatus.RETURN_IN_PROGRESS, now - 86_400_000L, now))
    }
}
