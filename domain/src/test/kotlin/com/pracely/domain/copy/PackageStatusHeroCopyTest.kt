package com.pracely.domain.copy

import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStop
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class PackageStatusHeroCopyTest {

    private val now = 1_700_000_000_000L
    private val dayMillis = 86_400_000L

    @Test
    fun missedAttempt_isNotCalledOutForDelivery() {
        val hero = hero(CanonicalStatus.ATTEMPT_MISSED, eta = null)
        assertEquals("Delivery was attempted", hero.eyebrow)
        assertNull("no invented next day", hero.expectation)
    }

    @Test
    fun outForDelivery_withoutACourierDate_predictsNothing() {
        assertNull(hero(CanonicalStatus.OUT_FOR_DELIVERY, eta = null).expectation)
    }

    @Test
    fun overdue_saysSo() {
        assertEquals(
            "Expected Thu, 9 Nov · now overdue",
            hero(CanonicalStatus.IN_TRANSIT, eta = now - 5 * dayMillis).expectation,
        )
    }

    private fun hero(status: CanonicalStatus, eta: Long?) = PackageStatusHeroCopy.forShipment(
        path = JourneyPath(
            listOf(JourneyStop("Thane", JourneyStopKind.HUB, "Thane", null, true, true)),
        ),
        status = status,
        etaEpochMillis = eta,
        nowEpochMillis = now,
        zone = ZoneOffset.UTC,
    )!!
}
