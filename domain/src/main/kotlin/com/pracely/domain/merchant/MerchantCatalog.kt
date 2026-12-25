package com.pracely.domain.merchant

import com.pracely.domain.model.CourierId

/**
 * India's shopping ecosystem, as data. This file is definitions only — adding a
 * merchant never touches parsing logic ([MerchantRegistry] consumes the list).
 *
 * Field notes:
 * - `keywords` are lowercase aliases matched word-bounded against free text.
 *   Generic English words ("noise", "plum", "lifestyle") use branded variants
 *   to avoid false positives in prose.
 * - `brandColorArgb` is an approximation of the brand's primary color, used
 *   for avatar tinting only.
 * - `typicalCouriers` break detection ties for ambiguous tracking numbers;
 *   they never override a HIGH-confidence courier match.
 */
@Suppress("LargeClass", "LongMethod") // A catalog is intentionally one long list.
object MerchantCatalog {

    val all: List<Merchant> = buildList {
        // ── Beauty & Skincare ────────────────────────────────────────────────
        add(
            merchant("nykaa", "Nykaa", "💄", ShoppingCategory.BEAUTY, 0xFFFC2779, "https://www.nykaa.com")
                .keywords("nykaa")
                .ships(CourierId.Delhivery, CourierId.BlueDart, CourierId.Xpressbees),
        )
        add(
            merchant("purplle", "Purplle", "💜", ShoppingCategory.BEAUTY, 0xFF8E24AA, "https://www.purplle.com")
                .keywords("purplle")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("tira", "Tira", "✨", ShoppingCategory.BEAUTY, 0xFFB4143C, "https://www.tirabeauty.com")
                .keywords("tira beauty", "tirabeauty")
                .ships(CourierId.BlueDart, CourierId.Delhivery),
        )
        add(
            merchant("maccaron", "Maccaron", "🌷", ShoppingCategory.BEAUTY, 0xFFF472B6, "https://www.maccaron.in")
                .keywords("maccaron")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("kindlife", "Kindlife", "🌿", ShoppingCategory.BEAUTY, 0xFF16A34A, "https://www.kindlife.in")
                .keywords("kindlife")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("smytten", "Smytten", "🎁", ShoppingCategory.BEAUTY, 0xFF7C3AED, "https://smytten.com")
                .keywords("smytten")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("dermaco", "The Derma Co", "🧴", ShoppingCategory.BEAUTY, 0xFF0F766E, "https://thedermaco.com")
                .keywords("derma co", "thedermaco")
                .ships(CourierId.BlueDart),
        )
        add(
            merchant("minimalist", "Minimalist", "🧪", ShoppingCategory.BEAUTY, 0xFF334155, "https://beminimalist.co")
                .keywords("minimalist", "beminimalist")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("foxtale", "Foxtale", "🌸", ShoppingCategory.BEAUTY, 0xFFF97316, "https://foxtale.in")
                .keywords("foxtale")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("dotandkey", "Dot & Key", "☀️", ShoppingCategory.BEAUTY, 0xFFFACC15, "https://www.dotandkey.com")
                .keywords("dot & key", "dot and key", "dotandkey")
                .ships(CourierId.Xpressbees),
        )
        add(
            merchant("plum", "Plum", "🍃", ShoppingCategory.BEAUTY, 0xFF65A30D, "https://plumgoodness.com")
                .keywords("plum goodness", "plumgoodness")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("mamaearth", "Mamaearth", "🌱", ShoppingCategory.BEAUTY, 0xFF22C55E, "https://mamaearth.in")
                .keywords("mamaearth")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("mcaffeine", "MCaffeine", "☕", ShoppingCategory.BEAUTY, 0xFF78350F, "https://www.mcaffeine.com")
                .keywords("mcaffeine")
                .ships(CourierId.Delhivery),
        )

        // ── Fashion ──────────────────────────────────────────────────────────
        add(
            merchant("myntra", "Myntra", "👗", ShoppingCategory.FASHION, 0xFFFF3F6C, "https://www.myntra.com")
                .keywords("myntra")
                .ships(CourierId.Delhivery, CourierId.Ekart, CourierId.Xpressbees),
        )
        add(
            merchant("ajio", "AJIO", "👗", ShoppingCategory.FASHION, 0xFF2C4152, "https://www.ajio.com")
                .keywords("ajio")
                .ships(CourierId.Delhivery, CourierId.BlueDart),
        )
        add(
            merchant(
                "nykaafashion",
                "Nykaa Fashion",
                "👠",
                ShoppingCategory.FASHION,
                0xFFE80071,
                "https://www.nykaafashion.com",
            )
                .keywords("nykaa fashion", "nykaafashion")
                .ships(CourierId.Delhivery, CourierId.Ekart),
        )
        add(
            merchant("zara", "Zara", "🖤", ShoppingCategory.FASHION, 0xFF111111, "https://www.zara.com")
                .keywords("zara"),
        )
        add(
            merchant("hm", "H&M", "👕", ShoppingCategory.FASHION, 0xFFE50010, "https://www2.hm.com")
                .keywords("h&m", "hm.com"),
        )
        add(
            merchant(
                "lifestyle",
                "Lifestyle",
                "🛍️",
                ShoppingCategory.FASHION,
                0xFFE4002B,
                "https://www.lifestylestores.com",
            )
                .keywords("lifestyle stores", "lifestylestores"),
        )
        add(
            merchant("westside", "Westside", "👚", ShoppingCategory.FASHION, 0xFF7A0C2E, "https://www.westside.com")
                .keywords("westside"),
        )
        add(
            merchant("tatacliq", "Tata CLiQ", "🛍️", ShoppingCategory.FASHION, 0xFFE10098, "https://www.tatacliq.com")
                .keywords("tata cliq", "tatacliq"),
        )
        add(
            merchant("libas", "Libas", "🥻", ShoppingCategory.FASHION, 0xFFC2185B, "https://www.libas.in")
                .keywords("libas")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("biba", "Biba", "🥻", ShoppingCategory.FASHION, 0xFFC62828, "https://www.biba.in")
                .keywords("biba"),
        )
        add(
            merchant("bewakoof", "Bewakoof", "😎", ShoppingCategory.FASHION, 0xFFFDD835, "https://www.bewakoof.com")
                .keywords("bewakoof"),
        )
        add(
            merchant("snitch", "Snitch", "🕶️", ShoppingCategory.FASHION, 0xFF212121, "https://www.snitch.co.in")
                .keywords("snitch"),
        )

        // ── Electronics ──────────────────────────────────────────────────────
        add(
            merchant("amazon", "Amazon", "📦", ShoppingCategory.GENERAL, 0xFFFF9900, "https://www.amazon.in")
                .keywords("amazon", "amzn"),
        )
        add(
            merchant("flipkart", "Flipkart", "🛍️", ShoppingCategory.GENERAL, 0xFF2874F0, "https://www.flipkart.com")
                .keywords("flipkart", "fkrt")
                .ships(CourierId.Ekart),
        )
        add(
            merchant("croma", "Croma", "🔌", ShoppingCategory.ELECTRONICS, 0xFF12DAA8, "https://www.croma.com")
                .keywords("croma"),
        )
        add(
            merchant(
                "reliancedigital",
                "Reliance Digital",
                "🖥️",
                ShoppingCategory.ELECTRONICS,
                0xFFE42529,
                "https://www.reliancedigital.in",
            )
                .keywords("reliance digital", "reliancedigital"),
        )
        add(
            merchant("apple", "Apple", "📱", ShoppingCategory.ELECTRONICS, 0xFF555555, "https://www.apple.com/in")
                .keywords("apple store", "apple.com")
                .ships(CourierId.BlueDart),
        )
        add(
            merchant("samsung", "Samsung", "📱", ShoppingCategory.ELECTRONICS, 0xFF1428A0, "https://www.samsung.com/in")
                .keywords("samsung"),
        )
        add(
            merchant("boat", "boAt", "🎧", ShoppingCategory.ELECTRONICS, 0xFFE50914, "https://www.boat-lifestyle.com")
                .keywords("boat lifestyle", "boat-lifestyle", "imaginemarketing")
                .ships(CourierId.Delhivery),
        )
        add(
            merchant("noise", "Noise", "⌚", ShoppingCategory.ELECTRONICS, 0xFF0F172A, "https://www.gonoise.com")
                .keywords("gonoise", "noise smartwatch"),
        )
        add(
            merchant("oneplus", "OnePlus", "📱", ShoppingCategory.ELECTRONICS, 0xFFF5010C, "https://www.oneplus.in")
                .keywords("oneplus")
                .ships(CourierId.BlueDart),
        )
        add(
            merchant("mi", "Xiaomi", "📱", ShoppingCategory.ELECTRONICS, 0xFFFF6900, "https://www.mi.com/in")
                .keywords("xiaomi", "mi store", "mi.com"),
        )

        // ── Grocery & Quick Commerce ─────────────────────────────────────────
        add(
            merchant("blinkit", "Blinkit", "🛒", ShoppingCategory.GROCERIES, 0xFFF8CB46, "https://blinkit.com")
                .keywords("blinkit", "grofers"),
        )
        add(
            merchant("zepto", "Zepto", "🛒", ShoppingCategory.GROCERIES, 0xFF7C3AED, "https://www.zeptonow.com")
                .keywords("zepto"),
        )
        add(
            merchant(
                "bigbasket",
                "BigBasket",
                "🛒",
                ShoppingCategory.GROCERIES,
                0xFF84C225,
                "https://www.bigbasket.com",
            )
                .keywords("bigbasket", "big basket", "bb now", "bbnow"),
        )
        add(
            merchant(
                "instamart",
                "Swiggy Instamart",
                "🛒",
                ShoppingCategory.GROCERIES,
                0xFFFC8019,
                "https://www.swiggy.com/instamart",
            )
                .keywords("instamart", "swiggy instamart"),
        )
        add(
            merchant(
                "flipkartminutes",
                "Flipkart Minutes",
                "🛒",
                ShoppingCategory.GROCERIES,
                0xFF2874F0,
                "https://www.flipkart.com",
            )
                .keywords("flipkart minutes"),
        )

        // ── Pharmacy ─────────────────────────────────────────────────────────
        add(
            merchant("onemg", "Tata 1mg", "💊", ShoppingCategory.MEDICINES, 0xFFFF6F61, "https://www.1mg.com")
                .keywords("1mg", "tata 1mg"),
        )
        add(
            merchant(
                "apollo",
                "Apollo 24/7",
                "💊",
                ShoppingCategory.MEDICINES,
                0xFF16A6A0,
                "https://www.apollopharmacy.in",
            )
                .keywords("apollo pharmacy", "apollo 24"),
        )
        add(
            merchant("pharmeasy", "PharmEasy", "💊", ShoppingCategory.MEDICINES, 0xFF10847E, "https://pharmeasy.in")
                .keywords("pharmeasy"),
        )
        add(
            merchant("netmeds", "NetMeds", "💊", ShoppingCategory.MEDICINES, 0xFF23B7A9, "https://www.netmeds.com")
                .keywords("netmeds"),
        )

        // ── Food ─────────────────────────────────────────────────────────────
        add(
            merchant("swiggy", "Swiggy", "🍔", ShoppingCategory.FOOD, 0xFFFC8019, "https://www.swiggy.com")
                .keywords("swiggy"),
        )
        add(
            merchant("zomato", "Zomato", "🍕", ShoppingCategory.FOOD, 0xFFE23744, "https://www.zomato.com")
                .keywords("zomato"),
        )

        // ── Furniture ────────────────────────────────────────────────────────
        add(
            merchant("ikea", "IKEA", "🛋️", ShoppingCategory.FURNITURE, 0xFF0058A3, "https://www.ikea.com/in")
                .keywords("ikea"),
        )
        add(
            merchant(
                "pepperfry",
                "Pepperfry",
                "🪑",
                ShoppingCategory.FURNITURE,
                0xFFFB6A2A,
                "https://www.pepperfry.com",
            )
                .keywords("pepperfry"),
        )
        add(
            merchant(
                "urbanladder",
                "Urban Ladder",
                "🛋️",
                ShoppingCategory.FURNITURE,
                0xFFDD550C,
                "https://www.urbanladder.com",
            )
                .keywords("urban ladder", "urbanladder"),
        )

        // ── Baby ─────────────────────────────────────────────────────────────
        add(
            merchant("firstcry", "FirstCry", "🍼", ShoppingCategory.BABY, 0xFFF9A825, "https://www.firstcry.com")
                .keywords("firstcry", "first cry")
                .ships(CourierId.Xpressbees),
        )

        // ── Books ────────────────────────────────────────────────────────────
        add(
            merchant("crossword", "Crossword", "📚", ShoppingCategory.BOOKS, 0xFF8B0000, "https://www.crossword.in")
                .keywords("crossword bookstores", "crossword.in"),
        )

        // ── General marketplaces ─────────────────────────────────────────────
        add(
            merchant("meesho", "Meesho", "🛍️", ShoppingCategory.GENERAL, 0xFF580A46, "https://www.meesho.com")
                .keywords("meesho")
                .ships(
                    CourierId.Delhivery,
                    CourierId.Xpressbees,
                    CourierId.Ekart,
                    CourierId.Shadowfax,
                    CourierId.Valmo,
                ),
        )
    }

