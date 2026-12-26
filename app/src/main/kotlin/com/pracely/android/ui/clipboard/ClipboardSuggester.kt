package com.pracely.android.ui.clipboard

import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.extraction.ShipmentCandidate
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import javax.inject.Inject

/** Copied text worth offering to track. [label] never contains the number itself. */
data class ClipboardSuggestion(
    val text: String,
    val label: String,
    val trackingNumber: TrackingNumber,
    /** Only when we are certain, so it can be tracked without asking anything else. */
    val courierId: CourierId? = null,
    val title: String? = null,
    val merchantId: MerchantId? = null,
    val orderId: String? = null,
    val promisedArrivalEpochMillis: Long? = null,
)

/** Decides whether copied text is worth a suggestion. Works on the device only. */
class ClipboardSuggester @Inject constructor(
    private val extractor: ShipmentExtractor,
    private val courierRegistry: CourierRegistry,
) {

    /** For Add: the user came to enter a number, so anything shaped like one is offered. */
    fun suggest(copied: String): ClipboardSuggestion? {
        val text = copied.trim()
        val candidate = extractor.extract(text)
        val number = candidate.trackingNumber.takeIf { text.length > SHORT_TEXT_LENGTH }
            ?: text.takeIf { it.matches(TRACKING_LIKE) }?.let(TrackingNumber::of)
            ?: return null
        return suggestion(text, candidate, number)
    }

    /**
     * For Home: nobody asked, so only a number we are sure about or a real delivery message
     * counts. Passwords, codes and phone numbers must never look like a package, and a number
     * that could be a government ID needs a delivery message around it.
     *
     * "Today" in the message counts from when it was copied.
     */
    fun suggestUnprompted(
        copied: String,
        copiedAtEpochMillis: Long = System.currentTimeMillis(),
    ): ClipboardSuggestion? {
        val text = copied.trim()
        val candidate = extractor.extract(text, copiedAtEpochMillis)
        val number = candidate.trackingNumber ?: return null
        val isDeliveryMessage = candidate.merchant != null || candidate.statusHint != null
        val isCertain = candidate.courierConfidence == DetectionConfidence.HIGH &&
            !AadhaarNumber.matches(number.value)
        val isPhoneNumber = number.value.matches(INDIAN_MOBILE)
        if (isPhoneNumber || (!isCertain && !isDeliveryMessage)) return null
        return suggestion(text, candidate, number)
    }

    private fun suggestion(text: String, candidate: ShipmentCandidate, number: TrackingNumber) = ClipboardSuggestion(
        text = text,
        label = label(text, candidate),
        trackingNumber = number,
        courierId = candidate.courierId.takeIf { candidate.courierConfidence == DetectionConfidence.HIGH },
        title = candidate.suggestedTitle,
        merchantId = candidate.merchant?.id,
        orderId = candidate.orderId,
        promisedArrivalEpochMillis = candidate.promisedArrivalEpochMillis,
    )

    /** Names the shop or courier when known, so the offer reads as intentional. */
    private fun label(text: String, candidate: ShipmentCandidate): String {
        candidate.merchant?.let { return "Found ${it.displayName} delivery" }
        candidate.courierId
            ?.takeIf { candidate.courierConfidence == DetectionConfidence.HIGH }
            ?.let { return "Found ${courierName(it)} tracking number" }
        val best = courierRegistry.detect(TrackingNumber(text)).firstOrNull()
        return when {
            best?.confidence == DetectionConfidence.HIGH ->
                "Found ${courierName(best.courierId)} tracking number"
            text.matches(TRACKING_LIKE) -> "Found tracking number in clipboard"
            else -> "Tracking details found in clipboard"
        }
    }

    private fun courierName(id: CourierId): String = courierRegistry.find(id)?.displayName ?: id.value

    private companion object {
        const val SHORT_TEXT_LENGTH = 20
        val TRACKING_LIKE = Regex("^[A-Za-z0-9]{8,25}$")

        /** With or without a leading 0, 91 or 0091. Couriers accept these shapes too. */
        val INDIAN_MOBILE = Regex("^(?:0|(?:00)?91)?[6-9]\\d{9}$")
    }
}
