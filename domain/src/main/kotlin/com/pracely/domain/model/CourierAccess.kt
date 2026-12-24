package com.pracely.domain.model

/**
 * How the app reaches a courier's tracking surface.
 */
enum class CourierAccess {
    DIRECT,
    PROXY_REQUIRED,
    UNSUPPORTED,
}

enum class CourierCapability {
    TRACK,
    DETECT,
    ETA,
}
