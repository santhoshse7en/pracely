package com.pracely.core.notification

import com.pracely.domain.model.CanonicalStatus
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decides which canonical transitions deserve a notification.
 */
@Singleton
class NotificationPolicy @Inject constructor() {
    fun shouldNotify(
        previous: CanonicalStatus,
        next: CanonicalStatus,
        hasLocation: Boolean = false,
    ): Boolean {
        if (previous == next) return false
        if (next in NOTIFY_ON) return true
        // Hub arrivals with a known place become "reached Chennai Airport".
        return hasLocation && next in LOCATION_NOTIFY
    }

    companion object {
        val NOTIFY_ON = setOf(
            CanonicalStatus.PICKED_UP,
            CanonicalStatus.OUT_FOR_DELIVERY,
            CanonicalStatus.DELIVERED,
            CanonicalStatus.FAILED,
            CanonicalStatus.DELAYED,
            CanonicalStatus.EXCEPTION,
            CanonicalStatus.REROUTED,
            CanonicalStatus.ATTEMPT_MISSED,
            CanonicalStatus.RESCHEDULED,
            CanonicalStatus.RETURN_IN_PROGRESS,
            CanonicalStatus.RETURNED,
            CanonicalStatus.LOST,
            CanonicalStatus.CANCELLED,
        )

        val LOCATION_NOTIFY = setOf(
            CanonicalStatus.AT_HUB,
            CanonicalStatus.IN_TRANSIT,
        )
    }
}
