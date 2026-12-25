package com.pracely.core.notification

import com.pracely.domain.model.CanonicalStatus

/** The kinds of delivery update a user can switch off one by one. All start on. */
enum class NotificationTopic(val statuses: Set<CanonicalStatus>) {
    PICKED_UP(setOf(CanonicalStatus.PICKED_UP)),
    ON_THE_WAY(NotificationPolicy.LOCATION_NOTIFY),
    OUT_FOR_DELIVERY(setOf(CanonicalStatus.OUT_FOR_DELIVERY)),
    DELIVERED(setOf(CanonicalStatus.DELIVERED)),
    PROBLEMS(
        setOf(
            CanonicalStatus.FAILED,
            CanonicalStatus.DELAYED,
            CanonicalStatus.EXCEPTION,
            CanonicalStatus.REROUTED,
            CanonicalStatus.ATTEMPT_MISSED,
            CanonicalStatus.RESCHEDULED,
            CanonicalStatus.LOST,
            CanonicalStatus.CANCELLED,
        ),
    ),
    RETURNS(setOf(CanonicalStatus.RETURN_IN_PROGRESS, CanonicalStatus.RETURNED)),
    ;

    companion object {
        /** Null for statuses that never notify. */
        fun of(status: CanonicalStatus): NotificationTopic? = entries.firstOrNull { status in it.statuses }
    }
}
