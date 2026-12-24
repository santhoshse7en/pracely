package com.pracely.android.feature.shipmentdetail

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pracely.core.ui.theme.LocalDarkTheme
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStop
import com.pracely.domain.journey.JourneyStopKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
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
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconOpacity
import org.maplibre.android.style.layers.PropertyFactory.iconImage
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
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/** Free OpenFreeMap styles — no API key, no billing. */
private object PracelyMapStyles {
    const val LIGHT = "https://tiles.openfreemap.org/styles/liberty"
    const val DARK = "https://tiles.openfreemap.org/styles/dark"
}

private const val SOURCE_DONE = "pracely-route-done"
private const val SOURCE_AHEAD = "pracely-route-ahead"
private const val SOURCE_STOPS = "pracely-stops"
private const val LAYER_DONE = "pracely-line-done"
private const val LAYER_AHEAD = "pracely-line-ahead"
private const val LAYER_HALO = "pracely-stop-halo"
private const val LAYER_DOTS = "pracely-stop-dots"
private const val LAYER_ICONS = "pracely-stop-icons"
private const val LAYER_LABELS = "pracely-stop-labels"

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val PeekHeight = 340.dp

/** Fit the camera to the full facility route (used after map replay). */
fun fitFacilityJourneyCamera(map: MapLibreMap, path: JourneyPath) {
    val plottable = path.stops.filter { it.point != null }
    if (plottable.isEmpty()) return
    fitJourneyCamera(
        map = map,
        stops = plottable,
        easeToFocus = false,
        focus = null,
    )
}

@Composable
fun FacilityJourneyMapDialog(
    path: JourneyPath,
    accent: Color,
    courierName: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        FacilityJourneyMapScreen(
            path = path,
            accent = accent,
            courierName = courierName,
            onClose = onDismiss,
        )
    }
}

/**
 * Compact in-panel map for the Journey tab — tap to open the fullscreen Facility Journey.
 */
