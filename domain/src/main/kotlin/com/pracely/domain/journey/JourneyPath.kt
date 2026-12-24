package com.pracely.domain.journey

import com.pracely.domain.model.CanonicalStatus

/**
 * A courier facility / city stop derived from scan locations — never a live
 * GPS ping. Couriers rarely expose coordinates; hubs are what we can plot.
 */
data class GeoPoint(val latitude: Double, val longitude: Double)

enum class JourneyStopKind {
    PICKED_UP,
    HUB,
    AIRPORT,
    LOCAL_DELIVERY,
    HOME,
}

data class JourneyStop(
    /** Clean city/hub label shown on the map rail. */
    val label: String,
    /** Visual glyph — 📦 🏢 ✈ 🚚 🏠. */
    val emoji: String,
    val kind: JourneyStopKind,
    /** Original scan location text (e.g. "Delhi Hub"); synthetic stops reuse the label. */
    val rawLocation: String,
    val point: GeoPoint?,
    val reached: Boolean,
    val isCurrent: Boolean,
    val isDestination: Boolean = false,
)

data class JourneyPath(
    val stops: List<JourneyStop>,
    /** True when the package is travelling back to the sender — UI reverses direction. */
    val isReturnJourney: Boolean = false,
) {
    val hasPlottableStops: Boolean get() = stops.count { it.point != null } >= 2
    val currentIndex: Int get() = stops.indexOfFirst { it.isCurrent }.coerceAtLeast(0)
}

/**
 * Builds a human logistics story from chronological scan locations:
 *
 * 📦 Picked up → 🏢 Delhi Hub → ✈ Chennai Airport → 🚚 Local Delivery → 🏠 Home
 *
 * Never shows courier jargon (Arrived / Connected / Dispatched / Received).
 */
object JourneyPathBuilder {

    /** Package is moving between, or sitting at, courier facilities. */
    private val FACILITY_STATUSES = setOf(
        CanonicalStatus.IN_TRANSIT,
        CanonicalStatus.AT_HUB,
        CanonicalStatus.DELAYED,
        CanonicalStatus.REROUTED,
        CanonicalStatus.RESCHEDULED,
    )

    private val LAST_MILE_STATUSES = setOf(
        CanonicalStatus.OUT_FOR_DELIVERY,
        CanonicalStatus.ATTEMPT_MISSED,
        CanonicalStatus.FAILED,
    )

    fun build(
        locationsChronological: List<String>,
        status: CanonicalStatus,
        catalog: FacilityCatalog = FacilityCatalog,
    ): JourneyPath {
        val cleaned = locationsChronological
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (cleaned.isEmpty() && status == CanonicalStatus.UNKNOWN) {
            return JourneyPath(emptyList())
        }

        val unique = latestVisits(cleaned)
        if (status == CanonicalStatus.RETURN_IN_PROGRESS || status == CanonicalStatus.RETURNED) {
            return buildReturnJourney(unique, status, catalog)
        }

        val isDelivered = status == CanonicalStatus.DELIVERED
        val stops = buildList {
            add(pickedUpStop(status, hasFacilities = unique.isNotEmpty()))
            addAll(facilityStops(unique, status, catalog))
            if (!isDelivered) add(localDeliveryStop(active = status in LAST_MILE_STATUSES))
            add(homeStop(isDelivered))
        }
        return JourneyPath(stops)
    }

    /**
     * If a facility reappears later (noisy scans), keep the latest visit only
     * so "where now" stays at the end of the path — no duplicate hubs.
     */
    private fun latestVisits(locations: List<String>): List<String> =
        locations.fold(mutableListOf()) { acc, location ->
            // A back-to-back repeat keeps the wording of its first scan.
            if (acc.lastOrNull()?.equals(location, ignoreCase = true) != true) {
                acc.removeAll { it.equals(location, ignoreCase = true) }
                acc += location
            }
            acc
        }

    private fun pickedUpStop(status: CanonicalStatus, hasFacilities: Boolean) = JourneyStop(
        label = "Picked up",
        emoji = "📦",
        kind = JourneyStopKind.PICKED_UP,
        rawLocation = "Picked up",
        point = null,
        reached = hasFacilities ||
            status == CanonicalStatus.PICKED_UP ||
            status == CanonicalStatus.DELIVERED ||
            status in FACILITY_STATUSES ||
            status in LAST_MILE_STATUSES,
        isCurrent = status == CanonicalStatus.PICKED_UP ||
            (status == CanonicalStatus.CREATED && !hasFacilities),
    )

