package com.pracely.domain.intelligence

import com.pracely.domain.merchant.Merchant
import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.merchant.ShoppingCategory

/**
 * Infers what the package *is* from courier jargon, merchant, and scraps of text —
 * so nobody has to manually name "Card Processing Center" as a credit card.
 *
 * Feels magical. Stays honest: only patterns we can see in the text.
 */
enum class PackageKind {
    CREDIT_CARD,
    SHOES,
    LAPTOP,
    PHONE,
    AMAZON_ORDER,
    APPLE_DELIVERY,
    GOVERNMENT_DOCUMENT,
    SHOPPING,
    ELECTRONICS,
    BEAUTY,
    FASHION,
    BOOKS,
    FOOD,
    PHARMACY,
    GENERIC,
}

data class PackageIdentity(
    val kind: PackageKind,
    val emoji: String,
    /** Human label shown as the package title when none was set. */
    val label: String,
)

@Suppress("TooManyFunctions") // One small detector per package kind.
object PackageIntelligence {

    @Suppress("LongParameterList") // One optional parameter per evidence source.
    fun infer(
        title: String?,
        merchantId: MerchantId?,
        notes: String? = null,
        location: String? = null,
        orderId: String? = null,
        courierDisplayName: String? = null,
    ): PackageIdentity {
        val blob = listOfNotNull(title, notes, location, orderId)
            .joinToString(" ")
            .lowercase()
        val merchant = merchantId?.let(MerchantRegistry::find)
            ?: MerchantRegistry.detect(blob)?.let { MerchantRegistry.find(it.id) }

        return detectGovernment(blob)
            ?: detectCreditCard(blob)
            ?: detectApple(blob, merchant?.id?.value)
            // Product keywords beat marketplace defaults ("Running shoes" from Amazon → shoes).
            ?: detectProduct(blob)
            ?: detectAmazon(blob, merchant?.id?.value)
            ?: merchant?.let(::merchantIdentity)
            ?: genericIdentity(courierDisplayName)
    }

    private fun merchantIdentity(merchant: Merchant): PackageIdentity = PackageIdentity(
        kind = kindForCategory(merchant.category),
        emoji = merchantEmoji(merchant),
        label = merchantLabel(merchant),
    )

    private fun genericIdentity(courierDisplayName: String?): PackageIdentity {
        val courierLabel = courierDisplayName?.trim()?.takeIf { it.isNotEmpty() }
        return PackageIdentity(
            kind = PackageKind.GENERIC,
            emoji = "📦",
            label = courierLabel?.let { "$it Shipment" } ?: "Your package",
        )
    }

    /**
     * Prefer a user-chosen name; otherwise the inferred identity.
     * Facility jargon and blank placeholders ("Your package") never stick.
     */
    @Suppress("LongParameterList") // Mirrors infer().
    fun displayTitle(
        title: String?,
        merchantId: MerchantId?,
        notes: String? = null,
        location: String? = null,
        orderId: String? = null,
        courierDisplayName: String? = null,
    ): String {
        val trimmed = title?.trim()?.takeIf { it.isNotEmpty() }
        if (
            trimmed != null &&
            !looksLikeFacilityJargon(trimmed) &&
            !looksLikeGenericPlaceholder(trimmed)
        ) {
            return trimmed
        }
        return infer(title, merchantId, notes, location, orderId, courierDisplayName).label
    }

    fun emoji(
        title: String?,
        merchantId: MerchantId?,
        notes: String? = null,
        location: String? = null,
        orderId: String? = null,
    ): String = infer(title, merchantId, notes, location, orderId).emoji

    fun kind(
        title: String?,
        merchantId: MerchantId?,
        notes: String? = null,
        location: String? = null,
        orderId: String? = null,
    ): PackageKind = infer(title, merchantId, notes, location, orderId).kind

    fun looksLikeFacilityJargon(text: String): Boolean {
        val lower = text.lowercase().trim()
        return FACILITY_JARGON.any { it in lower } ||
            lower.matches(Regex("""^[\w\s]+ (hub|airport|warehouse|center|centre)$"""))
    }

    /** Stored titles from older builds that should be re-inferred. */
    fun looksLikeGenericPlaceholder(text: String): Boolean {
        val lower = text.lowercase().trim()
        return lower in GENERIC_PLACEHOLDERS
    }

    private fun detectProduct(blob: String): PackageIdentity? {
        when {
            PRODUCT_SHOES.containsMatchIn(blob) ->
                return PackageIdentity(PackageKind.SHOES, "👟", "Shoes")
            PRODUCT_LAPTOP.containsMatchIn(blob) ->
                return PackageIdentity(PackageKind.LAPTOP, "💻", "Laptop")
            PRODUCT_PHONE.containsMatchIn(blob) ->
                return PackageIdentity(PackageKind.PHONE, "📱", "Phone")
        }
        return null
    }

