package com.pracely.android.feature.shipmentdetail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStopKind

/** False when the phone has nothing that opens a map link. */
fun openJourneyInGoogleMaps(context: Context, path: JourneyPath): Boolean {
    val points = journeyMapPoints(path)
    if (points.size < 2) {
        val query = path.stops.firstOrNull { it.isCurrent && it.point != null }?.label
            ?: path.stops.firstOrNull { it.point != null }?.label
            ?: return false
        return view(context, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
    }

    val origin = points.first()
    val destination = points.last()
    val waypoints = points.drop(1).dropLast(1)
    val uri = Uri.parse(
        buildString {
            append("https://www.google.com/maps/dir/?api=1")
            append("&origin=${Uri.encode(origin)}")
            append("&destination=${Uri.encode(destination)}")
            if (waypoints.isNotEmpty()) {
                append("&waypoints=${Uri.encode(waypoints.joinToString("|"))}")
            }
            append("&travelmode=driving")
        },
    )
    return view(context, uri)
}

private fun view(context: Context, uri: Uri): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private fun journeyMapPoints(path: JourneyPath): List<String> =
    path.stops.mapNotNull { stop ->
        when (stop.kind) {
            JourneyStopKind.PICKED_UP,
            JourneyStopKind.LOCAL_DELIVERY,
            JourneyStopKind.HOME,
            -> null
            JourneyStopKind.HUB,
            JourneyStopKind.AIRPORT,
            -> stop.point?.let { "${it.latitude},${it.longitude}" } ?: stop.label
        }
    }.distinct()
