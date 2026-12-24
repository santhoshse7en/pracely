package com.pracely.domain.copy

import com.pracely.domain.model.CanonicalStatus

enum class ScanChipTone {
    FACILITY,
    TRANSIT,
    OUT_FOR_DELIVERY,
    ATTEMPT,
    PROBLEM,
    DELIVERED,
    PICKED_UP,
    ADDRESS,
}

data class ScanStatusChip(
    val label: String,
    val tone: ScanChipTone,
    val emoji: String,
)

object ScanStatusChipCopy {

    @Suppress("CyclomaticComplexMethod", "LongMethod") // Ordered keyword → chip table; first match wins.
    fun forEvent(status: CanonicalStatus, description: String): ScanStatusChip? {
        val lower = description.lowercase()
        return when {
            isAddressChange(lower) -> ScanStatusChip(
                label = "Address updated",
                tone = ScanChipTone.ADDRESS,
                emoji = "📍",
            )

            status == CanonicalStatus.FAILED ||
                status == CanonicalStatus.EXCEPTION ||
                status == CanonicalStatus.LOST ||
                status == CanonicalStatus.DELAYED ||
                "wrong pincode" in lower ||
                "incorrect address" in lower ||
                "address incomplete" in lower ||
                "exception" in lower ||
                "failed" in lower ||
                "undelivered" in lower -> ScanStatusChip(
                label = "Problem",
                tone = ScanChipTone.PROBLEM,
                emoji = "❌",
            )

            status == CanonicalStatus.DELIVERED ||
                "delivered" in lower -> ScanStatusChip(
                label = "Delivered",
                tone = ScanChipTone.DELIVERED,
                emoji = "🏠",
            )

            status == CanonicalStatus.OUT_FOR_DELIVERY ||
                "out for delivery" in lower -> ScanStatusChip(
                label = "Out for delivery",
                tone = ScanChipTone.OUT_FOR_DELIVERY,
                emoji = "🚚",
            )

            status == CanonicalStatus.ATTEMPT_MISSED ||
                status == CanonicalStatus.RESCHEDULED ||
                "missed" in lower ||
                "attempt" in lower ||
                "reschedul" in lower ||
                "consignee not available" in lower -> ScanStatusChip(
                label = "Delivery attempt",
                tone = ScanChipTone.ATTEMPT,
                emoji = "⚠",
            )

            status == CanonicalStatus.PICKED_UP ||
                "picked up" in lower ||
                "pickup" in lower -> ScanStatusChip(
                label = "Picked up",
                tone = ScanChipTone.PICKED_UP,
                emoji = "📦",
            )

            status == CanonicalStatus.IN_TRANSIT ||
                status == CanonicalStatus.REROUTED ||
                "further connected" in lower ||
                "dispatched" in lower ||
                "forwarded" in lower ||
                "in transit" in lower -> ScanStatusChip(
                label = "In transit",
                tone = ScanChipTone.TRANSIT,
                emoji = "✈",
            )

            status == CanonicalStatus.AT_HUB ||
                "arrived" in lower ||
                "reached" in lower ||
                "received" in lower ||
                "connected" in lower -> ScanStatusChip(
                label = "Facility reached",
                tone = ScanChipTone.FACILITY,
                emoji = "🟢",
            )

            else -> null
        }
    }

    private fun isAddressChange(lower: String): Boolean =
        ("shifted" in lower && "address" in lower) ||
            "address changed" in lower ||
            "address change" in lower ||
            ("c'nee" in lower && "shift" in lower) ||
            ("consignee" in lower && "shift" in lower)
}
