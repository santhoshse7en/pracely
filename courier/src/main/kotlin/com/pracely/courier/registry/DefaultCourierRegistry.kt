package com.pracely.courier.registry

import com.pracely.domain.courier.CourierProvider
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.courier.DetectionResult
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber

/**
 * In-memory registry. Providers injected when adapters are implemented.
 */
class DefaultCourierRegistry(
    private val providers: List<CourierProvider>,
) : CourierRegistry {

    override fun all(): List<CourierProvider> = providers

    override fun find(id: CourierId): CourierProvider? = providers.firstOrNull { it.id == id }

    override fun detect(trackingNumber: TrackingNumber): List<DetectionResult> =
        providers
            .map { it.detect(trackingNumber) }
            .filter { it.confidence != DetectionConfidence.NONE }
            // HIGH is ordinal 0, so ascending ordinal = strongest match first.
            // Ties keep registry order (registration order = integration priority).
            .sortedBy { it.confidence.ordinal }
}