@Composable
fun EmbeddedFacilityMap(
    path: JourneyPath,
    accent: Color,
    highlightIndex: Int,
    onOpenFullMap: () -> Unit,
    modifier: Modifier = Modifier,
    onMapReady: (MapLibreMap) -> Unit = {},
) {
    val darkTheme = LocalDarkTheme.current || isSystemInDarkTheme()
    val status = PracelyThemeTokens.status
    val routeAccent = if (path.isReturnJourney) status.returned else accent
    val styleUri = if (darkTheme) PracelyMapStyles.DARK else PracelyMapStyles.LIGHT
    val plottable = remember(path) { path.stops.filter { it.point != null } }

    if (plottable.size < 2) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Text(
                text = "Need at least two facility locations to plot a route",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenFullMap),
    ) {
        FacilityMapView(
            plottable = plottable,
            allStops = path.stops,
            highlightIndex = highlightIndex,
            routeAccent = routeAccent,
            outlineVariant = MaterialTheme.colorScheme.outlineVariant,
            styleUri = styleUri,
            darkTheme = darkTheme,
            gesturesEnabled = false,
            easeToFocus = false,
            compactLabels = true,
            onMapReady = { map ->
                onMapReady(map)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
        )
        // Attribution pinned bottom-left — never floats over the route mid-map.
        Text(
            text = "© OpenStreetMap",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        )
        Surface(
            onClick = onOpenFullMap,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = "Open facility journey",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(8.dp)
                    .size(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacilityJourneyMapScreen(
    path: JourneyPath,
    accent: Color,
    courierName: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val darkTheme = LocalDarkTheme.current || isSystemInDarkTheme()
    val status = PracelyThemeTokens.status
    val routeAccent = if (path.isReturnJourney) status.returned else accent
    val styleUri = if (darkTheme) PracelyMapStyles.DARK else PracelyMapStyles.LIGHT

    val plottable = remember(path) { path.stops.filter { it.point != null } }
    val currentIndex = path.currentIndex
    val current = path.stops.getOrNull(currentIndex)
    val next = if (path.isReturnJourney) {
        path.stops.getOrNull(currentIndex - 1)
    } else {
        path.stops.getOrNull(currentIndex + 1)
    }
    val reachedCount = path.stops.count { it.reached || it.isCurrent }
    val progressFraction = if (path.stops.isEmpty()) {
        0f
    } else {
        reachedCount.toFloat() / path.stops.size.toFloat()
    }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var highlightIndex by remember(path.currentIndex) { mutableIntStateOf(path.currentIndex) }
    var replaying by remember { mutableStateOf(false) }
    var replayJob by remember { mutableStateOf<Job?>(null) }

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(skipHiddenState = true),
    )
    val peekPx = with(LocalDensity.current) { PeekHeight.roundToPx() }

    val fitRoute: (MapLibreMap, JourneyStop?) -> Unit = { map, _ ->
        fitJourneyCamera(
            map = map,
            stops = plottable,
            easeToFocus = false,
            focus = null,
            bottomInsetPx = peekPx / 2,
        )
    }

    val playReplay: () -> Unit = {
        replayJob?.cancel()
        replayJob = scope.launch {
            replaying = true
            try {
                val order = if (path.isReturnJourney) {
                    path.stops.indices.reversed()
                } else {
                    path.stops.indices
                }
                    for (idx in order) {
                    highlightIndex = idx
                    val stop = path.stops[idx]
                    val map = mapRef
                    val point = stop.point
                    if (map != null && point != null) {
                        map.easeCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(point.latitude, point.longitude),
                                8.5,
                            ),
                            700,
                        )
                    }
                    delay(850)
                }
            } finally {
                highlightIndex = path.currentIndex
                replaying = false
                mapRef?.let { fitRoute(it, current) }
            }
        }
    }

    BottomSheetScaffold(
        sheetContent = {
            JourneySheetBody(
                path = path,
                current = current,
                next = next,
                highlightIndex = highlightIndex,
                progressFraction = progressFraction,
                reachedCount = reachedCount,
                routeAccent = routeAccent,
                replaying = replaying,
                onReplay = {
                    if (replaying) {
                        replayJob?.cancel()
                        replaying = false
                        highlightIndex = path.currentIndex
                        mapRef?.let { fitRoute(it, current) }
                    } else {
                        playReplay()
                    }
                },
                onOpenExternal = { openJourneyInGoogleMaps(context, path) },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            )
        },
        modifier = modifier.fillMaxSize(),
        scaffoldState = scaffoldState,
        sheetPeekHeight = PeekHeight,
        sheetShape = SheetShape,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetTonalElevation = 3.dp,
        sheetShadowElevation = 8.dp,
        sheetDragHandle = { BottomSheetDefaults.DragHandle() },
        topBar = {
            JourneyMapTopBar(
                courierName = courierName,
                isReturn = path.isReturnJourney,
                onClose = onClose,
            )
        },
        content = { padding ->
            JourneyMapPane(
                plottable = plottable,
                allStops = path.stops,
                highlightIndex = highlightIndex,
                routeAccent = routeAccent,
                styleUri = styleUri,
                darkTheme = darkTheme,
                contentPadding = padding,
                bottomInsetPx = peekPx / 2,
                onMapReady = { map ->
                    mapRef = map
                    fitRoute(map, current)
                },
            )
        },
    )
}

@Composable
private fun JourneyMapPane(
    plottable: List<JourneyStop>,
    allStops: List<JourneyStop>,
    highlightIndex: Int,
    routeAccent: Color,
    styleUri: String,
    darkTheme: Boolean,
    contentPadding: PaddingValues,
    bottomInsetPx: Int,
    onMapReady: (MapLibreMap) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        if (plottable.size >= 2) {
            FacilityMapView(
                plottable = plottable,
                allStops = allStops,
                highlightIndex = highlightIndex,
                routeAccent = routeAccent,
                outlineVariant = MaterialTheme.colorScheme.outlineVariant,
                styleUri = styleUri,
                darkTheme = darkTheme,
                gesturesEnabled = true,
                easeToFocus = false,
                compactLabels = false,
                bottomInsetPx = bottomInsetPx,
                onMapReady = onMapReady,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Need at least two facility locations to plot a route",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
    }
}

@Composable
private fun JourneyMapTopBar(
    courierName: String,
    isReturn: Boolean,
    onClose: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isReturn) "Return journey" else "Facility journey",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = buildString {
                        if (courierName.isNotBlank()) {
                            append(courierName)
                            append(" · ")
                        }
                        append("Facility scans · not live GPS")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun JourneySheetBody(
    path: JourneyPath,
    current: JourneyStop?,
    next: JourneyStop?,
    highlightIndex: Int,
    progressFraction: Float,
    reachedCount: Int,
    routeAccent: Color,
    replaying: Boolean,
    onReplay: () -> Unit,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
    ) {
        Text(
            text = "Journey",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = routeAccent,
            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            strokeCap = StrokeCap.Round,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "$reachedCount of ${path.stops.size} facilities",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))

        if (current != null) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FacilityKindChip(kind = current.kind, accent = routeAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Current facility",
                            style = MaterialTheme.typography.labelMedium,
                            color = routeAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = current.label,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Here now",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (next != null) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FacilityKindChip(
                                kind = next.kind,
                                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = next.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(onClick = onReplay, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (replaying) "Stop" else "Replay journey")
            }
            OutlinedButton(onClick = onOpenExternal, modifier = Modifier.weight(1f)) {
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Maps")
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Stops",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))

        path.stops.forEachIndexed { index, stop ->
            val active = index == highlightIndex
            val dimFuture = !stop.reached && !stop.isCurrent && !active
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp)) {
                    when {
                        active || stop.isCurrent -> {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(routeAccent.copy(alpha = 0.18f)),
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(routeAccent),
                            )
                        }
                        stop.reached -> {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    ),
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outlineVariant),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = mapStopIcon(stop.kind),
                    contentDescription = null,
                    tint = when {
                        dimFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        active || stop.isCurrent -> routeAccent
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stop.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (active || stop.isCurrent) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Medium
                        },
                        color = if (dimFuture) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        text = when {
                            active && replaying -> "Passing through"
                            stop.isCurrent && !replaying -> "You are here"
                            stop.reached -> "Completed"
                            else -> kindChipLabel(stop.kind)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (stop.isCurrent || active) {
                            routeAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Journey reconstructed from courier facility scans. This is not live GPS tracking.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FacilityKindChip(kind: JourneyStopKind, accent: Color) {
    Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = mapStopIcon(kind),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = kindChipLabel(kind),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = accent,
            )
        }
    }
}

@Composable
private fun FacilityMapView(
    plottable: List<JourneyStop>,
    allStops: List<JourneyStop>,
    highlightIndex: Int,
    routeAccent: Color,
    outlineVariant: Color,
    styleUri: String,
    darkTheme: Boolean,
    onMapReady: (MapLibreMap) -> Unit,
    modifier: Modifier = Modifier,
    gesturesEnabled: Boolean = true,
    easeToFocus: Boolean = false,
    compactLabels: Boolean = false,
    bottomInsetPx: Int = 0,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context) }
    val routeArgb = routeAccent.toArgb()
    val aheadArgb = outlineVariant.copy(alpha = 0.55f).toArgb()
    val labelColor = if (darkTheme) AndroidColor.WHITE else AndroidColor.DKGRAY
    val haloColor = if (darkTheme) AndroidColor.BLACK else AndroidColor.WHITE
    val density = LocalDensity.current

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onCreate(null)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    val pulse = rememberInfiniteTransition(label = "mapHaloPulse")
    val pulseRadius by pulse.animateFloat(
        initialValue = 16f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "haloR",
    )
    LaunchedEffect(pulseRadius) {
        mapView.getMapAsync { map ->
            map.getStyle { style ->
                (style.getLayer(LAYER_HALO) as? CircleLayer)?.setProperties(
                    circleRadius(pulseRadius),
                )
            }
        }
    }

    LaunchedEffect(highlightIndex, allStops) {
        mapView.getMapAsync { map ->
            map.getStyle { style ->
                updateStopFeatures(style, allStops, highlightIndex)
            }
        }
    }

    AndroidView(
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    map.uiSettings.isCompassEnabled = gesturesEnabled
                    // Attribution is drawn in Compose for embedded; fullscreen pins it bottom-start.
                    map.uiSettings.isAttributionEnabled = gesturesEnabled
                    map.uiSettings.isLogoEnabled = false
                    map.uiSettings.setAllGesturesEnabled(gesturesEnabled)
                    if (gesturesEnabled) {
                        val m = with(density) { 16.dp.roundToPx() }
                        map.uiSettings.setAttributionGravity(
                            android.view.Gravity.BOTTOM or android.view.Gravity.START,
                        )
                        map.uiSettings.setAttributionMargins(m, 0, 0, m)
                    }
                    map.setStyle(Style.Builder().fromUri(styleUri)) { style ->
                        addMarkerImages(style, routeArgb)
                        applyJourneyLayers(
                            style = style,
                            plottable = plottable,
                            allStops = allStops,
                            highlightIndex = highlightIndex,
                            routeArgb = routeArgb,
                            aheadArgb = aheadArgb,
                            labelColor = labelColor,
                            haloColor = haloColor,
                            compactLabels = compactLabels,
                        )
                        val focus = allStops.getOrNull(highlightIndex)
                            ?: allStops.firstOrNull { it.isCurrent }
                        val view = this
                        val scheduleFit = {
                            fitJourneyCamera(
                                map = map,
                                stops = plottable,
                                easeToFocus = easeToFocus,
                                focus = focus,
                                mapView = view,
                                bottomInsetPx = bottomInsetPx,
                            )
                        }
                        if (view.width > 0 && view.height > 0) {
                            scheduleFit()
                        } else {
                            view.post { scheduleFit() }
                        }
                        onMapReady(map)
                    }
                }
            }
        },
        modifier = modifier,
    )
}

