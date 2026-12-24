package com.pracely.domain.insights

import com.pracely.domain.journey.JourneyPathBuilder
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
)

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
        val delivered = shipments.filter {
            !it.archived &&
                (it.status == CanonicalStatus.DELIVERED || it.manualDelivered) &&
                it.deliveredAtEpochMillis != null
        }
        val durationsHours = delivered.mapNotNull { s ->
            val end = s.deliveredAtEpochMillis ?: return@mapNotNull null
            val hours = (end - s.createdAtEpochMillis) / 3_600_000.0
            hours.takeIf { it in 0.5..720.0 }
        }.sorted()

        val byCourier = shipments
            .filter { !it.archived }
            .groupBy { it.courierId }
            .map { (id, list) ->
                val deliveredHere = list.filter {
                    (it.status == CanonicalStatus.DELIVERED || it.manualDelivered) &&
                        it.deliveredAtEpochMillis != null
                }
                val inProgress = list.count {
                    !it.status.isTerminal && !it.manualDelivered
                }
                val hours = deliveredHere.mapNotNull { s ->
                    val end = s.deliveredAtEpochMillis ?: return@mapNotNull null
                    ((end - s.createdAtEpochMillis) / 3_600_000.0).takeIf { it in 0.5..720.0 }
                }
                CourierInsight(
                    courierId = id,
                    courierDisplayName = courierNames[id] ?: id.value,
                    shipmentCount = list.size,
                    deliveredCount = deliveredHere.size,
                    inProgressCount = inProgress,
                    lastUsedEpochMillis = list.maxOfOrNull { it.lastActivityEpochMillis },
                    averageDeliveryHours = hours.takeIf { it.isNotEmpty() }?.average(),
                )
            }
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

    private fun aggregateJourneys(shipments: List<InsightShipmentInput>): JourneyAggregate {
        val cityLabels = mutableSetOf<String>()
        var hubs = 0
        var airports = 0

        shipments.filter { !it.archived && it.eventLocations.isNotEmpty() }.forEach { shipment ->
            val path = JourneyPathBuilder.build(shipment.eventLocations, shipment.status)
            path.stops.forEach { stop ->
                when (stop.kind) {
                    JourneyStopKind.HUB -> {
                        hubs++
                        cityLabels.add(stop.label)
                    }
                    JourneyStopKind.AIRPORT -> {
                        airports++
                        cityLabels.add(stop.label)
                    }
                    JourneyStopKind.PICKED_UP,
                    JourneyStopKind.LOCAL_DELIVERY,
                    -> {
                        if (stop.label != "Picked up" && stop.label != "Local Delivery") {
                            cityLabels.add(stop.label)
                        }
                    }
                    JourneyStopKind.HOME -> Unit
                }
            }
        }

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
                .map { "${it.emoji} ${it.label}" }
        } ?: emptyList()

        return JourneyAggregate(
            citiesVisited = cityLabels.size,
            hubsVisited = hubs,
            airportsVisited = airports,
            recentJourneyLabels = recentLabels,
        )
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

    fun formatHours(hours: Double): String = when {
        hours < 24 -> "${hours.roundToLong()}h"
        hours < 48 -> "1 day"
        else -> "${(hours / 24.0).roundToLong()} days"
    }
}
