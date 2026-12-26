package com.pracely.android.feature.shipmentdetail

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pracely.core.ui.component.BoardCorner
import com.pracely.core.ui.theme.LocalDarkTheme
import com.pracely.core.ui.theme.PracelySpacing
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
import android.graphics.Color as AndroidColor

/** Free OpenFreeMap styles — no API key, no billing. */
private object PracelyMapStyles {
    const val LIGHT = "https://tiles.openfreemap.org/styles/liberty"
    const val DARK = "https://tiles.openfreemap.org/styles/dark"
}

private val SheetShape = RoundedCornerShape(topStart = BoardCorner, topEnd = BoardCorner)
private val PeekHeight = 280.dp

/** How long the map may stay empty before we say so. */
private const val STYLE_WAIT_MILLIS = 5_000L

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
        MatchSystemBarIconsToTheme()
        FacilityJourneyMapScreen(
            path = path,
            accent = accent,
            courierName = courierName,
            onClose = onDismiss,
        )
    }
}

/** A dialog has its own window, which doesn't take the bar icon colors from the activity. */
@Composable
private fun MatchSystemBarIconsToTheme() {
    val view = LocalView.current
    val darkTheme = LocalDarkTheme.current
    LaunchedEffect(view, darkTheme) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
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
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var highlightIndex by remember(path.currentIndex) { mutableIntStateOf(path.currentIndex) }
    var replaying by remember { mutableStateOf(false) }
    var replayJob by remember { mutableStateOf<Job?>(null) }

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(skipHiddenState = true),
    )
    val peekPx = with(LocalDensity.current) { PeekHeight.roundToPx() }

    val fitRoute: (MapLibreMap) -> Unit = { map ->
        fitJourneyCamera(
            map = map,
            stops = plottable,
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
                mapRef?.let(fitRoute)
            }
        }
    }

    BottomSheetScaffold(
        sheetContent = {
            JourneySheet(
                path = path,
                highlightIndex = highlightIndex,
                routeAccent = routeAccent,
                replaying = replaying,
                canReplay = mapRef != null,
                onReplay = {
                    if (replaying) {
                        replayJob?.cancel()
                        replaying = false
                        highlightIndex = path.currentIndex
                        mapRef?.let(fitRoute)
                    } else {
                        playReplay()
                    }
                },
                onOpenExternal = {
                    if (!openJourneyInGoogleMaps(context, path)) {
                        Toast.makeText(context, "No maps app or browser found.", Toast.LENGTH_LONG).show()
                    }
                },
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
                    fitRoute(map)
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
                    text = "Not enough scans with a known place to draw a map yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(PracelySpacing.lg),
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
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isReturn) "Way back" else "Journey",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = courierName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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

    LaunchedEffect(highlightIndex, allStops) {
        mapView.getMapAsync { map ->
            map.getStyle { style ->
                updateStopFeatures(style, allStops, highlightIndex)
            }
        }
    }

    var styleLoaded by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var retries by remember { mutableIntStateOf(0) }
    val loadStyle: (MapLibreMap) -> Unit = { map ->
        map.setStyle(Style.Builder().fromUri(styleUri)) { style ->
            styleLoaded = true
            loadFailed = false
            addMarkerImages(style)
            applyJourneyLayers(
                style = style,
                allStops = allStops,
                highlightIndex = highlightIndex,
                colors = JourneyLayerColors(
                    route = routeArgb,
                    ahead = aheadArgb,
                    label = labelColor,
                    halo = haloColor,
                ),
            )
            val view = mapView
            val scheduleFit = {
                fitJourneyCamera(
                    map = map,
                    stops = plottable,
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
    val retrying = retries > 0 && !styleLoaded
    val currentLoadStyle by rememberUpdatedState(loadStyle)

    DisposableEffect(mapView) {
        val onFail = MapView.OnDidFailLoadingMapListener { loadFailed = true }
        // MapLibre can load the style by itself later, but it drops our style callback after a
        // failure. Loading again puts the route back on the map.
        val onStyle = MapView.OnDidFinishLoadingStyleListener {
            if (loadFailed) mapView.getMapAsync { map -> currentLoadStyle(map) }
        }
        mapView.addOnDidFailLoadingMapListener(onFail)
        mapView.addOnDidFinishLoadingStyleListener(onStyle)
        onDispose {
            mapView.removeOnDidFailLoadingMapListener(onFail)
            mapView.removeOnDidFinishLoadingStyleListener(onStyle)
        }
    }

    // Offline, MapLibre waits for a connection without reporting a failure.
    LaunchedEffect(retries) {
        delay(STYLE_WAIT_MILLIS)
        if (!styleLoaded) loadFailed = true
    }

    Box(modifier) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        map.uiSettings.isLogoEnabled = false
                        val margin = with(density) { 16.dp.roundToPx() }
                        map.uiSettings.setAttributionGravity(
                            android.view.Gravity.BOTTOM or android.view.Gravity.START,
                        )
                        map.uiSettings.setAttributionMargins(margin, 0, 0, margin)
                        currentLoadStyle(map)
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.importantForAccessibility = if (loadFailed || retrying) {
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                } else {
                    View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                }
            },
        )
        if (loadFailed || retrying) {
            MapLoadFailed(
                retrying = !loadFailed,
                onRetry = {
                    loadFailed = false
                    retries++
                    mapView.getMapAsync { map -> currentLoadStyle(map) }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun addMarkerImages(style: Style) {
    JourneyStopKind.entries.forEach { kind ->
        val std = iconKey(kind, current = false)
        if (style.getImage(std) == null) {
            style.addImage(std, stopMarkerBitmap(kind, current = false))
        }
        val now = iconKey(kind, current = true)
        if (style.getImage(now) == null) {
            style.addImage(now, stopMarkerBitmap(kind, current = true))
        }
    }
}

@Suppress("LongParameterList") // Camera inputs; a wrapper type would add noise.
private fun fitJourneyCamera(
    map: MapLibreMap,
    stops: List<JourneyStop>,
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

    map.animateCamera(update, 850)
}

private fun stopMarkerBitmap(kind: JourneyStopKind, current: Boolean): Bitmap {
    // Glyph-only overlay — CircleLayer draws the hop disc underneath.
    val size = if (current) 96 else 72
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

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
