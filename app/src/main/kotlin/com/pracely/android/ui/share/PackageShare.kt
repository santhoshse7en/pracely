package com.pracely.android.ui.share

import android.content.Context
import android.content.Intent
import com.pracely.domain.copy.ScanStoryTranslator
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.displayLabel
import com.pracely.domain.model.packageDisplayTitle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Hands [text] to whichever app the user picks. */
fun shareText(context: Context, text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, chooserTitle))
}

/** "Running shoes — In transit via Delhivery" */
fun packageStatusText(shipment: Shipment, courierName: String): String =
    listOfNotNull(
        "${shipment.packageDisplayTitle(courierName)} —",
        shipment.status.takeIf { it != CanonicalStatus.UNKNOWN }?.displayLabel(),
        "via $courierName",
    ).joinToString(" ")

/**
 * Status, tracking number and every scan, newest first and worded as on the package screen.
 * Dates are written out in full because "Today" would be wrong by the time it is read.
 */
fun packageTimelineText(
    shipment: Shipment,
    courierName: String,
    eventsNewestFirst: List<TrackingEvent>,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val summary = packageStatusText(shipment, courierName) + "\nTracking ${shipment.trackingNumber.value}"
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", locale)
    val scans = eventsNewestFirst.mapIndexed { index, event ->
        val story = ScanStoryTranslator.translate(
            status = event.status,
            description = event.description.ifBlank { event.status.displayLabel() },
            location = event.location,
            nextLocation = eventsNewestFirst.getOrNull(index - 1)?.location,
        )
        val time = event.eventTimeEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).format(formatter) }
        listOfNotNull(time, story.title, story.subtitle).joinToString("\n")
    }
    return (listOf(summary) + scans).joinToString("\n\n")
}
