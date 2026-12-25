package com.pracely.courier.bluedart

import com.pracely.courier.api.CourierParsing
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.model.TrackingSnapshotEvent
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome

/**
 * Pure HTML → [TrackingSnapshot] mapper for Blue Dart's public result page
 * (`/trackdartresultthirdparty`). Blue Dart's machine-readable API needs a
 * licensed key, but this page is what their own website renders for anyone —
 * server-side, no JavaScript required — so tolerant regex extraction over the
 * markup is the only zero-secret data path. Structure is pinned by fixtures in
 * src/test/resources/bluedart; if Blue Dart redesigns the page, mapping fails
 * as Parse (never wrong data) and the app falls back to the website link.
 *
 * Redirected consignments render two panels (old AWB → new AWB). When the
 * tracked waybill is the *old* one and its rollup is "Redirected On New Airway
 * Bill", [TrackingSnapshot.successorTrackingNumber] carries the replacement so
 * the app can offer a "Continue tracking" handoff on the same card.
 *
 * Scan rows are always scoped to the AWB being tracked — never mixed across
 * panels and never swapped to the successor early. That gives the user breathing
 * space to read the original journey before they choose to continue.
 */
class BlueDartResponseMapper {

    // Tolerant scraping of third-party markup is inherently branchy; fixtures
    // pin the behavior for delivered, in-transit, redirected, and not-found.
    @Suppress("ReturnCount", "LongMethod", "CyclomaticComplexMethod")
    fun map(trackingNumber: TrackingNumber, html: String, fetchedAt: Long): Outcome<TrackingSnapshot> {
        if (html.isBlank()) {
            return Outcome.Failure(DomainError.Parse("Empty response from Blue Dart"))
        }

        val panels = PANEL_WAYBILL.findAll(html).map { match ->
            PanelSummary(
                awb = match.groupValues[1].clean(),
                rollup = match.groupValues[2].clean(),
            )
        }.toList()

        // Prefer the rollup for the waybill we're actually tracking; fall back
        // to the last panel (live journey after a redirect) when unknown.
        val trackedPanel = panels.firstOrNull { it.awb == trackingNumber.value }
        val rollupRaw = trackedPanel?.rollup
            ?: ROLLUP_STATUS.findAll(html).lastOrNull()?.groupValues?.get(1)?.clean()

        val successor = resolveSuccessor(trackingNumber, panels)

        // Always the tracked AWB's SCAN tab — old journey stays readable until
        // the user continues onto the successor.
        val events = extractScans(html, trackingNumber.value)
            .ifEmpty { if (panels.isEmpty()) extractScansPageWide(html) else emptyList() }

        if (events.isEmpty() && rollupRaw.isNullOrBlank()) {
            return if (NOT_FOUND_MARKER.containsMatchIn(html)) {
                Outcome.Failure(DomainError.NotFound("Waybill not found on Blue Dart"))
            } else {
                Outcome.Failure(DomainError.Parse("Couldn't read tracking details from Blue Dart"))
            }
        }

        val rollup = BlueDartStatusMapper.map(rollupRaw)
        var effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) {
            rollup
        } else {
            events.lastOrNull()?.status ?: CanonicalStatus.UNKNOWN
        }

        if (successor != null) {
            // Keep the handoff state until Pracely adopts the successor AWB.
            if (effectiveStatus != CanonicalStatus.REROUTED) {
                effectiveStatus = CanonicalStatus.REROUTED
            }
        }

        val eta = EXPECTED_DELIVERY.findAll(html).lastOrNull()?.groupValues?.get(1)
            ?.clean()
            ?.let(CourierParsing::parseTime)

