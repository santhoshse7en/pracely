package com.pracely.domain.merchant

/**
 * On-device merchant recognition over [MerchantCatalog]. Pure Kotlin, no I/O —
 * recognition is keyword matching over user-provided text, so nothing ever
 * leaves the device. Adding a merchant means adding a catalog entry; this
 * logic never changes.
 */
object MerchantRegistry {

    val all: List<Merchant> = MerchantCatalog.all

    private val byId: Map<String, Merchant> = all.associateBy { it.id.value }

    private val keywordIndex: List<Pair<String, Merchant>> =
        all.flatMap { m -> m.keywords.map { it to m } }

    fun find(id: MerchantId): Merchant? = byId[id.value]

    /**
     * Case-insensitive keyword scan over free text (SMS body, sender, subject).
     *
     * When several merchants match ("Nykaa: your Minimalist serum shipped" hits
     * both Nykaa and Minimalist), the **earliest** mention wins — SMS senders
     * lead the message, product brands appear mid-text. Same-position ties go
     * to the longest keyword so "Nykaa Fashion" beats "Nykaa".
     */
    fun detect(text: String): Merchant? {
        if (text.isBlank()) return null
        val haystack = text.lowercase()
        return keywordIndex
            .mapNotNull { (keyword, merchant) ->
                val position = haystack.indexOfWord(keyword)
                if (position >= 0) Triple(position, keyword, merchant) else null
            }
            .minWithOrNull(compareBy({ it.first }, { -it.second.length }))
            ?.third
    }

    /**
     * Word-ish match returning the first bounded index, or -1. "tira" must not
     * fire inside "shatira". Multi-word keywords and keywords with symbols
     * ("h&m") match as plain substrings.
     */
    private fun String.indexOfWord(keyword: String): Int {
        if (keyword.any { !it.isLetterOrDigit() }) return indexOf(keyword)
        var index = indexOf(keyword)
        while (index >= 0) {
            val before = getOrNull(index - 1)
            val after = getOrNull(index + keyword.length)
            val boundedBefore = before == null || !before.isLetterOrDigit()
            val boundedAfter = after == null || !after.isLetterOrDigit()
            if (boundedBefore && boundedAfter) return index
            index = indexOf(keyword, index + 1)
        }
        return -1
    }
}