    private fun facilityStops(
        locations: List<String>,
        status: CanonicalStatus,
        catalog: FacilityCatalog,
    ): List<JourneyStop> = locations.mapIndexed { index, raw ->
        val label = catalog.displayLabel(raw)
        val kind = classifyFacility(label, raw)
        JourneyStop(
            label = label,
            emoji = facilityEmoji(kind, label, raw),
            kind = kind,
            rawLocation = raw,
            point = catalog.resolve(raw),
            reached = true,
            isCurrent = index == locations.lastIndex && status in FACILITY_STATUSES,
        )
    }

    private fun localDeliveryStop(active: Boolean) = JourneyStop(
        label = "Local Delivery",
        emoji = "🚚",
        kind = JourneyStopKind.LOCAL_DELIVERY,
        rawLocation = "Local Delivery",
        point = null,
        reached = active,
        isCurrent = active,
    )

    private fun homeStop(isDelivered: Boolean) = JourneyStop(
        label = "Home",
        emoji = "🏠",
        kind = JourneyStopKind.HOME,
        rawLocation = "Home",
        point = null,
        reached = isDelivered,
        isCurrent = false,
        isDestination = true,
    )

    /**
     * Reverse journey — sender at top (destination), recipient at bottom (origin of return leg).
     * Replay animates upward toward the sender.
     */
    private fun buildReturnJourney(
        unique: List<String>,
        status: CanonicalStatus,
        catalog: FacilityCatalog,
    ): JourneyPath {
        val isComplete = status == CanonicalStatus.RETURNED
        val stops = mutableListOf<JourneyStop>()

        stops += JourneyStop(
            label = "Sender",
            emoji = "📦",
            kind = JourneyStopKind.PICKED_UP,
            rawLocation = "Sender",
            point = null,
            reached = isComplete,
            isCurrent = isComplete,
            isDestination = true,
        )

        val hubs = unique.reversed()
        hubs.forEachIndexed { index, raw ->
            val label = catalog.displayLabel(raw)
            val kind = classifyFacility(label, raw)
            val currentHere = !isComplete && index == 0 && hubs.isNotEmpty()
            stops += JourneyStop(
                label = label,
                emoji = facilityEmoji(kind, label, raw),
                kind = kind,
                rawLocation = raw,
                point = catalog.resolve(raw),
                reached = isComplete || index > 0,
                isCurrent = currentHere,
            )
        }

        stops += JourneyStop(
            label = "You",
            emoji = "🏠",
            kind = JourneyStopKind.HOME,
            rawLocation = "Recipient",
            point = null,
            reached = true,
            isCurrent = !isComplete && hubs.isEmpty(),
        )

        return JourneyPath(stops = stops, isReturnJourney = true)
    }

    private fun classifyFacility(label: String, raw: String): JourneyStopKind {
        val hay = "$label $raw".lowercase()
        return if (hay.contains("airport") || hay.contains(" maa") || hay.endsWith(" maa")) {
            JourneyStopKind.AIRPORT
        } else {
            JourneyStopKind.HUB
        }
    }

    private fun facilityEmoji(kind: JourneyStopKind, label: String, raw: String): String {
        if (kind == JourneyStopKind.AIRPORT) return "✈"
        if (kind != JourneyStopKind.HUB) return kind.baseEmoji
        val hay = "$label $raw".lowercase()
        return when {
            hay.contains("sort") || hay.contains("warehouse") -> "📦"
            hay.contains("delivery") && !hay.contains("out for") -> "🚚"
            hay.contains("process") || hay.contains("hub") || hay.contains("facility") -> "🏢"
            hay.contains("airport") -> "✈"
            else -> "📦"
        }
    }

    private val JourneyStopKind.baseEmoji: String
        get() = when (this) {
            JourneyStopKind.PICKED_UP -> "🟢"
            JourneyStopKind.HUB -> "🏢"
            JourneyStopKind.AIRPORT -> "✈"
            JourneyStopKind.LOCAL_DELIVERY -> "🚚"
            JourneyStopKind.HOME -> "🏠"
        }
}