    private fun detectCreditCard(blob: String): PackageIdentity? {
        val bank = Regex(
            """\b(hdfc|sbi|icici|axis|amex|kotak|idfc|indusind|yes bank|pnb)\b""",
            RegexOption.IGNORE_CASE,
        ).find(blob)?.value?.trim()?.let { raw ->
            when (raw.lowercase()) {
                "yes bank" -> "Yes Bank"
                else -> raw.uppercase()
            }
        }
        val isCard = "card processing" in blob ||
            "credit card" in blob ||
            "debit card" in blob ||
            ("card" in blob && ("processing center" in blob || "processing centre" in blob)) ||
            bank != null
        if (!isCard) return null
        val type = if ("debit" in blob) "Debit Card" else "Credit Card"
        val label = if (bank != null) "$bank $type" else type
        return PackageIdentity(PackageKind.CREDIT_CARD, "💳", label)
    }

    @Suppress("CyclomaticComplexMethod") // Merchant → label table; complexity is nominal.
    private fun merchantLabel(merchant: Merchant): String = when (merchant.id.value) {
        "amazon" -> "Amazon Package"
        "flipkart" -> "Flipkart Delivery"
        "myntra" -> "Myntra Order"
        "apollo" -> "Apollo Pharmacy"
        "meesho" -> "Meesho Order"
        else -> when (merchant.category) {
            ShoppingCategory.MEDICINES -> merchant.displayName
            ShoppingCategory.FASHION -> "${merchant.displayName} Order"
            ShoppingCategory.ELECTRONICS -> "${merchant.displayName} Package"
            ShoppingCategory.GROCERIES -> "${merchant.displayName} Grocery"
            ShoppingCategory.FOOD -> "${merchant.displayName} Order"
            ShoppingCategory.BOOKS -> "${merchant.displayName} Books"
            ShoppingCategory.BEAUTY -> "${merchant.displayName} Order"
            else -> "${merchant.displayName} Order"
        }
    }

    private fun kindForCategory(category: ShoppingCategory): PackageKind = when (category) {
        ShoppingCategory.BEAUTY -> PackageKind.BEAUTY
        ShoppingCategory.FASHION -> PackageKind.FASHION
        ShoppingCategory.ELECTRONICS -> PackageKind.ELECTRONICS
        ShoppingCategory.FOOD, ShoppingCategory.GROCERIES -> PackageKind.FOOD
        ShoppingCategory.MEDICINES -> PackageKind.PHARMACY
        ShoppingCategory.BOOKS -> PackageKind.BOOKS
        ShoppingCategory.FURNITURE, ShoppingCategory.BABY, ShoppingCategory.GENERAL ->
            PackageKind.SHOPPING
    }

    private fun merchantEmoji(merchant: Merchant): String = when (merchant.id.value) {
        "amazon" -> "📱"
        "myntra" -> "👕"
        else -> merchant.emoji
    }

    private fun detectAmazon(blob: String, merchantKey: String?): PackageIdentity? {
        if (merchantKey == "amazon" || "amazon" in blob || "amzn" in blob) {
            return PackageIdentity(PackageKind.AMAZON_ORDER, "📱", "Amazon Package")
        }
        return null
    }

    private fun detectApple(blob: String, merchantKey: String?): PackageIdentity? {
        if (
            merchantKey == "apple" ||
            "apple store" in blob ||
            "apple.com" in blob ||
            Regex("""\b(iphone|ipad|airpods|apple watch)\b""").containsMatchIn(blob)
        ) {
            return PackageIdentity(PackageKind.APPLE_DELIVERY, "🍎", "Apple Delivery")
        }
        return null
    }

    private fun detectGovernment(blob: String): PackageIdentity? =
        when {
            "passport" in blob ->
                PackageIdentity(PackageKind.GOVERNMENT_DOCUMENT, "🪪", "Your passport")
            Regex("""\bpan(\s+card)?\b""").containsMatchIn(blob) ->
                PackageIdentity(PackageKind.GOVERNMENT_DOCUMENT, "🪪", "PAN Card")
            "aadhaar" in blob || "aadhar" in blob ->
                PackageIdentity(PackageKind.GOVERNMENT_DOCUMENT, "🪪", "Aadhaar Card")
            "driving licen" in blob || "driver's licen" in blob || "dl card" in blob ->
                PackageIdentity(PackageKind.GOVERNMENT_DOCUMENT, "🪪", "Driving Licence")
            "government" in blob && ("document" in blob || "id" in blob) ->
                PackageIdentity(PackageKind.GOVERNMENT_DOCUMENT, "🪪", "Government Document")
            else -> null
        }

    private val PRODUCT_SHOES = Regex(
        """\b(shoes?|sneakers?|footwear|sandals?|boots?|trainers?|loafers?)\b""",
    )
    private val PRODUCT_LAPTOP = Regex(
        """\b(laptops?|notebooks?|macbooks?)\b""",
    )
    private val PRODUCT_PHONE = Regex(
        """\b(phones?|mobiles?|smartphones?|iphones?)\b""",
    )

    private val FACILITY_JARGON = listOf(
        "card processing center",
        "card processing centre",
        "processing center",
        "processing centre",
        "sorting center",
        "sorting centre",
        "further connected",
        "gateway",
    )

    private val GENERIC_PLACEHOLDERS = setOf(
        "your package",
        "my package",
        "new delivery",
        "package",
        "shipment",
        "delivery",
    )
}
