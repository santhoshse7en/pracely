package com.pracely.android.feature.shipmentdetail

import androidx.compose.foundation.layout.size
import com.pracely.domain.journey.JourneyStop
import com.pracely.domain.journey.JourneyStopKind
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property.LINE_CAP_ROUND
import org.maplibre.android.style.layers.Property.LINE_JOIN_ROUND
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconOpacity
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineDasharray
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import android.graphics.Color as AndroidColor

private const val SOURCE_DONE = "pracely-route-done"
private const val SOURCE_AHEAD = "pracely-route-ahead"
private const val SOURCE_STOPS = "pracely-stops"
private const val LAYER_DONE = "pracely-line-done"
private const val LAYER_AHEAD = "pracely-line-ahead"
internal const val LAYER_HALO = "pracely-stop-halo"
private const val LAYER_DOTS = "pracely-stop-dots"
private const val LAYER_ICONS = "pracely-stop-icons"
private const val LAYER_LABELS = "pracely-stop-labels"

/** ARGB colors for the journey route and stop layers. */
internal data class JourneyLayerColors(
    val route: Int,
    val ahead: Int,
    val label: Int,
    val halo: Int,
)

/** Layer order matters: route lines, halo, dots, glyphs, then labels on top. */
internal fun applyJourneyLayers(
    style: Style,
    allStops: List<JourneyStop>,
    highlightIndex: Int,
    colors: JourneyLayerColors,
    compactLabels: Boolean,
) {
    if (style.getSource(SOURCE_STOPS) != null) return

    addRouteLayers(style, allStops.filter { it.point != null }, colors)
    style.addSource(GeoJsonSource(SOURCE_STOPS, stopFeatureCollection(allStops, highlightIndex)))
    addHaloLayer(style, colors)
    addDotsLayer(style, colors)
    // Kind glyphs on top of circles (fullscreen). Compact/embedded keeps circles + current label.
    if (!compactLabels) addIconsLayer(style)
    addLabelsLayer(style, colors, compactLabels)
}

private fun addRouteLayers(style: Style, plottable: List<JourneyStop>, colors: JourneyLayerColors) {
    val currentPlotIndex = plottable.indexOfFirst { it.isCurrent }
        .let { if (it < 0) plottable.lastIndex else it }
    val donePoints = plottable.take(currentPlotIndex + 1).map {
        Point.fromLngLat(it.point!!.longitude, it.point!!.latitude)
    }
    val aheadPoints = plottable.drop(currentPlotIndex).map {
        Point.fromLngLat(it.point!!.longitude, it.point!!.latitude)
    }

    if (donePoints.size >= 2) {
        style.addSource(
            GeoJsonSource(SOURCE_DONE, Feature.fromGeometry(LineString.fromLngLats(donePoints))),
        )
        style.addLayer(
            LineLayer(LAYER_DONE, SOURCE_DONE).withProperties(
                lineColor(colors.route),
                lineWidth(5f),
                lineOpacity(0.92f),
                lineCap(LINE_CAP_ROUND),
                lineJoin(LINE_JOIN_ROUND),
            ),
        )
    }
    if (aheadPoints.size >= 2) {
        style.addSource(
            GeoJsonSource(SOURCE_AHEAD, Feature.fromGeometry(LineString.fromLngLats(aheadPoints))),
        )
        style.addLayer(
            LineLayer(LAYER_AHEAD, SOURCE_AHEAD).withProperties(
                lineColor(colors.ahead),
                lineWidth(3f),
                lineOpacity(0.55f),
                lineDasharray(arrayOf(1.4f, 1.8f)),
                lineCap(LINE_CAP_ROUND),
                lineJoin(LINE_JOIN_ROUND),
            ),
        )
    }
}

private fun addHaloLayer(style: Style, colors: JourneyLayerColors) {
    // Soft glow under the current facility only.
    style.addLayer(
        CircleLayer(LAYER_HALO, SOURCE_STOPS).withProperties(
            circleRadius(22f),
            circleColor(colors.route),
            circleOpacity(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("current"),
                    Expression.literal(0.32f),
                    Expression.literal(0f),
                ),
            ),
        ),
    )
}