private fun addMarkerImages(style: Style, accentArgb: Int) {
    JourneyStopKind.entries.forEach { kind ->
        val std = iconKey(kind, current = false)
        if (style.getImage(std) == null) {
            style.addImage(std, stopMarkerBitmap(kind, accentArgb, current = false))
        }
        val now = iconKey(kind, current = true)
        if (style.getImage(now) == null) {
            style.addImage(now, stopMarkerBitmap(kind, accentArgb, current = true))
        }
    }
}

private fun iconKey(kind: JourneyStopKind, current: Boolean): String =
    "pracely-${kind.name.lowercase()}-${if (current) "now" else "std"}"

private fun applyJourneyLayers(
    style: Style,
    plottable: List<JourneyStop>,
    allStops: List<JourneyStop>,
    highlightIndex: Int,
    routeArgb: Int,
    aheadArgb: Int,
    labelColor: Int,
    haloColor: Int,
    compactLabels: Boolean,
) {
    if (style.getSource(SOURCE_STOPS) != null) return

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
                lineColor(routeArgb),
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
                lineColor(aheadArgb),
                lineWidth(3f),
                lineOpacity(0.55f),
                lineDasharray(arrayOf(1.4f, 1.8f)),
                lineCap(LINE_CAP_ROUND),
                lineJoin(LINE_JOIN_ROUND),
            ),
        )
    }

    style.addSource(GeoJsonSource(SOURCE_STOPS, stopFeatureCollection(allStops, highlightIndex)))

    // Soft glow under the current facility only.
    style.addLayer(
        CircleLayer(LAYER_HALO, SOURCE_STOPS).withProperties(
            circleRadius(22f),
            circleColor(routeArgb),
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
                    Expression.color(routeArgb),
                    Expression.literal("reached"),
                    Expression.color(routeArgb),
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
                    Expression.color(aheadArgb),
                    Expression.color(AndroidColor.WHITE),
                ),
            ),
        ),
    )

    // Kind glyphs on top of circles (fullscreen). Compact/embedded keeps circles + current label.
    if (!compactLabels) {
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
            textColor(labelColor),
            textHaloColor(haloColor),
            textHaloWidth(1.4f),
            textOffset(arrayOf(0f, 2.1f)),
            textAllowOverlap(compactLabels),
            textIgnorePlacement(compactLabels),
        ),
    )
}

