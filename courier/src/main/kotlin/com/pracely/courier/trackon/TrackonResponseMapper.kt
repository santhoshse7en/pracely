package com.pracely.courier.trackon

import com.pracely.courier.api.CourierParsing
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.model.TrackingSnapshotEvent
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import java.time.LocalDateTime
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

/**
 * Pure HTML → [TrackingSnapshot] mapper for Trackon's public tracking page.
 *
 * The page carries one `data-card` per number, with the status and due date as
 * attributes, and a `trk-table` whose rows are date, transaction number,
 * location and event, newest first. That is the layout Trackon's own
 * `/assets/js/track.js` reads. A page that doesn't look like this fails as
 * Parse, never as "not found", and the app offers the website instead.
 */
class TrackonResponseMapper {

    @Suppress("ReturnCount") // Guard clauses, one per kind of page.
    fun map(trackingNumber: TrackingNumber, html: String, fetchedAt: Long): Outcome<TrackingSnapshot> {
        val card = findCard(html, trackingNumber.value)
            ?: return Outcome.Failure(DomainError.Parse("Couldn't read tracking details from Trackon"))

        val statusRaw = card.attribute("data-status")
        val events = extractEvents(card.html)
        if (events.isEmpty() && statusRaw.isBlank()) {
            return Outcome.Failure(
                if (NOT_FOUND.containsMatchIn(card.html)) {
                    DomainError.NotFound("Number not found on Trackon")
                } else {
                    DomainError.Parse("Couldn't read tracking details from Trackon")
                },
            )
        }

        val status = TrackonStatusMapper.map(statusRaw)
            .takeIf { it != CanonicalStatus.UNKNOWN }
            ?: events.lastOrNull()?.status
            ?: CanonicalStatus.UNKNOWN
        val eta = parseTime(card.attribute("data-due"))

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Trackon,
                status = status,
                events = events,
                etaEpochMillis = eta,
                contentFingerprint = CourierParsing.fingerprintOf(
                    status.name,
                    events.joinToString("|") { it.fingerprint },
                    eta?.toString(),
                ),
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    /** Only the card for [awb], so another package's result can never be shown. */
    private fun findCard(html: String, awb: String): Card? {
        val tags = CARD_TAG.findAll(html).toList()
        val index = tags.indexOfFirst { attribute(it.value, "data-awb").equals(awb, ignoreCase = true) }
        if (index < 0) return null
        val end = tags.getOrNull(index + 1)?.range?.first ?: html.length
        return Card(tag = tags[index].value, html = html.substring(tags[index].range.first, end))
    }

    /** Oldest first. The page's order is kept when a date can't be read. */
    private fun extractEvents(card: String): List<TrackingSnapshotEvent> {
        val table = TABLE.find(card)?.groupValues?.get(1) ?: return emptyList()
        val events = ROW.findAll(table).mapNotNull { row ->
            val cells = CELL.findAll(row.groupValues[1]).map { it.groupValues[1].clean() }.toList()
            if (cells.size < COLUMNS || cells[EVENT].isBlank()) return@mapNotNull null
            TrackingSnapshotEvent(
                eventTimeEpochMillis = parseTime(cells[DATE]),
                status = TrackonStatusMapper.map(cells[EVENT]),
                rawStatus = cells[EVENT],
                description = cells[EVENT],
                location = cells[LOCATION].ifBlank { null },
                fingerprint = CourierParsing.fingerprintOf(cells[EVENT], cells[LOCATION], cells[DATE]),
            )
        }.distinctBy { it.fingerprint }.toList().asReversed()

        return if (events.all { it.eventTimeEpochMillis != null }) {
            events.sortedBy { it.eventTimeEpochMillis }
        } else {
            events
        }
    }

    private fun parseTime(raw: String): Long? {
        val text = raw.replace(",", " ").replace(WHITESPACE, " ").trim()
        return CourierParsing.parseTime(text) ?: TWELVE_HOUR.firstNotNullOfOrNull { format ->
            runCatching { LocalDateTime.parse(text, format) }.getOrNull()
                ?.atZone(CourierParsing.IST)?.toInstant()?.toEpochMilli()
        }
    }

    private data class Card(val tag: String, val html: String) {
        fun attribute(name: String): String = attribute(tag, name)
    }

    private companion object {
        const val DATE = 0
        const val LOCATION = 2
        const val EVENT = 3
        const val COLUMNS = 4

        val DOT_ALL = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        val CARD_TAG = Regex("<div[^>]*\\bdata-card\\b[^>]*>", RegexOption.IGNORE_CASE)
        val TABLE = Regex("<table[^>]*\\btrk-table\\b[^>]*>(.*?)</table>", DOT_ALL)
        val ROW = Regex("<tr\\b[^>]*>(.*?)</tr>", DOT_ALL)
        val CELL = Regex("<td\\b[^>]*>(.*?)</td>", DOT_ALL)

        /** "View POD" style buttons sit inside a cell but aren't part of the event. */
        val IMAGE_LINK = Regex("<(button|a)\\b[^>]*\\bdata-img\\b[^>]*>.*?</\\1>", DOT_ALL)
        val TAG = Regex("<[^>]+>")
        val WHITESPACE = Regex("\\s+")
        val NUMERIC_ENTITY = Regex("&#(x[0-9a-f]{1,6}|\\d{1,7});", RegexOption.IGNORE_CASE)
        val NOT_FOUND = Regex(
            "No tracking information is available|enter a valid AWB",
            RegexOption.IGNORE_CASE,
        )

        val TWELVE_HOUR = listOf(
            "dd MMM yyyy hh:mm a",
            "dd MMM yyyy hh:mm:ss a",
            "dd-MMM-yyyy hh:mm a",
            "dd-MMM-yyyy hh:mm:ss a",
            "dd-MM-yyyy hh:mm a",
            "dd-MM-yyyy hh:mm:ss a",
            "dd/MM/yyyy hh:mm a",
            "dd/MM/yyyy hh:mm:ss a",
        ).map {
            DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it).toFormatter(Locale.ENGLISH)
        }

        fun attribute(tag: String, name: String): String =
            Regex("\\b$name\\s*=\\s*\"([^\"]*)\"", RegexOption.IGNORE_CASE)
                .find(tag)?.groupValues?.get(1)?.clean().orEmpty()

        fun String.clean(): String =
            replace(IMAGE_LINK, " ")
                .replace(TAG, " ")
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace(NUMERIC_ENTITY) { decode(it.groupValues[1]) }
                .replace("&amp;", "&")
                .replace(WHITESPACE, " ")
                .trim()

        private fun decode(code: String): String {
            val point = if (code.startsWith("x", ignoreCase = true)) code.drop(1).toInt(radix = 16) else code.toInt()
            return if (Character.isValidCodePoint(point)) String(Character.toChars(point)) else " "
        }
    }
}
