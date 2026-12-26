package com.pracely.domain.courier

import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.result.Outcome

/**
 * Pure contracts for courier integrations (no Android types).
 * Implementations live in `:courier`.
 */
interface CourierProvider {
    val id: CourierId
    val displayName: String
    val access: CourierAccess
    val capabilities: Set<CourierCapability>

    fun detect(trackingNumber: TrackingNumber): DetectionResult

    suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot>

    /**
     * Public tracking page for this shipment, used as an escape hatch when the
     * in-app data is stale or the API breaks. Null when the courier has none.
     */
    fun trackingWebsiteUrl(trackingNumber: TrackingNumber): String? = null
}

data class DetectionResult(
    val courierId: CourierId,
    val confidence: DetectionConfidence,
)

enum class DetectionConfidence {
    HIGH,
    MEDIUM,
    LOW,
    NONE,
}

interface CourierRegistry {
    fun all(): List<CourierProvider>

    fun find(id: CourierId): CourierProvider?

    fun detect(trackingNumber: TrackingNumber): List<DetectionResult>
}

/** This courier's updates can't be read in the app, so its own page shows them. */
fun CourierRegistry.isWebsiteOnly(id: CourierId): Boolean =
    find(id)?.let { it.access != CourierAccess.DIRECT } ?: false
