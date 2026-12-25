package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.repository.ShipmentCounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class HomeWeatherCopyTest {

    @Test
    fun singleTravellingPackage_readsLikeWeather() {
        val brief = HomeWeatherCopy.brief(
            counts = ShipmentCounts(active = 1),
            leadStatus = CanonicalStatus.IN_TRANSIT,
            leadLocation = "Chennai Airport",
            leadEtaEpochMillis = tomorrowNoonMillis(),
            hour = 9,
        )
        assertEquals("Deliveries", brief.greeting)
        assertEquals("1 active", brief.summary)
        assertEquals("Last seen", brief.lastSeenLabel)
        assertEquals("Chennai Airport", brief.lastSeenPlace)
        assertNull(brief.travelFocus)
    }

    @Test
    fun emptyHome_isQuiet() {
        val brief = HomeWeatherCopy.brief(ShipmentCounts(), hour = 9)
        assertEquals("Deliveries", brief.greeting)
        assertTrue(brief.summary.isEmpty())
        assertNull(brief.lastSeenLabel)
    }

    @Test
    fun arrivingToday_combinesIntoSummary() {
        val brief = HomeWeatherCopy.brief(
            counts = ShipmentCounts(active = 3, arrivingToday = 2),
            hour = 14,
        )
        assertEquals("3 active • 2 arriving today", brief.summary)
        assertEquals("Deliveries", brief.greeting)
    }

    @Test
    fun multiPackage_showsWhereTheLeadPackageWasLastSeen() {
        val brief = HomeWeatherCopy.brief(
            counts = ShipmentCounts(active = 2, returning = 1),
            leadLocation = "Thane",
            hour = 14,
        )
        assertEquals("2 active • 1 returning", brief.summary)
        assertEquals("Last seen", brief.lastSeenLabel)
        assertEquals("Thane", brief.lastSeenPlace)
    }

    @Test
    fun loneOutForDeliveryPackage_withoutACourierDate_predictsNothing() {
        val brief = HomeWeatherCopy.brief(
            counts = ShipmentCounts(active = 1),
            leadStatus = CanonicalStatus.OUT_FOR_DELIVERY,
        )
        assertNull(brief.travelFocus!!.arrivalLine)
    }

    private fun tomorrowNoonMillis(): Long {
        val zone = ZoneId.systemDefault()
        return LocalDate.now(zone).plusDays(1)
            .atTime(LocalTime.NOON)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }
}
