package com.pracely.domain.insights

import com.pracely.domain.journey.JourneyPathBuilder
import com.pracely.domain.journey.JourneyStop
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import kotlin.math.roundToLong

/** Minimum completed deliveries before we show a typical-time estimate. */
const val TYPICAL_DELIVERY_MIN_SAMPLES = 3

/** Minimum completed deliveries before richer journey and speed stats unlock. */
const val RICH_INSIGHTS_MIN_DELIVERED = 5

/**
 * Local-only aggregates over the user's shipment history —
 * delivery times, favorite couriers, and journey highlights.
 */
data class DeliveryInsights(
    val totalShipments: Int,
    val deliveredCount: Int,
    val activeCount: Int,
    val archivedCount: Int,
    /** Median hours from created → delivered. Null until [TYPICAL_DELIVERY_MIN_SAMPLES] samples. */
    val medianDeliveryHours: Double?,
    val averageDeliveryHours: Double?,
    val courierStats: List<CourierInsight>,
    val favoriteCourierId: CourierId?,
    val favoriteCourierName: String?,
    val hasRichInsights: Boolean,
    val fastestDeliveryHours: Double?,
    val slowestDeliveryHours: Double?,
    val citiesVisited: Int,
    val hubsVisited: Int,
    val airportsVisited: Int,
    /** Labels from the most recent delivered package's journey — powers the route preview. */
    val recentJourneyLabels: List<String>,
) {
    /** How long this courier usually takes. Null until enough of its packages have arrived. */
    fun typicalHours(courierId: CourierId?): Double? = courierStats
        .firstOrNull { it.courierId == courierId && it.deliveredCount >= TYPICAL_DELIVERY_MIN_SAMPLES }
        ?.averageDeliveryHours
}

data class CourierInsight(
    val courierId: CourierId,
    val courierDisplayName: String,
    val shipmentCount: Int,
    val deliveredCount: Int,
    val inProgressCount: Int,
    val lastUsedEpochMillis: Long?,
    val averageDeliveryHours: Double?,
)

data class InsightShipmentInput(
    val courierId: CourierId,
    val status: CanonicalStatus,
    val createdAtEpochMillis: Long,
    val deliveredAtEpochMillis: Long?,
    val archived: Boolean,
    val manualDelivered: Boolean,
    val lastActivityEpochMillis: Long,
    val eventLocations: List<String>,
)

object DeliveryInsightsBuilder {

    fun build(
        shipments: List<InsightShipmentInput>,
        courierNames: Map<CourierId, String>,
    ): DeliveryInsights {
        val active = shipments.count {
            !it.archived && !it.status.isTerminal && !it.manualDelivered
        }
        val archived = shipments.count { it.archived }
        val delivered = shipments.filter { !it.archived && it.hasDeliveryRecord() }
        val durationsHours = delivered.mapNotNull { it.deliveryHoursOrNull() }.sorted()

        val byCourier = shipments
            .filter { !it.archived }
            .groupBy { it.courierId }
            .map { (id, list) -> courierInsight(id, list, courierNames) }
            .sortedWith(
                compareByDescending<CourierInsight> { it.shipmentCount }
                    .thenByDescending { it.lastUsedEpochMillis ?: 0L },
            )

        // Only mark a favorite when one courier clearly leads — hide star on ties.
        val maxCount = byCourier.maxOfOrNull { it.shipmentCount } ?: 0
        val favorite = byCourier
            .filter { it.shipmentCount == maxCount && maxCount > 0 }
            .singleOrNull()
        val journey = aggregateJourneys(shipments)
        val hasRich = delivered.size >= RICH_INSIGHTS_MIN_DELIVERED

        return DeliveryInsights(
            totalShipments = shipments.size,
            deliveredCount = delivered.size,
            activeCount = active,
            archivedCount = archived,
            medianDeliveryHours = durationsHours.medianOrNull(),
            averageDeliveryHours = durationsHours.takeIf { it.isNotEmpty() }?.average(),
            courierStats = byCourier,
            favoriteCourierId = favorite?.courierId,
            favoriteCourierName = favorite?.courierDisplayName,
            hasRichInsights = hasRich,
            fastestDeliveryHours = durationsHours.minOrNull().takeIf { hasRich },
            slowestDeliveryHours = durationsHours.maxOrNull().takeIf { hasRich },
            citiesVisited = journey.citiesVisited,
            hubsVisited = journey.hubsVisited,
            airportsVisited = journey.airportsVisited,
            recentJourneyLabels = journey.recentJourneyLabels,
        )
    }

