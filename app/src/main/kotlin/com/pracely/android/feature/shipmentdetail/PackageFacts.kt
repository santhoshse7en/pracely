package com.pracely.android.feature.shipmentdetail

import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyPathBuilder
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.canUnmarkDelivered

private const val MARK_DELIVERED_AFTER_MS = 48L * 60 * 60 * 1000
internal const val ERROR_UNSUPPORTED = "unsupported"

/** The courier answered, but has nothing for this number. */
internal const val ERROR_NOT_FOUND = "not_found"

/** Everything the package screen shows, worked out once per change. */
internal data class PackageFacts(
    val shipment: Shipment,
    val eventsChronological: List<TrackingEvent>,
    val courierName: String,
    val websiteUrl: String?,
    /** This courier's updates can't be read in the app. */
    val websiteOnly: Boolean,
    val canUnmarkDelivered: Boolean,
    /** The replacement number, when the courier issued one. */
    val newNumber: String?,
    val redirectPhase: RedirectHandoffPhase,
) {
    val eventsNewestFirst: List<TrackingEvent> = eventsChronological.asReversed()
    val onlyOnWebsite: Boolean = websiteOnly && eventsChronological.isEmpty()

    /** Ekart's page comes up blank for a number its lookup doesn't know, so it isn't offered then. */
    val websiteHasNothing: Boolean =
        shipment.courierId == CourierId.Ekart && shipment.lastErrorCode == ERROR_NOT_FOUND

    /** Between two numbers, the old journey would be misleading. */
    val isSwitchingNumber: Boolean = redirectPhase != RedirectHandoffPhase.None

    val path: JourneyPath = JourneyPathBuilder.build(
        locationsChronological = eventsChronological.mapNotNull { it.location },
        status = shipment.status,
    )

    companion object {
        fun of(
            detail: ShipmentDetail,
            uiState: DetailUiState,
            courierName: String,
            websiteUrl: String?,
            websiteOnly: Boolean,
        ): PackageFacts {
            val successor = detail.shipment.successorTrackingNumber?.value
            val switching = uiState.redirectPhase != RedirectHandoffPhase.None
            return PackageFacts(
                shipment = detail.shipment,
                eventsChronological = detail.events,
                courierName = courierName,
                websiteUrl = websiteUrl,
                websiteOnly = websiteOnly,
                canUnmarkDelivered = detail.canUnmarkDelivered(),
                newNumber = successor ?: uiState.redirectTrackingNumber.takeIf { switching },
                redirectPhase = uiState.redirectPhase,
            )
        }
    }
}

/** Offered at the door, or when the courier can't or doesn't say it. Until then its own update is better. */
internal fun shouldOfferMarkDelivered(
    shipment: Shipment,
    websiteOnly: Boolean,
    now: Long = System.currentTimeMillis(),
): Boolean {
    val last = shipment.lastRefreshedAtEpochMillis
    return when {
        shipment.status.isTerminal || shipment.manualDelivered -> false
        shipment.status == CanonicalStatus.OUT_FOR_DELIVERY -> true
        websiteOnly || shipment.lastErrorCode == ERROR_UNSUPPORTED || last == null -> true
        else -> now - last >= MARK_DELIVERED_AFTER_MS
    }
}