private fun updateStopFeatures(style: Style, allStops: List<JourneyStop>, highlightIndex: Int) {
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

private fun fitJourneyCamera(
    map: MapLibreMap,
    stops: List<JourneyStop>,
    easeToFocus: Boolean,
    focus: JourneyStop?,
    mapView: MapView? = null,
    bottomInsetPx: Int = 0,
) {
    if (stops.isEmpty()) return
    if (stops.size == 1) {
        val p = stops.first().point!!
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(p.latitude, p.longitude), 10.5),
            900,
        )
        return
    }

    val bounds = LatLngBounds.Builder().also { builder ->
        stops.forEach { stop ->
            val p = stop.point!!
            builder.include(LatLng(p.latitude, p.longitude))
        }
    }.build()

    // ~14% padding so first/last hops never clip the viewport edges.
    val w = mapView?.width ?: 0
    val h = mapView?.height ?: 0
    val padH = if (w > 0) (w * 0.14f).toInt().coerceIn(48, 120) else 64
    val padV = if (h > 0) (h * 0.14f).toInt().coerceIn(48, 120) else 64
    val padBottom = (padV + bottomInsetPx.coerceAtLeast(0)).coerceAtMost(
        if (h > 0) (h * 0.45f).toInt() else padV + bottomInsetPx,
    )

    val update = CameraUpdateFactory.newLatLngBounds(
        bounds,
        padH,
        padV,
        padH,
        padBottom,
    )

    map.animateCamera(
        update,
        850,
        object : MapLibreMap.CancelableCallback {
            override fun onCancel() = Unit
            override fun onFinish() {
                if (!easeToFocus) return
                val target = focus?.point ?: return
                map.easeCamera(
                    CameraUpdateFactory.newLatLng(LatLng(target.latitude, target.longitude)),
                    700,
                )
            }
        },
    )
}

