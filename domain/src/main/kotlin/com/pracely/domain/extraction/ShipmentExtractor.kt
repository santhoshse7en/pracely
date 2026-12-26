package com.pracely.domain.extraction

import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.intelligence.PackageIntelligence
import com.pracely.domain.merchant.Merchant
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import java.time.ZoneId

/**
 * Universal input → [ShipmentCandidate] pipeline. Clipboard pastes, shared SMS,
 * courier URLs, and bare tracking numbers all flow through this single engine.
 *
 * Order of evidence (strongest first):
 * 1. Known courier tracking URLs (the URL itself names the courier).
 * 2. Labeled identifiers ("AWB: …", "tracking id …", "consignment …").
 * 3. Courier-detected bare tokens (registry heuristics over candidate tokens).
 *
 * Pure Kotlin, entirely on-device — source text never leaves the process.
 */
@Suppress("TooManyFunctions") // Extractor owns every evidence path in one place.
class ShipmentExtractor(
    private val courierRegistry: CourierRegistry,
) {

    /** [nowEpochMillis] and [zone] give "today" in the message its date. */
    fun extract(
        rawText: String,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): ShipmentCandidate {
        val text = rawText.trim()
        if (text.isBlank()) return ShipmentCandidate.EMPTY

        val merchant = MerchantRegistry.detect(text)
        val orderId = extractOrderId(text)
        val statusHint = extractStatusHint(text)

        val tracking = (
            extractFromUrl(text)
                ?: extractLabeledTracking(text)
                ?: extractByCourierDetection(text)
            ).let { applyMerchantCourierHint(it, merchant) }
            .let { applyCourierNameHint(it, text) }

        return ShipmentCandidate(
            trackingNumber = tracking?.number,
            courierId = tracking?.courierId,
            courierConfidence = tracking?.confidence ?: DetectionConfidence.NONE,
            merchant = merchant,
            orderId = orderId?.takeIf { it != tracking?.number?.value },
            suggestedTitle = suggestTitle(text, merchant),
            statusHint = statusHint,
            promisedArrivalEpochMillis = PromisedArrival.find(text, nowEpochMillis, zone),
        )
    }

    private data class TrackingHit(
        val number: TrackingNumber,
        val courierId: com.pracely.domain.model.CourierId?,
        val confidence: DetectionConfidence,
    )

    /** Known courier tracking pages carry the AWB in path or query. */
    private fun extractFromUrl(text: String): TrackingHit? {
        for (match in URL_PATTERN.findAll(text)) {
            val url = match.value
            for ((pattern, courierKey) in COURIER_URL_PATTERNS) {
                val awb = pattern.find(url)?.groupValues?.get(1) ?: continue
                return urlHit(awb, courierKey)
            }
        }
        return null
    }

    private fun urlHit(awb: String, courierKey: String): TrackingHit {
        val courier = courierRegistry.all().firstOrNull { it.id.value == courierKey }
        val carrier = resolveToken(awb)
            ?.takeIf { courier?.id == BOOKING_SERVICE && it.confidence == DetectionConfidence.HIGH }
        return carrier ?: TrackingHit(
            number = TrackingNumber(awb),
            courierId = courier?.id,
            confidence = if (courier != null) DetectionConfidence.HIGH else DetectionConfidence.MEDIUM,
        )
    }

    /** "AWB: 100000000000001", "Tracking ID FMPC…", "consignment no D1000000001". */
    private fun extractLabeledTracking(text: String): TrackingHit? {
        val token = LABELED_TRACKING.find(text)?.groupValues?.get(2) ?: return null
        return resolveToken(token)
    }

    /** No labels: run courier heuristics over every plausible token, best match wins. */
    private fun extractByCourierDetection(text: String): TrackingHit? =
        CANDIDATE_TOKEN.findAll(text)
            .map { it.value }
            // Real tracking numbers are digit-heavy; prose words never are.
            .filter { token -> token.count(Char::isDigit) >= MIN_TRACKING_DIGITS }
            .filterNot { it.matches(PURE_SHORT_NUMBER) }
            .mapNotNull { token ->
                val hit = resolveToken(token) ?: return@mapNotNull null
                if (hit.courierId == null) null else hit
            }
            .minByOrNull { it.confidence.ordinal } // HIGH has the lowest ordinal.

    /**
     * Merchant intelligence tie-break: when courier detection is ambiguous
     * (below HIGH), prefer a candidate courier this merchant typically ships
     * with. A HIGH-confidence detection is never overridden.
     */
    private fun applyMerchantCourierHint(hit: TrackingHit?, merchant: Merchant?): TrackingHit? {
        if (hit == null || merchant == null || merchant.typicalCouriers.isEmpty()) return hit
        if (hit.confidence == DetectionConfidence.HIGH) return hit
        val typical = courierRegistry.detect(hit.number)
            .firstOrNull { it.courierId in merchant.typicalCouriers }
            ?: return hit
        return hit.copy(courierId = typical.courierId, confidence = typical.confidence)
    }

    /**
     * SMS/share text often names the courier ("XpressBees", "XB Rider"). Prefer that
     * over a competing numeric heuristic when the named courier can claim the AWB.
     */
    @Suppress("ReturnCount") // Guard clauses keep the original hit by design.
    private fun applyCourierNameHint(hit: TrackingHit?, text: String): TrackingHit? {
        if (hit == null) return null
        val namedId = detectCourierNameInText(text) ?: return hit
        if (namedId == BOOKING_SERVICE && hit.confidence == DetectionConfidence.HIGH) return hit
        if (hit.courierId == namedId && hit.confidence == DetectionConfidence.HIGH) return hit
        val named = courierRegistry.find(namedId)?.detect(hit.number) ?: return hit
        if (named.confidence == DetectionConfidence.NONE) {
            // Still trust the named courier for website-fallback providers when SMS
            // explicitly says so (e.g. Meesho XB rider SMS with a new AWB series).
            return hit.copy(courierId = namedId, confidence = DetectionConfidence.HIGH)
        }
        if (hit.confidence == DetectionConfidence.HIGH &&
            hit.courierId != namedId &&
            named.confidence != DetectionConfidence.HIGH
        ) {
            return hit
        }
        // The message names it and the number fits: as certain as detection gets.
        return hit.copy(courierId = namedId, confidence = DetectionConfidence.HIGH)
    }

    private fun detectCourierNameInText(text: String): com.pracely.domain.model.CourierId? {
        val lower = text.lowercase()
        val ranked = courierRegistry.all()
            .mapNotNull { provider ->
                val keys = courierNameKeys(provider.id, provider.displayName)
                val index = keys.mapNotNull { key -> wholeName(key).find(lower)?.range?.first }
                    .minOrNull() ?: return@mapNotNull null
                index to provider.id
            }
            // The courier carrying the parcel beats the service it was booked through.
            .minWithOrNull(compareBy({ it.second == BOOKING_SERVICE }, { it.first }))
        return ranked?.second
    }

    /**
     * "gati" must not match inside "navigation", nor "st courier" inside "first courier".
     * Website names such as "ekartlogistics.com" still count.
     */
    private fun wholeName(key: String): Regex =
        Regex("""(?<!\p{L})${Regex.escape(key)}(?:logistics)?(?!\p{L})""")

    private fun courierNameKeys(
        id: com.pracely.domain.model.CourierId,
        displayName: String,
    ): List<String> = buildList {
        add(displayName.lowercase())
        add(id.value.lowercase())
        when (id) {
            com.pracely.domain.model.CourierId.Xpressbees -> {
                add("xpressbees")
                add("xpress bees")
                add("xb rider")
            }
            com.pracely.domain.model.CourierId.BlueDart -> add("blue dart")
            com.pracely.domain.model.CourierId.IndiaPost -> {
                add("india post")
                add("indiapost")
            }
            com.pracely.domain.model.CourierId.Valmo -> add("valmo")
            com.pracely.domain.model.CourierId.Trackon -> add("trackon")
            com.pracely.domain.model.CourierId.Gati -> {
                add("gati")
                add("allcargo gati")
            }
            com.pracely.domain.model.CourierId.Allcargo -> {
                add("allcargo")
                add("all cargo")
            }
            com.pracely.domain.model.CourierId.ShreeMaruti -> {
                add("shree maruti")
                add("shreemaruti")
                add("smile")
            }
            com.pracely.domain.model.CourierId.StCourier -> {
                add("st courier")
                add("stcourier")
                add("st couriers")
            }
            else -> Unit
        }
    }

    private fun resolveToken(rawToken: String): TrackingHit? {
        val token = rawToken.trim().trimEnd('.', ',', ')', ':', ';')
        if (token.length < MIN_TRACKING_LENGTH) return null
        val best = courierRegistry.detect(TrackingNumber(token)).firstOrNull()
        return TrackingHit(
            number = TrackingNumber(token),
            courierId = best?.courierId,
            confidence = best?.confidence ?: DetectionConfidence.NONE,
        )
    }

    private fun extractOrderId(text: String): String? =
        ORDER_ID.find(text)?.groupValues?.get(2)?.trimEnd('.', ',')

    @Suppress("CyclomaticComplexMethod") // Ordered keyword table — first match wins.
    private fun extractStatusHint(text: String): CanonicalStatus? {
        val s = text.lowercase()
        return when {
            s.contains("out for delivery") ||
                s.contains("waiting at your address") ||
                (s.contains("rider") && s.contains("deliver")) -> CanonicalStatus.OUT_FOR_DELIVERY
            s.contains("delivered") && !s.contains("will be delivered") &&
                !s.contains("be delivered") -> CanonicalStatus.DELIVERED
            s.contains("shipped") || s.contains("dispatched") || s.contains("on the way") ||
                s.contains("in transit") -> CanonicalStatus.IN_TRANSIT
            s.contains("picked up") -> CanonicalStatus.PICKED_UP
            s.contains("order confirmed") || s.contains("order placed") ||
                s.contains("has been packed") -> CanonicalStatus.CREATED
            else -> null
        }
    }

    /**
     * Prefer a real product name from SMS ("your Nike Air Max is…", quoted titles)
     * over the generic "Nykaa order" fallback. Package intelligence renames
     * facility jargon (Card Processing Center → Credit Card) automatically. Null when the message names
     * nothing: "Your package" would only have to be deleted.
     */
    private fun suggestTitle(text: String, merchant: Merchant?): String? {
        val product = extractProductName(text)
        val candidate = when {
            product != null && merchant != null -> "${merchant.displayName} · $product"
            product != null -> product
            merchant != null -> "${merchant.displayName} order"
            else -> null
        }
        return PackageIntelligence.displayTitle(
            title = candidate,
            merchantId = merchant?.id,
            notes = text,
        ).takeUnless(PackageIntelligence::looksLikeGenericPlaceholder)
    }

    private fun extractProductName(text: String): String? {
        val quoted = QUOTED_PRODUCT.findAll(text)
            .map { it.groupValues[1].trim() }
            .firstOrNull { isPlausibleProduct(it) }
        if (quoted != null) return tidyProduct(quoted)

        val yourProduct = YOUR_PRODUCT.find(text)?.groupValues?.get(1)?.trim()
        if (yourProduct != null && isPlausibleProduct(yourProduct)) {
            return tidyProduct(yourProduct)
        }

        val ordered = ORDERED_PRODUCT.find(text)?.groupValues?.get(1)?.trim()
        if (ordered != null && isPlausibleProduct(ordered)) {
            return tidyProduct(ordered)
        }
        return null
    }

    private fun isPlausibleProduct(value: String): Boolean {
        val cleaned = value.trim()
        val lower = cleaned.lowercase()
        return cleaned.length in 3..55 &&
            lower !in GENERIC_PRODUCT_WORDS &&
            !lower.startsWith("order ") &&
            cleaned.count(Char::isDigit) <= cleaned.length / 2 &&
            !lower.contains("out for delivery") &&
            !lower.contains("tracking") &&
            cleaned.any { it.isLetter() }
    }

    private fun tidyProduct(value: String): String =
        value.trim().replace(Regex("""\s+"""), " ").replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }

    companion object {
        /**
         * Zopoxo books parcels with other couriers and keeps their numbers, so a number that
         * clearly belongs to a courier is tracked there. Zopoxo is only the fallback.
         */
        private val BOOKING_SERVICE = com.pracely.domain.model.CourierId.Zopoxo

        private const val MIN_TRACKING_LENGTH = 8
        private const val MIN_TRACKING_DIGITS = 6

        private val GENERIC_PRODUCT_WORDS = setOf(
            "order", "package", "parcel", "shipment", "item", "product",
            "delivery", "consignment", "awb", "waybill",
        )

        private val QUOTED_PRODUCT = Regex(""""([^"]{3,55})"""")

        private val YOUR_PRODUCT = Regex(
            """your\s+([A-Za-z0-9][A-Za-z0-9 &/\-']{2,50}?)\s+(?:is|has|will|was|from)\b""",
            RegexOption.IGNORE_CASE,
        )

        private val ORDERED_PRODUCT = Regex(
            """(?:ordered|purchased)\s+(?:a\s+|an\s+|the\s+)?([A-Za-z0-9][A-Za-z0-9 &/\-']{2,50}?)""" +
                """(?:\s+from|\s*[.!,]|$)""",
            RegexOption.IGNORE_CASE,
        )

        private val URL_PATTERN = Regex("""https?://\S+""")

        /** URL shape → courier id; group 1 captures the AWB. */
        private val COURIER_URL_PATTERNS: List<Pair<Regex, String>> = listOf(
            Regex("""delhivery\.com/track(?:-v2)?(?:/package)?/([A-Za-z0-9]+)""") to "delhivery",
            Regex("""delhivery\.com/[^\s]*wbn=([A-Za-z0-9]+)""") to "delhivery",
            Regex("""ekartlogistics\.com/(?:track|shipmenttrack)/([A-Za-z0-9]+)""") to "ekart",
            Regex("""bluedart\.com/[^\s]*trackNo=([A-Za-z0-9]+)""") to "bluedart",
            Regex("""dtdc\.(?:com|in)/[^\s]*awb=([A-Za-z0-9]+)""") to "dtdc",
            Regex("""xpressbees\.com/[^\s]*awbNo=([A-Za-z0-9]+)""") to "xpressbees",
            Regex("""zopoxo\.com/[^\s]*awbnumber=([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE) to "zopoxo",
        )

        // The lookahead requires at least two digits so prose words after the
        // label ("tracking information") are never mistaken for identifiers.
        private val LABELED_TRACKING = Regex(
            """(?:AWB|waybill|tracking\s*(?:number|no|id|#)?|consignment\s*(?:number|no|id)?)""" +
                """\s*[:#\-]?\s*([("]?)((?=(?:[A-Za-z\-]*\d){2})[A-Za-z0-9]{8,20})""",
            RegexOption.IGNORE_CASE,
        )

        private val ORDER_ID = Regex(
            """order\s*(?:id|no|number|#)?\s*[:#\-]?\s*(["(]?)((?=[A-Za-z\-]*\d)[A-Za-z0-9\-]{4,25})""",
            RegexOption.IGNORE_CASE,
        )

        /** Alphanumeric tokens that could be tracking numbers. */
        private val CANDIDATE_TOKEN = Regex("""\b[A-Za-z0-9]{8,20}\b""")

        /** 8–9 digit plain numbers are usually order ids / OTPs, not AWBs. */
        private val PURE_SHORT_NUMBER = Regex("""^\d{8,9}$""")
    }
}
