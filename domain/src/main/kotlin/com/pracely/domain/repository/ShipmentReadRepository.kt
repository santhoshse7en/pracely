package com.pracely.domain.repository

import androidx.paging.PagingData
import com.pracely.domain.insights.DeliveryInsights
import com.pracely.domain.insights.InsightShipmentInput
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import kotlinx.coroutines.flow.Flow

/**
 * Read path — UI collects Flows from local SSOT only.
 */
@Suppress("TooManyFunctions") // Read surface mirrors every query the UI needs.
interface ShipmentReadRepository {
    fun observePagedShipments(
        query: ShipmentListQuery,
    ): Flow<PagingData<Shipment>>

    /** Every shipment, archived ones included. */
    fun observeAllShipments(): Flow<List<Shipment>>

    fun observeShipment(id: ShipmentId): Flow<Shipment?>

    fun observeShipmentDetail(id: ShipmentId): Flow<ShipmentDetail?>

    suspend fun getShipment(id: ShipmentId): Shipment?

    suspend fun findByTrackingNumber(
        trackingNumber: TrackingNumber,
        courierId: CourierId?,
    ): Shipment?

    /** Live badge counts for the home screen. */
    fun observeCounts(): Flow<ShipmentCounts>

    /**
     * Shipments per shopping category (merchant enrichment). Drives the home
     * category chips, which only appear once the user has enough variety.
     */
    fun observeCategoryCounts(): Flow<Map<ShoppingCategory, Int>>

    /**
     * Live delivery insights over local history (delivery times, couriers, journey highlights).
     * Recomputes whenever the shipments table changes.
     */
    fun observeDeliveryInsights(): Flow<DeliveryInsights>

    suspend fun listInsightShipments(): List<InsightShipmentInput>

    /** When a courier last answered for any shipment; null until the first successful refresh. */
    fun observeLastRefreshedAt(): Flow<Long?>

    /** Full local history for backup/export. */
    suspend fun listAllShipmentDetails(): List<ShipmentDetail>
}

data class ShipmentCounts(
    val active: Int = 0,
    val completed: Int = 0,
    val favorites: Int = 0,
    val archived: Int = 0,
    /** Active shipments whose courier ETA falls within today (device timezone). */
    val arrivingToday: Int = 0,
    /** Active shipments travelling back to the sender. */
    val returning: Int = 0,
)

data class ShipmentListQuery(
    val filter: ShipmentFilter = ShipmentFilter.ACTIVE,
    val searchQuery: String? = null,
)

enum class ShipmentFilter {
    ACTIVE,
    COMPLETED,
    FAVORITES,
    ARCHIVED,
    ALL,
}
