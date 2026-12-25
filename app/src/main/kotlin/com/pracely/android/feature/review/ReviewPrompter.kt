package com.pracely.android.feature.review

import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.Shipment
import com.pracely.domain.repository.ShipmentReadRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decides when to ask for a Play Store rating: back on Home, after viewing a package that
 * just arrived, once Pracely has tracked a few deliveries. Never asks for an opinion first
 * and has no button, because Google's in-app review rules forbid both.
 */
@Singleton
class ReviewPrompter @Inject constructor(
    private val readRepository: ShipmentReadRepository,
    private val preferences: UserPreferencesRepository,
) {
    private var lastViewed: Shipment? = null

    fun onShipmentViewed(shipment: Shipment) {
        lastViewed = shipment
    }

    /** True when a prompt is due. Each viewed package gets one attempt. */
    suspend fun consumeDuePrompt(now: Long = System.currentTimeMillis()): Boolean {
        val viewed = lastViewed ?: return false
        lastViewed = null
        val lastPromptAt = preferences.lastReviewPromptAt()
        return viewed.arrivedRecently(now) &&
            (lastPromptAt == null || now - lastPromptAt >= PROMPT_INTERVAL_MS) &&
            trackedDeliveries() >= MIN_DELIVERIES
    }

    suspend fun onPromptLaunched(now: Long = System.currentTimeMillis()) {
        preferences.setLastReviewPromptAt(now)
    }

    private fun Shipment.arrivedRecently(now: Long): Boolean {
        val deliveredAt = deliveredAtEpochMillis ?: return false
        return status == CanonicalStatus.DELIVERED &&
            !manualDelivered &&
            now - deliveredAt <= RECENT_DELIVERY_MS
    }

    private suspend fun trackedDeliveries(): Int = readRepository.listInsightShipments()
        .count { it.status == CanonicalStatus.DELIVERED && !it.manualDelivered }

    private companion object {
        const val MIN_DELIVERIES = 2
        val RECENT_DELIVERY_MS = TimeUnit.DAYS.toMillis(7)
        val PROMPT_INTERVAL_MS = TimeUnit.DAYS.toMillis(120)
    }
}
