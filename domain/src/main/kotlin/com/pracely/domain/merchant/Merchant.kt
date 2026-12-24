package com.pracely.domain.merchant

import com.pracely.domain.model.CourierId

/**
 * A shopping destination users buy from (Nykaa, AJIO, Amazon…). Merchants give
 * shipments identity: people remember "my Nykaa order", not an AWB. The courier
 * is a logistics detail — merchant-first, courier-second.
 */
data class Merchant(
    val id: MerchantId,
    val displayName: String,
    /** Visual identity until real logos land; safe to render anywhere. */
    val emoji: String,
    val category: ShoppingCategory,
    /** Lowercase tokens matched against free text (SMS bodies, sender names). */
    val keywords: List<String>,
    /** Brand accent color (ARGB) for avatars and cards; null falls back to status color. */
    val brandColorArgb: Long? = null,
    /** Merchant storefront, for a future "open store" action. */
    val website: String? = null,
    /**
     * Couriers this merchant commonly ships with. Used to break ties when a
     * tracking number is ambiguous across carriers — never to override a
     * HIGH-confidence detection.
     */
    val typicalCouriers: List<CourierId> = emptyList(),
)

@JvmInline
value class MerchantId(val value: String)

/**
 * Shopping-first categories (what the user bought), not logistics categories
 * (who carries it). Drives grouping, colors, and future dashboard sections.
 */
enum class ShoppingCategory {
    BEAUTY,
    FASHION,
    ELECTRONICS,
    GROCERIES,
    FOOD,
    MEDICINES,
    FURNITURE,
    BABY,
    BOOKS,
    GENERAL,
}

fun ShoppingCategory.displayLabel(): String = when (this) {
    ShoppingCategory.BEAUTY -> "Beauty"
    ShoppingCategory.FASHION -> "Fashion"
    ShoppingCategory.ELECTRONICS -> "Electronics"
    ShoppingCategory.GROCERIES -> "Groceries"
    ShoppingCategory.FOOD -> "Food"
    ShoppingCategory.MEDICINES -> "Medicines"
    ShoppingCategory.FURNITURE -> "Furniture"
    ShoppingCategory.BABY -> "Baby"
    ShoppingCategory.BOOKS -> "Books"
    ShoppingCategory.GENERAL -> "Shopping"
}

fun ShoppingCategory.emoji(): String = when (this) {
    ShoppingCategory.BEAUTY -> "💄"
    ShoppingCategory.FASHION -> "👗"
    ShoppingCategory.ELECTRONICS -> "🎧"
    ShoppingCategory.GROCERIES -> "🛒"
    ShoppingCategory.FOOD -> "🍔"
    ShoppingCategory.MEDICINES -> "💊"
    ShoppingCategory.FURNITURE -> "🛋️"
    ShoppingCategory.BABY -> "🍼"
    ShoppingCategory.BOOKS -> "📚"
    ShoppingCategory.GENERAL -> "🛍️"
}
