package com.pracely.domain.journey

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyPathBuilderTest {

    @Test
    fun buildsVisualLogisticsStory() {
        val path = JourneyPathBuilder.build(
            locationsChronological = listOf(
                "Delhi Hub",
                "Delhi Hub",
                "Chennai Airport",
                "Renigunta",
                "Nagari",
                "Nagari",
            ),
            status = CanonicalStatus.IN_TRANSIT,
        )
        assertEquals(
            listOf("Picked up", "Delhi Hub", "Chennai Airport", "Renigunta", "Nagari", "Local Delivery", "Home"),
            path.stops.map { it.label },
        )
        assertEquals(
            listOf(
                JourneyStopKind.PICKED_UP,
                JourneyStopKind.HUB,
                JourneyStopKind.AIRPORT,
                JourneyStopKind.HUB,
                JourneyStopKind.HUB,
                JourneyStopKind.LOCAL_DELIVERY,
                JourneyStopKind.HOME,
            ),
            path.stops.map { it.kind },
        )
        assertTrue(path.stops[4].isCurrent) // Nagari
        assertTrue(path.stops.last().isDestination)
        assertFalse(path.stops.last().reached)
        assertTrue(path.hasPlottableStops)
    }

    @Test
    fun outForDelivery_marksLocalDeliveryCurrent() {
        val path = JourneyPathBuilder.build(
            locationsChronological = listOf("Chennai Airport", "Nagari"),
            status = CanonicalStatus.OUT_FOR_DELIVERY,
        )
        val local = path.stops.first { it.kind == JourneyStopKind.LOCAL_DELIVERY }
        assertTrue(local.reached)
        assertTrue(local.isCurrent)
        assertEquals("Home", path.stops.last().label)
        assertFalse(path.stops.last().reached)
    }

    @Test
    fun delivered_endsAtHome() {
        val path = JourneyPathBuilder.build(
            locationsChronological = listOf("Mumbai Hub", "Memari"),
            status = CanonicalStatus.DELIVERED,
        )
        assertEquals("Home", path.stops.last().label)
        assertTrue(path.stops.last().isDestination)
        assertTrue(path.stops.last().reached)
        assertFalse(path.stops.any { it.kind == JourneyStopKind.LOCAL_DELIVERY })
        assertFalse(path.stops.any { it.isCurrent })
    }

    @Test
    fun returnJourney_reversesDirection() {
        val path = JourneyPathBuilder.build(
            locationsChronological = listOf("Bhiwandi_Lonad_R (Maharashtra)"),
            status = CanonicalStatus.RETURNED,
        )
        assertTrue(path.isReturnJourney)
        assertEquals("Sender", path.stops.first().label)
        assertEquals("You", path.stops.last().label)
        assertTrue(path.stops.first().reached)
        assertTrue(path.stops.first().isDestination)
    }

    @Test
    fun emptyUnknown_hasNoStops() {
        assertTrue(
            JourneyPathBuilder.build(emptyList(), status = CanonicalStatus.UNKNOWN).stops.isEmpty(),
        )
    }

    @Test
    fun createdWithoutLocations_showsSkeleton() {
        val path = JourneyPathBuilder.build(emptyList(), status = CanonicalStatus.CREATED)
        assertEquals(listOf("Picked up", "Local Delivery", "Home"), path.stops.map { it.label })
        assertTrue(path.stops.first().isCurrent)
        assertFalse(path.stops.first().reached)
    }

    @Test
    fun facilityRevisit_keepsLatestOnly() {
        val path = JourneyPathBuilder.build(
            locationsChronological = listOf(
                "Delhi Hub",
                "Chennai Airport",
                "Renigunta",
                "Nagari",
                "Chennai Airport",
            ),
            status = CanonicalStatus.IN_TRANSIT,
        )
        assertEquals(
            listOf(
                "Picked up",
                "Delhi Hub",
                "Renigunta",
                "Nagari",
                "Chennai Airport",
                "Local Delivery",
                "Home",
            ),
            path.stops.map { it.label },
        )
        assertTrue(path.stops.first { it.label == "Chennai Airport" }.isCurrent)
    }
}

class FacilityCatalogTest {

    @Test
    fun resolvesKnownHubs() {
        assertNotNull(FacilityCatalog.resolve("Delhi Hub"))
        assertNotNull(FacilityCatalog.resolve("Chennai Airport"))
        assertNotNull(FacilityCatalog.resolve("Nagari"))
        assertEquals("Chennai Airport", FacilityCatalog.displayLabel("Chennai Airport"))
        assertEquals("Delhi Hub", FacilityCatalog.displayLabel("Delhi Hub"))
        assertEquals("Delhi Hub", FacilityCatalog.displayLabel("New Delhi"))
    }

    @Test
    fun unknownFacility_hasNoCoordinates() {
        assertNull(FacilityCatalog.resolve("Some Unknown Sort Center XYZ"))
    }
}