private fun stopMarkerBitmap(kind: JourneyStopKind, accentArgb: Int, current: Boolean): Bitmap {
    // Glyph-only overlay — CircleLayer draws the hop disc underneath.
    val size = if (current) 96 else 72
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    @Suppress("UNUSED_PARAMETER")
    val ignoredAccent = accentArgb

    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = size * 0.08f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val inkFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val s = size.toFloat()
    when (kind) {
        JourneyStopKind.PICKED_UP -> {
            canvas.drawRoundRect(s * 0.32f, s * 0.34f, s * 0.68f, s * 0.66f, 6f, 6f, ink)
            canvas.drawLine(s * 0.32f, s * 0.44f, s * 0.68f, s * 0.44f, ink)
        }
        JourneyStopKind.HUB -> {
            canvas.drawRect(s * 0.34f, s * 0.38f, s * 0.66f, s * 0.68f, ink)
            canvas.drawLine(s * 0.34f, s * 0.38f, s * 0.50f, s * 0.28f, ink)
            canvas.drawLine(s * 0.66f, s * 0.38f, s * 0.50f, s * 0.28f, ink)
        }
        JourneyStopKind.AIRPORT -> {
            val path = Path().apply {
                moveTo(s * 0.28f, s * 0.55f)
                lineTo(s * 0.50f, s * 0.30f)
                lineTo(s * 0.72f, s * 0.55f)
                moveTo(s * 0.50f, s * 0.30f)
                lineTo(s * 0.50f, s * 0.70f)
            }
            canvas.drawPath(path, ink)
        }
        JourneyStopKind.LOCAL_DELIVERY -> {
            canvas.drawRoundRect(s * 0.28f, s * 0.40f, s * 0.62f, s * 0.60f, 4f, 4f, ink)
            canvas.drawRect(s * 0.62f, s * 0.46f, s * 0.74f, s * 0.60f, ink)
            canvas.drawCircle(s * 0.38f, s * 0.64f, s * 0.05f, inkFill)
            canvas.drawCircle(s * 0.64f, s * 0.64f, s * 0.05f, inkFill)
        }
        JourneyStopKind.HOME -> {
            val path = Path().apply {
                moveTo(s * 0.30f, s * 0.52f)
                lineTo(s * 0.50f, s * 0.32f)
                lineTo(s * 0.70f, s * 0.52f)
                lineTo(s * 0.70f, s * 0.68f)
                lineTo(s * 0.30f, s * 0.68f)
                close()
            }
            canvas.drawPath(path, ink)
        }
    }
    return bmp
}

private fun mapStopIcon(kind: JourneyStopKind): ImageVector = when (kind) {
    JourneyStopKind.PICKED_UP -> Icons.Outlined.Inventory2
    JourneyStopKind.HUB -> Icons.Outlined.Warehouse
    JourneyStopKind.AIRPORT -> Icons.Outlined.Flight
    JourneyStopKind.LOCAL_DELIVERY -> Icons.Outlined.LocalShipping
    JourneyStopKind.HOME -> Icons.Outlined.Home
}

private fun kindChipLabel(kind: JourneyStopKind): String = when (kind) {
    JourneyStopKind.PICKED_UP -> "Origin"
    JourneyStopKind.HUB -> "Hub"
    JourneyStopKind.AIRPORT -> "Airport"
    JourneyStopKind.LOCAL_DELIVERY -> "Local"
    JourneyStopKind.HOME -> "Home"
}
