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

        val unique = cleaned.fold(mutableListOf<String>()) { acc, location ->
            if (acc.lastOrNull()?.equals(location, ignoreCase = true) != true) {
                acc += location
            }
            acc
        }.let { consecutive ->
            // If a facility reappears later (noisy scans), keep the latest visit only
            // so "where now" stays at the end of the path — no duplicate hubs.
            consecutive.fold(mutableListOf<String>()) { acc, location ->
                acc.removeAll { it.equals(location, ignoreCase = true) }
                acc += location
                acc
            }
        }

        val isReturn = status == CanonicalStatus.RETURN_IN_PROGRESS ||
            status == CanonicalStatus.RETURNED
        if (isReturn) {
            return buildReturnJourney(unique, status, catalog)
        }

        val isDelivered = status == CanonicalStatus.DELIVERED
        val atLocalDelivery = status == CanonicalStatus.OUT_FOR_DELIVERY ||
            status == CanonicalStatus.ATTEMPT_MISSED ||
            status == CanonicalStatus.FAILED
        val inFacilityPhase = status == CanonicalStatus.IN_TRANSIT ||
            status == CanonicalStatus.AT_HUB ||
            status == CanonicalStatus.DELAYED ||
            status == CanonicalStatus.REROUTED ||
            status == CanonicalStatus.RESCHEDULED
        val pickedUpReached = unique.isNotEmpty() ||
            status == CanonicalStatus.PICKED_UP ||
            inFacilityPhase ||
            atLocalDelivery ||
            isDelivered

        val stops = mutableListOf<JourneyStop>()

        stops += JourneyStop(
            label = "Picked up",
            emoji = "📦",
            kind = JourneyStopKind.PICKED_UP,
            rawLocation = "Picked up",
            point = null,
            reached = pickedUpReached,
            isCurrent = status == CanonicalStatus.PICKED_UP ||
                (status == CanonicalStatus.CREATED && unique.isEmpty()),
        )

        unique.forEachIndexed { index, raw ->
            val label = catalog.displayLabel(raw)
            val kind = classifyFacility(label, raw)
            val isLastFacility = index == unique.lastIndex
            val currentHere = isLastFacility && inFacilityPhase && !isDelivered && !atLocalDelivery
            stops += JourneyStop(
                label = label,
                emoji = facilityEmoji(kind, label, raw),
                kind = kind,
                rawLocation = raw,
                point = catalog.resolve(raw),
                reached = true,
                isCurrent = currentHere,
            )
        }

        if (!isDelivered) {
            stops += JourneyStop(
                label = "Local Delivery",
                emoji = "🚚",
                kind = JourneyStopKind.LOCAL_DELIVERY,
                rawLocation = "Local Delivery",
                point = null,
                reached = atLocalDelivery,
                isCurrent = atLocalDelivery,
            )
        }

        stops += JourneyStop(
            label = "Home",
            emoji = "🏠",
            kind = JourneyStopKind.HOME,
            rawLocation = "Home",
            point = null,
            reached = isDelivered,
            isCurrent = false,
            isDestination = true,
        )

        return JourneyPath(stops)
    }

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
