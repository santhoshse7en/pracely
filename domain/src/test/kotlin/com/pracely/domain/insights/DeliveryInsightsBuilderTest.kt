package com.pracely.domain.insights

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryInsightsBuilderTest {

    @Test
    @Suppress("LongMethod") // Mostly fixture data.
    fun computesCourierInsightsAndMedian() {
        val day = 86_400_000L
        val inputs = listOf(
            InsightShipmentInput(
                courierId = CourierId.Delhivery,
                status = CanonicalStatus.DELIVERED,
                createdAtEpochMillis = 0,
                deliveredAtEpochMillis = 2 * day,
                archived = false,
                manualDelivered = false,
                lastActivityEpochMillis = 2 * day,
                eventLocations = listOf("Delhi Hub", "Mumbai Hub"),
            ),
            InsightShipmentInput(
                courierId = CourierId.Delhivery,
                status = CanonicalStatus.DELIVERED,
                createdAtEpochMillis = 0,
                deliveredAtEpochMillis = 4 * day,
                archived = false,
                manualDelivered = false,
                lastActivityEpochMillis = 4 * day,
                eventLocations = listOf("Chennai Hub"),
            ),
            InsightShipmentInput(
                courierId = CourierId.BlueDart,
                status = CanonicalStatus.IN_TRANSIT,
                createdAtEpochMillis = 0,
                deliveredAtEpochMillis = null,
                archived = false,
                manualDelivered = false,
                lastActivityEpochMillis = day,
                eventLocations = listOf("Bangalore Hub"),
            ),
            InsightShipmentInput(
                courierId = CourierId.Ekart,
                status = CanonicalStatus.DELIVERED,
                createdAtEpochMillis = 0,
                deliveredAtEpochMillis = 3 * day,
                archived = true,
                manualDelivered = false,
                lastActivityEpochMillis = 3 * day,
                eventLocations = emptyList(),
            ),
        )
        val insights = DeliveryInsightsBuilder.build(
            shipments = inputs,
            courierNames = mapOf(
                CourierId.Delhivery to "Delhivery",
                CourierId.BlueDart to "Blue Dart",
                CourierId.Ekart to "Ekart",
            ),
        )
        assertEquals(4, insights.totalShipments)
        assertEquals(2, insights.deliveredCount)
        assertEquals(1, insights.activeCount)
        assertEquals(1, insights.archivedCount)
        assertNull(insights.medianDeliveryHours)
        assertEquals(CourierId.Delhivery, insights.favoriteCourierId)
        assertEquals("Delhivery", insights.favoriteCourierName)
        assertFalse(insights.hasRichInsights)
        assertTrue(insights.courierStats.first().courierId == CourierId.Delhivery)
        assertEquals(1, insights.courierStats.first { it.courierId == CourierId.BlueDart }.inProgressCount)
    }

    @Test
    fun favoriteCourier_nullWhenShipmentCountsTie() {
        val day = 86_400_000L
        val inputs = listOf(
            InsightShipmentInput(
                courierId = CourierId.Delhivery,
                status = CanonicalStatus.IN_TRANSIT,
                createdAtEpochMillis = 0,
                deliveredAtEpochMillis = null,
                archived = false,
                manualDelivered = false,
                lastActivityEpochMillis = 2 * day,
                eventLocations = emptyList(),
            ),
            InsightShipmentInput(
                courierId = CourierId.BlueDart,
                status = CanonicalStatus.IN_TRANSIT,
                createdAtEpochMillis = 0,
                deliveredAtEpochMillis = null,
                archived = false,
                manualDelivered = false,
                lastActivityEpochMillis = day,
                eventLocations = emptyList(),
            ),
        )
        val insights = DeliveryInsightsBuilder.build(
            shipments = inputs,
            courierNames = mapOf(
                CourierId.Delhivery to "Delhivery",
                CourierId.BlueDart to "Blue Dart",
            ),
        )
        assertNull(insights.favoriteCourierId)
        assertNull(insights.favoriteCourierName)
    }

    @Test
    fun unlocksRichInsightsAfterFiveDeliveries() {
        val day = 86_400_000L
        val inputs = (1..5).map { index ->
            InsightShipmentInput(
                courierId = CourierId.Delhivery,
                status = CanonicalStatus.DELIVERED,
                createdAtEpochMillis = 0,
                deliveredAtEpochMillis = index * day,
                archived = false,
                manualDelivered = false,
                lastActivityEpochMillis = index * day,
                eventLocations = listOf("Delhi Hub", "Mumbai Airport"),
            )
        }
        val insights = DeliveryInsightsBuilder.build(
            shipments = inputs,
            courierNames = mapOf(CourierId.Delhivery to "Delhivery"),
        )
        assertTrue(insights.hasRichInsights)
        assertEquals(5, insights.deliveredCount)
        assertTrue(insights.medianDeliveryHours != null)
        assertTrue(insights.fastestDeliveryHours != null)
        assertTrue(insights.hubsVisited > 0)
        assertTrue(insights.recentJourneyLabels.isNotEmpty())
    }

    @Test
    fun typicalHours_isUnknownUntilEnoughPackagesArrived() {
        val hour = 3_600_000L
        fun insights(delivered: Int) = DeliveryInsightsBuilder.build(
            shipments = List(delivered) {
                InsightShipmentInput(
                    courierId = CourierId.Delhivery,
                    status = CanonicalStatus.DELIVERED,
                    createdAtEpochMillis = 0,
                    deliveredAtEpochMillis = 48 * hour,
                    archived = false,
                    manualDelivered = false,
                    lastActivityEpochMillis = 48 * hour,
                    eventLocations = emptyList(),
                )
            },
            courierNames = mapOf(CourierId.Delhivery to "Delhivery"),
        )

        assertNull(insights(TYPICAL_DELIVERY_MIN_SAMPLES - 1).typicalHours(CourierId.Delhivery))
        assertEquals(48.0, insights(TYPICAL_DELIVERY_MIN_SAMPLES).typicalHours(CourierId.Delhivery)!!, 0.01)
        assertNull(insights(TYPICAL_DELIVERY_MIN_SAMPLES).typicalHours(CourierId.Ekart))
        assertNull(insights(TYPICAL_DELIVERY_MIN_SAMPLES).typicalHours(null))
    }

    @Test
    fun formatHours_keepsHalfDaysApart() {
        assertEquals("1 hour", DeliveryInsightsBuilder.formatHours(1.2))
        assertEquals("23 hours", DeliveryInsightsBuilder.formatHours(23.4))
        assertEquals("1 day", DeliveryInsightsBuilder.formatHours(23.6))
        assertEquals("1.5 days", DeliveryInsightsBuilder.formatHours(36.0))
        assertEquals("2 days", DeliveryInsightsBuilder.formatHours(48.0))
    }
}