    @Suppress("LongParameterList") // Mirrors the Merchant fields 1:1; a builder would add noise.
    private fun merchant(
        id: String,
        name: String,
        emoji: String,
        category: ShoppingCategory,
        brandColorArgb: Long,
        website: String,
    ) = Merchant(
        id = MerchantId(id),
        displayName = name,
        emoji = emoji,
        category = category,
        keywords = emptyList(),
        brandColorArgb = brandColorArgb,
        website = website,
    )

    private fun Merchant.keywords(vararg words: String): Merchant =
        copy(keywords = words.map { it.lowercase() })

    // Vararg of a value class (CourierId) is prohibited by Kotlin; arity overloads instead.
    private fun Merchant.ships(a: CourierId): Merchant =
        copy(typicalCouriers = listOf(a))

    private fun Merchant.ships(a: CourierId, b: CourierId): Merchant =
        copy(typicalCouriers = listOf(a, b))

    private fun Merchant.ships(a: CourierId, b: CourierId, c: CourierId): Merchant =
        copy(typicalCouriers = listOf(a, b, c))

    private fun Merchant.ships(a: CourierId, b: CourierId, c: CourierId, d: CourierId): Merchant =
        copy(typicalCouriers = listOf(a, b, c, d))

    private fun Merchant.ships(
        a: CourierId,
        b: CourierId,
        c: CourierId,
        d: CourierId,
        e: CourierId,
    ): Merchant = copy(typicalCouriers = listOf(a, b, c, d, e))
}
