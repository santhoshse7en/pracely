package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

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
    fun etaLine_formatsBeforeTime() {
        val tomorrow = LocalDate.now(ZoneId.systemDefault()).plusDays(1)
            .atTime(LocalTime.of(16, 0))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val eta = HomeCardCopy.etaLine(CanonicalStatus.IN_TRANSIT, tomorrow)
        assertEquals("Arrives tomorrow", eta?.primary)
        assertTrue(eta?.secondary?.startsWith("Before 4") == true)
    }

    @Test
    fun returnEta_isHidden() {
        assertNull(HomeCardCopy.etaLine(CanonicalStatus.RETURN_IN_PROGRESS, null))
    }
}