    private fun courierInsight(
        id: CourierId,
        shipments: List<InsightShipmentInput>,
        courierNames: Map<CourierId, String>,
    ): CourierInsight {
        val delivered = shipments.filter { it.hasDeliveryRecord() }
        val hours = delivered.mapNotNull { it.deliveryHoursOrNull() }
        return CourierInsight(
            courierId = id,
            courierDisplayName = courierNames[id] ?: id.value,
            shipmentCount = shipments.size,
            deliveredCount = delivered.size,
            inProgressCount = shipments.count { !it.status.isTerminal && !it.manualDelivered },
            lastUsedEpochMillis = shipments.maxOfOrNull { it.lastActivityEpochMillis },
            averageDeliveryHours = hours.takeIf { it.isNotEmpty() }?.average(),
        )
    }

    private fun InsightShipmentInput.hasDeliveryRecord(): Boolean =
        (status == CanonicalStatus.DELIVERED || manualDelivered) && deliveredAtEpochMillis != null

    /** Null when undelivered or implausible (under 30 minutes / over 30 days). */
    private fun InsightShipmentInput.deliveryHoursOrNull(): Double? {
        val end = deliveredAtEpochMillis ?: return null
        return ((end - createdAtEpochMillis) / 3_600_000.0).takeIf { it in 0.5..720.0 }
    }

    private fun aggregateJourneys(shipments: List<InsightShipmentInput>): JourneyAggregate {
        val stops = shipments
            .filter { !it.archived && it.eventLocations.isNotEmpty() }
            .flatMap { JourneyPathBuilder.build(it.eventLocations, it.status).stops }

        val recentDelivered = shipments
            .filter {
                !it.archived &&
                    it.deliveredAtEpochMillis != null &&
                    it.eventLocations.isNotEmpty()
            }
            .maxByOrNull { it.deliveredAtEpochMillis ?: 0L }

        val recentLabels = recentDelivered?.let { shipment ->
            JourneyPathBuilder.build(shipment.eventLocations, CanonicalStatus.DELIVERED)
                .stops
                .map { it.label }
        } ?: emptyList()

        return JourneyAggregate(
            citiesVisited = stops.mapNotNull(::cityLabelOrNull).distinct().size,
            hubsVisited = stops.count { it.kind == JourneyStopKind.HUB },
            airportsVisited = stops.count { it.kind == JourneyStopKind.AIRPORT },
            recentJourneyLabels = recentLabels,
        )
    }

    /** Synthetic stops ("Picked up", "Local Delivery", home) aren't places. */
    private fun cityLabelOrNull(stop: JourneyStop): String? = when (stop.kind) {
        JourneyStopKind.HUB, JourneyStopKind.AIRPORT -> stop.label
        JourneyStopKind.PICKED_UP, JourneyStopKind.LOCAL_DELIVERY ->
            stop.label.takeIf { it != "Picked up" && it != "Local Delivery" }
        JourneyStopKind.HOME -> null
    }

    private data class JourneyAggregate(
        val citiesVisited: Int,
        val hubsVisited: Int,
        val airportsVisited: Int,
        val recentJourneyLabels: List<String>,
    )

    private fun List<Double>.medianOrNull(): Double? {
        if (size < TYPICAL_DELIVERY_MIN_SAMPLES) return null
        val mid = size / 2
        return if (size % 2 == 0) {
            (this[mid - 1] + this[mid]) / 2.0
        } else {
            this[mid]
        }
    }

    /** Days to one decimal place, so two couriers that differ by half a day don't read the same. */
    fun formatHours(hours: Double): String {
        val wholeHours = hours.roundToLong()
        val tenthsOfADay = (hours / 2.4).roundToLong()
        return when {
            wholeHours == 1L -> "1 hour"
            wholeHours < 24 -> "$wholeHours hours"
            tenthsOfADay == 10L -> "1 day"
            tenthsOfADay % 10 == 0L -> "${tenthsOfADay / 10} days"
            else -> "${tenthsOfADay / 10}.${tenthsOfADay % 10} days"
        }
    }
}
