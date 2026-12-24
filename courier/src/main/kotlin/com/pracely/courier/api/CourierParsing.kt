package com.pracely.courier.api

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Shared parsing utilities for courier adapters: stable fingerprints, tolerant
 * timestamp parsing (Indian couriers report local IST times), and null-safe
 * JSON accessors. Keeping these in one place makes every new mapper smaller
 * and keeps fingerprint/time semantics identical across couriers.
 */
@Suppress("TooManyFunctions") // Shared parsing helpers for every courier mapper.
object CourierParsing {

    val IST: ZoneId = ZoneId.of("Asia/Kolkata")

    private val DATE_TIME_PATTERNS = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"),
        // Blue Dart result pages: "02 Jun 2026 11:31". English locale is forced
        // because month names must parse the same on every device.
        DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH),
        // Gati mobile JSON: "15-SEP-2021 16:49" (uppercase month abbreviations).
        caseInsensitiveDateTime("dd-MMM-yyyy HH:mm"),
        caseInsensitiveDateTime("dd-MMM-yyyy HH:mm:ss"),
        // Xpressbees SPA milestones: "Jul 23, 2026 11:12"
        DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm", Locale.ENGLISH),
        DateTimeFormatter.ISO_LOCAL_DATE_TIME,
    )

    private val DATE_PATTERNS = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH),
        caseInsensitiveDate("dd-MMM-yyyy"),
    )

    private fun caseInsensitiveDateTime(pattern: String): DateTimeFormatter =
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern(pattern)
            .toFormatter(Locale.ENGLISH)

    private fun caseInsensitiveDate(pattern: String): DateTimeFormatter =
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern(pattern)
            .toFormatter(Locale.ENGLISH)

    /** Parses ISO instants, IST local date-times, and bare dates. Null when unparseable. */
    @Suppress("ReturnCount") // Format-probing returns on first successful parse by design.
    fun parseTime(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()

        runCatching { Instant.parse(cleaned) }.getOrNull()?.toEpochMilli()?.let { return it }
        cleaned.toLongOrNull()?.let { epoch ->
            // Heuristic: 13-digit values are epoch millis, 10-digit are epoch seconds.
            return if (epoch > 100_000_000_000L) epoch else epoch * 1000
        }

        for (formatter in DATE_TIME_PATTERNS) {
            try {
                return LocalDateTime.parse(cleaned, formatter).atZone(IST).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
                // continue
            }
        }
        for (formatter in DATE_PATTERNS) {
            try {
                return LocalDate.parse(cleaned, formatter).atStartOfDay(IST).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
                // continue
            }
        }
        val noFraction = cleaned.replace(Regex("\\.\\d+"), "")
        return runCatching {
            LocalDateTime.parse(noFraction, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .atZone(IST).toInstant().toEpochMilli()
        }.getOrNull()
    }

    /** Combines a date string and separate time string ("2024-01-05" + "14:23"). */
    fun parseTime(date: String?, time: String?): Long? {
        if (date.isNullOrBlank()) return null
        if (time.isNullOrBlank()) return parseTime(date)
        return parseTime("${date.trim()} ${time.trim()}") ?: parseTime(date)
    }

    /** Stable content hash used for event dedupe and change detection. */
    fun fingerprintOf(vararg parts: String?): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(parts.joinToString("|") { it.orEmpty() }.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun JsonElement.jsonObjectOrNull(): JsonObject? = runCatching { jsonObject }.getOrNull()

    fun JsonElement.jsonArrayOrNull(): JsonArray? = runCatching { jsonArray }.getOrNull()

    fun JsonObject.obj(key: String): JsonObject? = this[key]?.jsonObjectOrNull()

    fun JsonObject.array(key: String): JsonArray? = this[key]?.jsonArrayOrNull()

    fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    fun JsonObject.boolean(key: String): Boolean? =
        this[key]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull()

    /** First non-blank string among the given keys. */
    fun JsonObject.firstString(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> string(key)?.takeIf { it.isNotBlank() } }
}
