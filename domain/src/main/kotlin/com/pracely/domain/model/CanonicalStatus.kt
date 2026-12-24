package com.pracely.domain.model

/**
 * Courier-agnostic shipment lifecycle statuses.
 * Locked by STATUS_SYSTEM.md — UI must not branch on raw courier strings.
 */
enum class CanonicalStatus {
    UNKNOWN,
    CREATED,
    PICKED_UP,
    IN_TRANSIT,
    AT_HUB,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED,
    DELAYED,
    EXCEPTION,

    /** Courier rebooked onto a new AWB / changed destination mid-journey. */
    REROUTED,

    /** Courier went OFD but couldn't hand over; will try again. */
    ATTEMPT_MISSED,

    /** OFD was pulled back to a hub — attempt postponed. */
    RESCHEDULED,

    RETURN_IN_PROGRESS,
    RETURNED,
    LOST,
    CANCELLED,
    ;

    val isTerminal: Boolean
        get() = this == DELIVERED ||
            this == RETURNED ||
            this == LOST ||
            this == CANCELLED
}

@Suppress("CyclomaticComplexMethod") // Exhaustive enum → label table; complexity is nominal.
fun CanonicalStatus.displayLabel(): String = when (this) {
    CanonicalStatus.UNKNOWN -> "Status unavailable"
    CanonicalStatus.CREATED -> "Shipment created"
    CanonicalStatus.PICKED_UP -> "Picked up"
    CanonicalStatus.IN_TRANSIT -> "In transit"
    CanonicalStatus.AT_HUB -> "At hub"
    CanonicalStatus.OUT_FOR_DELIVERY -> "Out for delivery"
    CanonicalStatus.DELIVERED -> "Delivered"
    CanonicalStatus.FAILED -> "Delivery failed"
    CanonicalStatus.DELAYED -> "Delayed"
    CanonicalStatus.EXCEPTION -> "Attention needed"
    CanonicalStatus.REROUTED -> "Shipment rerouted"
    CanonicalStatus.ATTEMPT_MISSED -> "Delivery attempt missed"
    CanonicalStatus.RESCHEDULED -> "Delivery rescheduled"
    CanonicalStatus.RETURN_IN_PROGRESS -> "Returning to sender"
    CanonicalStatus.RETURNED -> "Returned to sender"
    CanonicalStatus.LOST -> "Reported lost"
    CanonicalStatus.CANCELLED -> "Cancelled"
}
