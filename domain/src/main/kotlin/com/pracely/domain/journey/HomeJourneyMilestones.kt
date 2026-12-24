package com.pracely.domain.journey

import com.pracely.domain.model.CanonicalStatus

/**
 * Fixed milestone rails for home cards — always readable, never courier jargon.
 *
 * Delivery: Package → Hub → Airport → Out for delivery → Home
 * Return:   Home → Out for delivery → Hub → Package
 */
enum class JourneyMilestone {
    Package,
    Hub,
    Airport,
    Truck,
    Home,
}

object HomeJourneyMilestones {

    val delivery: List<JourneyMilestone> = listOf(
        JourneyMilestone.Package,
        JourneyMilestone.Hub,
        JourneyMilestone.Airport,
        JourneyMilestone.Truck,
        JourneyMilestone.Home,
    )

    val returnJourney: List<JourneyMilestone> = listOf(
        JourneyMilestone.Home,
        JourneyMilestone.Truck,
        JourneyMilestone.Hub,
        JourneyMilestone.Package,
    )

    fun milestones(status: CanonicalStatus): List<JourneyMilestone> = when (status) {
        CanonicalStatus.RETURN_IN_PROGRESS, CanonicalStatus.RETURNED -> returnJourney
        else -> delivery
    }

    fun currentIndex(status: CanonicalStatus): Int = when (status) {
        CanonicalStatus.UNKNOWN, CanonicalStatus.CREATED -> 0
        CanonicalStatus.PICKED_UP -> 0
        CanonicalStatus.AT_HUB, CanonicalStatus.RESCHEDULED -> 1
        CanonicalStatus.IN_TRANSIT, CanonicalStatus.DELAYED, CanonicalStatus.REROUTED -> 2
        CanonicalStatus.OUT_FOR_DELIVERY, CanonicalStatus.ATTEMPT_MISSED, CanonicalStatus.FAILED -> 3
        CanonicalStatus.DELIVERED -> delivery.lastIndex
        CanonicalStatus.RETURN_IN_PROGRESS -> 2
        CanonicalStatus.RETURNED -> returnJourney.lastIndex
        CanonicalStatus.EXCEPTION, CanonicalStatus.CANCELLED, CanonicalStatus.LOST -> 1
    }
}
