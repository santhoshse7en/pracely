package com.pracely.domain.copy

import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import java.time.ZoneId

/**
 * Top-of-detail hero that answers "where is my parcel?" in one glance.
 */
data class PackageStatusHero(
    val eyebrow: String,
    val place: String,
    val expectation: String?,
)

object PackageStatusHeroCopy {

    fun forShipment(
        path: JourneyPath,
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): PackageStatusHero? {
        val current = path.stops.firstOrNull { it.isCurrent }
            ?: path.stops.lastOrNull { it.reached }
            ?: return null

        val (eyebrow, place) = when {
            status == CanonicalStatus.DELIVERED ->
                "Your package was delivered" to
                    if (current.kind == JourneyStopKind.HOME) "Home" else current.label

            status == CanonicalStatus.OUT_FOR_DELIVERY ->
                "Your package is out for delivery" to current.label

            status == CanonicalStatus.ATTEMPT_MISSED ->
                "Delivery was attempted" to current.label

            status == CanonicalStatus.RETURN_IN_PROGRESS ->
                "Your package is returning" to current.label

            status == CanonicalStatus.RETURNED ->
                "Back with sender" to current.label

            current.kind == JourneyStopKind.PICKED_UP ->
                "Your package was picked up" to current.label

            current.kind == JourneyStopKind.LOCAL_DELIVERY ->
                "Your package is near you" to current.label

            else -> "Your package is in" to current.label
        }

        return PackageStatusHero(
            eyebrow = eyebrow,
            place = place,
            expectation = ArrivalCopy.forShipment(status, etaEpochMillis, nowEpochMillis, zone)?.sentence,
        )
    }
}