        val contentFingerprint = CourierParsing.fingerprintOf(
            effectiveStatus.name,
            events.joinToString("|") { it.fingerprint },
            eta?.toString(),
            successor?.value,
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.BlueDart,
                status = effectiveStatus,
                events = events,
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
                successorTrackingNumber = successor,
            ),
        )
    }

    /**
     * Successor only when *this* waybill is the redirected (old) panel and a
     * later panel carries a different AWB. Tracking the new AWB already must
     * never re-offer a handoff.
     */
    private fun resolveSuccessor(
        trackingNumber: TrackingNumber,
        panels: List<PanelSummary>,
    ): TrackingNumber? {
        val trackedIndex = panels.indexOfFirst { it.awb == trackingNumber.value }
        if (trackedIndex < 0) return null
        val tracked = panels[trackedIndex]
        val redirected = tracked.rollup.contains("new airway", ignoreCase = true) ||
            tracked.rollup.contains("redirected on new", ignoreCase = true)
        if (!redirected) return null
        val next = panels.drop(trackedIndex + 1).firstOrNull { it.awb != trackingNumber.value }
            ?: return null
        return TrackingNumber(next.awb)
    }

    private fun extractScans(html: String, awb: String): List<TrackingSnapshotEvent> {
        if (awb.isBlank()) return emptyList()
        val sectionPattern = Regex(
            """id\s*=\s*["']SCAN${Regex.escape(
                awb,
            )}["'](.*?)(?:id\s*=\s*["']MAP${Regex.escape(awb)}["']|id\s*=\s*["']SCAN\d|<!--\s*AWB)""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        val chunks = sectionPattern.findAll(html).map { it.groupValues[1] }.toList()
        if (chunks.isEmpty()) return emptyList()
        return chunks
            .flatMap { parseScanRows(it) }
            .distinctBy { it.fingerprint }
            .sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }
    }

    private fun extractScansPageWide(html: String): List<TrackingSnapshotEvent> =
        parseScanRows(html)
            .distinctBy { it.fingerprint }
            .sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }

    private fun parseScanRows(chunk: String): List<TrackingSnapshotEvent> =
        SCAN_ROW.findAll(chunk).mapNotNull { match ->
            val location = match.groupValues[1]
            val details = match.groupValues[2]
            val date = match.groupValues[3]
            val time = match.groupValues[4]
            val text = details.clean()
            if (text.isBlank()) return@mapNotNull null
            TrackingSnapshotEvent(
                eventTimeEpochMillis = CourierParsing.parseTime(date.clean(), time.clean()),
                status = BlueDartStatusMapper.map(text),
                rawStatus = text,
                description = text,
                location = location.clean().ifBlank { null },
                fingerprint = CourierParsing.fingerprintOf(text, location, date, time),
            )
        }.toList()

    private data class PanelSummary(val awb: String, val rollup: String)

    private fun String.clean(): String =
        replace(TAG, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(WHITESPACE, " ")
            .trim()

    companion object {
        private val TAG = Regex("<[^>]+>")
        private val WHITESPACE = Regex("\\s+")

        private val NOT_FOUND_MARKER = Regex(
            "Records\\s+Not\\s+Found",
            RegexOption.IGNORE_CASE,
        )

        private val ROLLUP_STATUS = Regex(
            "<label>\\s*Status\\s*</label>\\s*<p>([^<]+)</p>",
            RegexOption.IGNORE_CASE,
        )

        /**
         * Each TrackDart panel pairs a Waybill No with its Status. Captures
         * `(awb, rollup)` in document order so redirected pages yield old→new.
         */
        private val PANEL_WAYBILL = Regex(
            "<label>\\s*Waybill No\\s*</label>\\s*<p>(\\d{9,12})</p>\\s*</li>\\s*" +
                "<li[^>]*>\\s*<label>\\s*Status\\s*</label>\\s*<p>([^<]+)</p>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )

        private val EXPECTED_DELIVERY = Regex(
            "Expected Date of Delivery[^<]*</label>\\s*([0-9]{1,2}\\s+[A-Za-z]{3,9}\\s+[0-9]{4})",
            RegexOption.IGNORE_CASE,
        )

        private val SCAN_ROW = Regex(
            "<tr>\\s*<td>([^<]*)</td>\\s*<td>([^<]*)</td>\\s*" +
                "<td>([^<]*)</td>\\s*<td>([^<]*)</td>\\s*</tr>",
            RegexOption.IGNORE_CASE,
        )
    }
}
