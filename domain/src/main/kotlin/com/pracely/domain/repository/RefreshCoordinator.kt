package com.pracely.domain.repository

import com.pracely.domain.model.ShipmentId
import com.pracely.domain.result.RefreshOutcome

/**
 * Owns per-shipment locks, courier calls, retry, rate limiting, and transactional upserts.
 *
 * Freshness contract: callers declare how fresh is "fresh enough" via [refreshShipment]'s
 * `minFreshnessMillis`. If the shipment was refreshed (or attempted) more recently than that
 * window, the coordinator returns [RefreshOutcome.Skipped] without touching the network.
 * Pass [FORCE] for user-initiated refreshes that must always hit the courier.
 */
interface RefreshCoordinator {
    suspend fun refreshShipment(
        id: ShipmentId,
        minFreshnessMillis: Long = FORCE,
    ): RefreshOutcome

    suspend fun refreshActiveShipments(
        minFreshnessMillis: Long = BACKGROUND_MIN_INTERVAL_MS,
    ): List<Pair<ShipmentId, RefreshOutcome>>

    companion object {
        /** Always hit the network (explicit user action). */
        const val FORCE = 0L

        /** Opening a detail screen only refreshes if data is older than this (FEATURE_SPEC stale TTL). */
        const val DETAIL_STALE_TTL_MS = 6L * 60 * 60 * 1000

        /** Background batch refresh never re-fetches a shipment touched within this window. */
        const val BACKGROUND_MIN_INTERVAL_MS = 10L * 60 * 1000

        /** Manual "refresh all" throttle so pull-to-refresh can't hammer couriers. */
        const val MANUAL_ALL_MIN_INTERVAL_MS = 60L * 1000
    }
}
