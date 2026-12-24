package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus

/**
 * Journey fill along the delivery path — shared by Home pulse and status visuals.
 * 0f at created → 1f at delivered; null when a bar would mislead (failures, returns).
 */
object JourneyProgress {

    fun fraction(status: CanonicalStatus): Float? = when (status) {
        CanonicalStatus.UNKNOWN -> null
        CanonicalStatus.CREATED -> 0.08f
        CanonicalStatus.PICKED_UP -> 0.2f
        CanonicalStatus.IN_TRANSIT -> 0.5f
        CanonicalStatus.AT_HUB -> 0.35f
        CanonicalStatus.OUT_FOR_DELIVERY -> 0.8f
        CanonicalStatus.DELIVERED -> 1f
        CanonicalStatus.REROUTED -> 0.5f
        CanonicalStatus.ATTEMPT_MISSED -> 0.8f
        CanonicalStatus.RESCHEDULED -> 0.35f
        CanonicalStatus.DELAYED -> 0.5f
        CanonicalStatus.FAILED,
        CanonicalStatus.EXCEPTION,
        CanonicalStatus.LOST,
        CanonicalStatus.CANCELLED,
        CanonicalStatus.RETURN_IN_PROGRESS,
        CanonicalStatus.RETURNED,
        -> null
    }
}
