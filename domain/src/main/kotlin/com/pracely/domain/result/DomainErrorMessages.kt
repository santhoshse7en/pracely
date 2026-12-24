package com.pracely.domain.result

fun DomainError.userMessage(): String = when (this) {
    is DomainError.Network -> message ?: "Couldn't reach the courier. Your last update is still available."
    is DomainError.NotFound -> message ?: "Tracking number not found."
    is DomainError.Parse -> message ?: "Couldn't read tracking data. Try opening the courier website."
    is DomainError.Blocked -> message ?: "Courier temporarily blocked requests from this device."
    is DomainError.Unsupported ->
        message ?: "This courier opens on their website for live status."
    is DomainError.Validation -> message
    is DomainError.Unknown -> message ?: "Couldn't update right now. Try again in a moment."
}
