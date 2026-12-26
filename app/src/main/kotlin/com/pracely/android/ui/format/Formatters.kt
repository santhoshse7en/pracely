package com.pracely.android.ui.format

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.packageDisplayTitle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
private val dayFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

/** UI alias for [Shipment.packageDisplayTitle]. */
fun packageDisplayTitle(shipment: Shipment, courierDisplayName: String? = null): String =
    shipment.packageDisplayTitle(courierDisplayName)

/** Relative day label for timeline entries: "Today, 9:30 AM", "Yesterday, 4:12 PM", "Mon, 21 Jul • 9:30 AM". */
fun formatEventTime(epochMillis: Long?, now: Long = System.currentTimeMillis()): String? {
    if (epochMillis == null) return null
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val time = date.format(timeFormatter)
    return when (date.toLocalDate()) {
        today -> "Today, $time"
        today.minusDays(1) -> "Yesterday, $time"
        else -> "${date.format(dayFormatter)} • $time"
    }
}

/** "Today 1:24 PM" or "Mon, 21 Jul 1:24 PM" for settings freshness. */
fun formatLastUpdated(epochMillis: Long?): String? {
    if (epochMillis == null) return null
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone).toLocalDate()
    val time = date.format(timeFormatter)
    return if (date.toLocalDate() == today) {
        "Today $time"
    } else {
        "${date.format(dayFormatter)} $time"
    }
}

/** "7:38 AM" clock time for "Last updated" lines. */
fun formatClockTime(epochMillis: Long?): String? {
    if (epochMillis == null) return null
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(epochMillis).atZone(zone).format(timeFormatter)
}

/**
 * Relative freshness for refresh feedback: "just now", "2 minutes ago",
 * "an hour ago". Past a day it names the date and time.
 */
fun formatRelativeAgo(epochMillis: Long?, now: Long = System.currentTimeMillis()): String? {
    if (epochMillis == null) return null
    val delta = (now - epochMillis).coerceAtLeast(0L)
    val minutes = delta / 60_000L
    val hours = delta / 3_600_000L
    return when {
        minutes < 1 -> "just now"
        minutes == 1L -> "1 minute ago"
        minutes < 60 -> "$minutes minutes ago"
        hours == 1L -> "1 hour ago"
        hours < 24 -> "$hours hours ago"
        else -> formatLastUpdated(epochMillis)
    }
}

fun formatShortRelativeAgo(epochMillis: Long?, now: Long = System.currentTimeMillis()): String? {
    if (epochMillis == null) return null
    val delta = (now - epochMillis).coerceAtLeast(0L)
    val minutes = delta / 60_000L
    val hours = delta / 3_600_000L
    return when {
        minutes < 1 -> "just now"
        minutes == 1L -> "1 min ago"
        minutes < 60 -> "$minutes min ago"
        hours == 1L -> "1 hr ago"
        hours < 24 -> "$hours hr ago"
        else -> formatLastUpdated(epochMillis)
    }
}

/**
 * Bold + tint the first case-insensitive match so search hits are scannable.
 */
fun highlightQueryMatch(
    text: String,
    query: String,
    matchColor: Color,
): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    val start = text.indexOf(q, ignoreCase = true)
    if (start < 0) return AnnotatedString(text)
    val end = start + q.length
    return buildAnnotatedString {
        append(text.substring(0, start))
        withStyle(
            SpanStyle(
                color = matchColor,
                fontWeight = FontWeight.Bold,
            ),
        ) {
            append(text.substring(start, end))
        }
        append(text.substring(end))
    }
}

/**
 * How old the shown status is once a refresh has failed: "Last updated 2 days ago".
 * A number the courier has never found says so instead.
 * Null while refreshes work, for finished packages, and for couriers that only
 * update on their own website.
 */
fun failedRefreshLine(shipment: Shipment, now: Long = System.currentTimeMillis()): String? {
    val stillTracking = !shipment.status.isTerminal && shipment.archivedAtEpochMillis == null
    val refreshFailed = shipment.lastErrorMessage != null && shipment.lastErrorCode != "unsupported"
    if (!stillTracking || !refreshFailed) return null
    val updatedAt =
        shipment.lastRefreshedAtEpochMillis
            ?: return if (shipment.lastErrorCode == "not_found") "Not found yet" else "Not updated yet"
    val ago = when (val days = (now - updatedAt) / 86_400_000L) {
        0L -> formatRelativeAgo(updatedAt, now)
        1L -> "1 day ago"
        else -> "$days days ago"
    }
    return "Last updated $ago"
}