private fun addDotsLayer(style: Style, colors: JourneyLayerColors) {
    // Hop markers via CircleLayer (reliable across styles — symbol icons were vanishing).
    style.addLayer(
        CircleLayer(LAYER_DOTS, SOURCE_STOPS).withProperties(
            circleRadius(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("current"),
                    Expression.literal(11f),
                    Expression.literal("reached"),
                    Expression.literal(7f),
                    Expression.literal(6f),
                ),
            ),
            circleColor(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("current"),
                    Expression.color(colors.route),
                    Expression.literal("reached"),
                    Expression.color(colors.route),
                    Expression.color(AndroidColor.TRANSPARENT),
                ),
            ),
            circleOpacity(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("future"),
                    Expression.literal(0.12f),
                    Expression.literal("reached"),
                    Expression.literal(0.9f),
                    Expression.literal(1f),
                ),
            ),
            circleStrokeWidth(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("future"),
                    Expression.literal(2.4f),
                    Expression.literal(2.2f),
                ),
            ),
            circleStrokeColor(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("future"),
                    Expression.color(colors.ahead),
                    Expression.color(AndroidColor.WHITE),
                ),
            ),
        ),
    )
}

private fun addIconsLayer(style: Style) {
    style.addLayer(
        SymbolLayer(LAYER_ICONS, SOURCE_STOPS).withProperties(
            iconImage(Expression.get("icon")),
            iconSize(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("current"),
                    Expression.literal(0.72f),
                    Expression.literal(0.55f),
                ),
            ),
            iconAllowOverlap(true),
            iconIgnorePlacement(true),
            iconOpacity(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("future"),
                    Expression.literal(0.45f),
                    Expression.literal(1f),
                ),
            ),
        ),
    )
}

private fun addLabelsLayer(style: Style, colors: JourneyLayerColors, compactLabels: Boolean) {
    val labelExpr = if (compactLabels) {
        Expression.match(
            Expression.get("state"),
            Expression.literal("current"),
            Expression.get("label"),
            Expression.literal(""),
        )
    } else {
        Expression.get("name")
    }
    style.addLayer(
        SymbolLayer(LAYER_LABELS, SOURCE_STOPS).withProperties(
            textField(labelExpr),
            textSize(
                Expression.match(
                    Expression.get("state"),
                    Expression.literal("current"),
                    Expression.literal(12f),
                    Expression.literal(11f),
                ),
            ),
            textColor(colors.label),
            textHaloColor(colors.halo),
            textHaloWidth(1.4f),
            textOffset(arrayOf(0f, 2.1f)),
            textAllowOverlap(compactLabels),
            textIgnorePlacement(compactLabels),
        ),
    )
}

internal fun updateStopFeatures(style: Style, allStops: List<JourneyStop>, highlightIndex: Int) {
    val source = style.getSourceAs<GeoJsonSource>(SOURCE_STOPS) ?: return
    source.setGeoJson(stopFeatureCollection(allStops, highlightIndex))
}

private fun stopFeatureCollection(
    allStops: List<JourneyStop>,
    highlightIndex: Int,
): FeatureCollection {
    val features = allStops.mapIndexedNotNull { index, stop ->
        val p = stop.point ?: return@mapIndexedNotNull null
        val state = when {
            index == highlightIndex -> "current"
            stop.reached -> "reached"
            else -> "future"
        }
        Feature.fromGeometry(Point.fromLngLat(p.longitude, p.latitude)).also { feature ->
            feature.addStringProperty("name", stop.label)
            feature.addStringProperty(
                "label",
                if (state == "current") "Current facility" else stop.label,
            )
            feature.addStringProperty("state", state)
            feature.addStringProperty("icon", iconKey(stop.kind, current = state == "current"))
        }
    }
    return FeatureCollection.fromFeatures(features)
}

internal fun iconKey(kind: JourneyStopKind, current: Boolean): String =
    "pracely-${kind.name.lowercase()}-${if (current) "now" else "std"}"
