package com.pracely.android.feature.shipmentdetail

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pracely.android.ui.format.formatShortRelativeAgo
import com.pracely.core.ui.component.IconText
import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStop
import com.pracely.domain.journey.JourneyStopKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.floor
import kotlin.math.roundToInt
private const val REPLAY_DURATION_MS = 15_000
private val ConnectorHeight = 18.dp

/**
 * Signature travel panel — Timeline (vertical hops) + Map (facility hubs).
 * One shared journey playback that follows the active tab. Hubs only; never fake GPS.
 */
private enum class TravelTab { Timeline, Map }

@Composable
fun JourneyPanel(
    path: JourneyPath,
    accent: Color,
    courierName: String = "",
    lastRefreshedAt: Long? = null,
    currentReachedAt: Long? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var travelTab by remember { mutableStateOf(TravelTab.Timeline) }
    var showFacilityMap by remember { mutableStateOf(false) }
    var mapRef by remember { mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null) }
    var replayIndex by remember(path.currentIndex, path.stops.size, path.isReturnJourney) {
        mutableIntStateOf(
            if (path.isReturnJourney) {
                (path.stops.size - 1).coerceAtLeast(0)
            } else {
                path.currentIndex.coerceAtMost((path.stops.size - 1).coerceAtLeast(0))
            },
        )
    }
    var replaying by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    var replayJob by remember { mutableStateOf<Job?>(null) }
    val playbackActive = replaying || paused

    fun stopReplay(resetIndex: Boolean = true) {
        replayJob?.cancel()
        replaying = false
        paused = false
        if (resetIndex) {
            replayIndex = path.currentIndex.coerceIn(0, (path.stops.size - 1).coerceAtLeast(0))
        }
        if (travelTab == TravelTab.Map && resetIndex) {
            mapRef?.let { fitFacilityJourneyCamera(it, path) }
        }
    }

    fun easeMapTo(index: Int) {
        val point = path.stops.getOrNull(index)?.point ?: return
        val map = mapRef ?: return
        map.easeCamera(
            org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                org.maplibre.android.geometry.LatLng(point.latitude, point.longitude),
                8.5,
            ),
            450,
        )
    }

    fun snapProgressTo(index: Int) {
        if (path.stops.size <= 1) return
        val target = (index.toFloat() / (path.stops.size - 1).toFloat()).coerceIn(0f, 1f)
        scope.launch { progress.snapTo(target) }
    }

    fun stepBy(delta: Int) {
        replayJob?.cancel()
        replaying = false
        paused = true
        val next = (replayIndex + delta).coerceIn(0, (path.stops.size - 1).coerceAtLeast(0))
        replayIndex = next
        snapProgressTo(next)
        if (travelTab == TravelTab.Map) easeMapTo(next)
    }

    LaunchedEffect(travelTab) {
        stopReplay(resetIndex = true)
    }

    LaunchedEffect(replayIndex, path.stops.size, playbackActive, travelTab) {
        if (playbackActive || travelTab != TravelTab.Timeline) return@LaunchedEffect
        val target = if (path.stops.size <= 1) {
            0f
        } else {
            (replayIndex.toFloat() / (path.stops.size - 1).toFloat()).coerceIn(0f, 1f)
        }
        progress.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        )
    }

    LaunchedEffect(progress.value, replaying, path.stops.size, travelTab) {
        if (!replaying || travelTab != TravelTab.Timeline || path.stops.size <= 1) {
            return@LaunchedEffect
        }
        val idx = floor(progress.value * (path.stops.size - 1).toFloat())
            .toInt()
            .coerceIn(0, path.stops.lastIndex)
        if (idx != replayIndex) replayIndex = idx
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (path.isReturnJourney) "Return journey" else "How it travels",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (path.isReturnJourney) {
                "Package travelling back to the sender"
            } else {
                "Journey reconstructed from facility scans"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        if (path.stops.isEmpty()) {
            EmptyJourneyCard()
            return
        }

        if (path.hasPlottableStops) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TravelTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = travelTab == tab,
                        onClick = { travelTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = TravelTab.entries.size,
                        ),
                    ) {
                        Text(
                            text = when (tab) {
                                TravelTab.Timeline -> "Timeline"
                                TravelTab.Map -> "Map"
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (path.stops.size > 1) {
            val playProgress = when {
                travelTab == TravelTab.Map -> {
                    if (path.stops.size <= 1) {
                        0f
                    } else {
                        val start = if (path.isReturnJourney) path.stops.lastIndex else 0
                        val end = if (path.isReturnJourney) 0 else path.stops.lastIndex
                        val span = (end - start).toFloat().let { if (it == 0f) 1f else it }
                        ((replayIndex - start) / span).coerceIn(0f, 1f).let { t ->
                            if (path.isReturnJourney) 1f - t else t
                        }
                    }
                }
                path.isReturnJourney -> 1f - progress.value
                else -> progress.value
            }
            ReplayControls(
                playbackActive = playbackActive,
                paused = paused,
                isReturnJourney = path.isReturnJourney,
                playProgress = playProgress,
                stops = path.stops,
                replayIndex = replayIndex,
                accent = accent,
                onPlay = {
                    replayJob?.cancel()
                    val tabForReplay = travelTab
                    val resumeFrom = if (paused) replayIndex else null
                    replayJob = scope.launch {
                        replaying = true
                        paused = false
                        try {
                            val from = resumeFrom
                            when (tabForReplay) {
                                TravelTab.Timeline -> {
                                    if (path.isReturnJourney) {
                                        val startProg = if (from != null && path.stops.size > 1) {
                                            from.toFloat() / (path.stops.size - 1).toFloat()
                                        } else {
                                            1f
                                        }
                                        progress.snapTo(startProg)
                                        replayIndex = from ?: path.stops.lastIndex
                                        val ms = (startProg * REPLAY_DURATION_MS).toInt().coerceAtLeast(400)
                                        progress.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(durationMillis = ms, easing = LinearEasing),
                                        )
                                        replayIndex = 0
                                    } else {
                                        val startProg = if (from != null && path.stops.size > 1) {
                                            from.toFloat() / (path.stops.size - 1).toFloat()
                                        } else {
                                            0f
                                        }
                                        progress.snapTo(startProg)
                                        replayIndex = from ?: 0
                                        val ms = ((1f - startProg) * REPLAY_DURATION_MS).toInt().coerceAtLeast(400)
                                        progress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = ms, easing = LinearEasing),
                                        )
                                        replayIndex = path.stops.lastIndex
                                    }
                                }
                                TravelTab.Map -> {
                                    val startAt = from ?: if (path.isReturnJourney) path.stops.lastIndex else 0
                                    val order = if (path.isReturnJourney) {
                                        (startAt downTo 0)
                                    } else {
                                        (startAt..path.stops.lastIndex)
                                    }
                                    for (idx in order) {
                                        replayIndex = idx
                                        easeMapTo(idx)
                                        delay(850)
                                    }
                                }
                            }
                        } finally {
                            if (!paused) {
                                replaying = false
                                replayIndex = path.currentIndex.coerceIn(
                                    0,
                                    (path.stops.size - 1).coerceAtLeast(0),
                                )
                                if (tabForReplay == TravelTab.Map) {
                                    withContext(NonCancellable) {
                                        delay(120)
                                        mapRef?.let { fitFacilityJourneyCamera(it, path) }
                                    }
                                }
                            } else {
                                replaying = false
                            }
                        }
                    }
                },
                onPause = {
                    replayJob?.cancel()
                    replaying = false
                    paused = true
                },
                onPrevious = { stepBy(if (path.isReturnJourney) 1 else -1) },
                onNext = { stepBy(if (path.isReturnJourney) -1 else 1) },
                onStop = { stopReplay(resetIndex = true) },
            )
            Spacer(Modifier.height(14.dp))
        }

        AnimatedContent(
            targetState = travelTab,
            transitionSpec = {
                val forward = targetState == TravelTab.Map
                if (forward) {
                    (fadeIn(tween(220)) + slideInHorizontally { it / 10 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally { -it / 12 })
                } else {
                    (fadeIn(tween(220)) + slideInHorizontally { -it / 10 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally { it / 12 })
                }.using(SizeTransform(clip = false))
            },
            label = "travelTab",
        ) { tab ->
            when (tab) {
                TravelTab.Timeline -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val currentStop = path.stops.firstOrNull { it.isCurrent }
                        AnimatedVisibility(
                            visible = !playbackActive && currentStop != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            currentStop?.let { stop ->
                                LiveLocationHero(
                                    stop = stop,
                                    accent = accent,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                        }

                        if (!playbackActive && path.stops.isNotEmpty()) {
                            Text(
                                text = if (path.isReturnJourney) "Return path" else "Timeline",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }

                        ContinuousJourneyRoute(
                            stops = path.stops,
                            accent = accent,
                            progress = progress.value,
                            highlightedIndex = replayIndex,
                            replaying = playbackActive,
                            isReturnJourney = path.isReturnJourney,
                        )
                    }
                }
                TravelTab.Map -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val focusStop = path.stops.getOrNull(replayIndex)
                            ?: path.stops.firstOrNull { it.isCurrent }
                            ?: path.stops.firstOrNull()
                        focusStop?.let { stop ->
                            CurrentFacilityCard(
                                stop = stop,
                                reachedAt = currentReachedAt ?: lastRefreshedAt,
                                onOpenMaps = {
                                    val point = stop.point
                                    if (point != null) {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(
                                                    "geo:${point.latitude},${point.longitude}?q=" +
                                                        Uri.encode(stop.label),
                                                ),
                                            ),
                                        )
                                    } else {
                                        openJourneyInGoogleMaps(context, path)
                                    }
                                },
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                        }
                        EmbeddedFacilityMap(
                            path = path,
                            accent = accent,
                            highlightIndex = replayIndex,
                            onOpenFullMap = { showFacilityMap = true },
                            onMapReady = { mapRef = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Journey reconstructed from courier facility scans. " +
                                "This is not live GPS tracking.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (showFacilityMap) {
            FacilityJourneyMapDialog(
                path = path,
                accent = accent,
                courierName = courierName,
                onDismiss = { showFacilityMap = false },
            )
        }
    }
}

@Composable
private fun LiveLocationHero(
    stop: JourneyStop,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberInfiniteTransition(label = "livePulse")
    val halo by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveHalo",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.10f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            val s = 0.72f + 0.28f * halo
                            scaleX = s
                            scaleY = s
                            alpha = 0.18f + 0.22f * halo
                        }
                        .clip(CircleShape)
                        .background(accent),
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "Latest facility",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = journeyStopIcon(stop.kind),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stop.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Latest scan",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ReplayControls(
    playbackActive: Boolean,
    paused: Boolean,
    isReturnJourney: Boolean,
    playProgress: Float,
    stops: List<JourneyStop>,
    replayIndex: Int,
    accent: Color,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
) {
    if (playbackActive) {
        val current = stops.getOrNull(replayIndex)
        val step = if (isReturnJourney) {
            (stops.lastIndex - replayIndex) + 1
        } else {
            replayIndex + 1
        }
        val next = if (isReturnJourney) {
            stops.getOrNull(replayIndex - 1)
        } else {
            stops.getOrNull(replayIndex + 1)
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (paused) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (paused) "Paused" else "Replay journey",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onStop) {
                        Text("Stop")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (current != null) {
                    Text(
                        text = "Now",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    IconText(
                        icon = journeyStopIcon(current.kind),
                        text = current.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                    if (next != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Next stop",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        IconText(
                            icon = journeyStopIcon(next.kind),
                            text = next.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    Text(
                        text = "Step $step of ${stops.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { playProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    strokeCap = StrokeCap.Round,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${(playProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous")
                    }
                    if (paused) {
                        IconButton(onClick = onPlay) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Resume")
                        }
                    } else {
                        IconButton(onClick = onPause) {
                            Icon(Icons.Outlined.Pause, contentDescription = "Pause")
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = "Next")
                    }
                }
            }
        }
    } else {
        val replaySpin = rememberInfiniteTransition(label = "replayHint")
        val spin by replaySpin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 4_200
                    0f at 0
                    0f at 3_200
                    360f at 4_200 with FastOutSlowInEasing
                },
                repeatMode = RepeatMode.Restart,
            ),
            label = "replaySpin",
        )
        Button(
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Outlined.Replay,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = spin },
            )
            Spacer(Modifier.width(8.dp))
            Text(if (isReturnJourney) "Replay return" else "Replay journey")
        }
    }
}

@Composable
private fun CurrentFacilityCard(
    stop: JourneyStop,
    reachedAt: Long?,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            IconText(
                icon = Icons.Outlined.Place,
                text = "Current facility",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stop.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            formatShortRelativeAgo(reachedAt)?.let { ago ->
                Text(
                    text = if (ago == "just now") "Reached just now" else "Reached $ago",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onOpenMaps,
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
            ) {
                IconText(
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    text = "View in Maps",
                    fontWeight = FontWeight.SemiBold,
                    iconAtEnd = true,
                )
            }
        }
    }
}

/**
 * One continuous vertical route. Hierarchy at a glance:
 * filled = done · accent = here · outline = ahead. A single package rides the active leg.
 */
@Composable
private fun ContinuousJourneyRoute(
    stops: List<JourneyStop>,
    accent: Color,
    progress: Float,
    highlightedIndex: Int,
    replaying: Boolean,
    isReturnJourney: Boolean,
) {
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
    val last = (stops.size - 1).coerceAtLeast(1)
    val reachedThrough = if (isReturnJourney) {
        (last - progress * last).coerceIn(0f, last.toFloat())
    } else {
        (progress * last).coerceIn(0f, last.toFloat())
    }
    // Continuous drift toward the next hub — Maps-style, not a bounce.
    val idleTransition = rememberInfiniteTransition(label = "journeyIdle")
    val idleLegProgress by idleTransition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "idleLeg",
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        stops.forEachIndexed { index, stop ->
            val reached = index.toFloat() <= reachedThrough + 0.001f
            val active = index == highlightedIndex
            val dimmed = replaying && !active
            val isHere = stop.isCurrent && !replaying

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(36.dp),
                ) {
                    JourneyNodeDot(
                        active = active || isHere,
                        reached = reached,
                        accent = accent,
                        track = track,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 0.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = journeyStopIcon(stop.kind),
                            contentDescription = null,
                            tint = if (reached && !dimmed) {
                                accent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (dimmed) 0.35f else 1f)
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stop.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = when {
                                active && replaying -> FontWeight.SemiBold
                                else -> FontWeight.Medium
                            },
                            color = when {
                                dimmed -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                active && replaying -> MaterialTheme.colorScheme.onSurface
                                reached -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    val caption = stopCaption(stop, active, replaying, isReturnJourney)
                    if (caption != null) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                dimmed -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                active && replaying -> accent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (active && replaying) FontWeight.Medium else FontWeight.Normal,
                            modifier = Modifier.padding(start = 28.dp),
                        )
                    }
                }
            }

            if (index < stops.lastIndex) {
                val segStart = index.toFloat()
                val segEnd = (index + 1).toFloat()
                val segProgress = if (isReturnJourney) {
                    ((segEnd - reachedThrough) / (segEnd - segStart)).coerceIn(0f, 1f)
                } else {
                    ((reachedThrough - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)
                }
                val onThisLeg = if (isReturnJourney) {
                    reachedThrough <= segEnd && reachedThrough > segStart
                } else {
                    reachedThrough >= segStart && reachedThrough < segEnd
                }
                val atCurrentStop = !replaying &&
                    kotlin.math.abs(reachedThrough - highlightedIndex.toFloat()) < 0.02f
                val currentStop = stops.getOrNull(highlightedIndex)
                val parkComplete = currentStop?.kind == JourneyStopKind.HOME &&
                    currentStop.reached &&
                    !isReturnJourney
                val packageT = when {
                    parkComplete -> null
                    replaying && onThisLeg -> segProgress
                    // Mid-leg: continuous drift along the active connector.
                    !replaying && onThisLeg && !atCurrentStop -> {
                        if (isReturnJourney) 1f - idleLegProgress else idleLegProgress
                    }
                    // At a facility: package approaches on the inbound connector.
                    !replaying && atCurrentStop && !isReturnJourney &&
                        index == highlightedIndex - 1 -> idleLegProgress
                    !replaying && atCurrentStop && isReturnJourney &&
                        index == highlightedIndex && highlightedIndex < stops.lastIndex -> {
                        1f - idleLegProgress
                    }
                    else -> null
                }
                val fill = when {
                    replaying && onThisLeg -> segProgress
                    replaying && reached -> 1f
                    replaying -> 0f
                    onThisLeg -> segProgress.coerceAtLeast(0.08f)
                    reached -> 1f
                    else -> 0f
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(ConnectorHeight),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val density = LocalDensity.current
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(
                                    if (replaying) track.copy(alpha = 0.2f) else track,
                                ),
                        )
                        if (fill > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight(fill.coerceIn(0.01f, 1f))
                                    .background(
                                        if (replaying && onThisLeg) {
                                            accent.copy(alpha = 0.85f)
                                        } else if (replaying) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
                                        } else {
                                            accent.copy(alpha = 0.42f)
                                        },
                                    )
                                    .align(Alignment.TopCenter),
                            )
                        }
                        if (packageT != null) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier
                                    .size(16.dp)
                                    .offset {
                                        val y = with(density) {
                                            (ConnectorHeight * packageT.coerceIn(0.05f, 0.9f) - 8.dp)
                                                .toPx()
                                        }
                                        IntOffset(0, y.roundToInt())
                                    },
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun JourneyNodeDot(
    active: Boolean,
    reached: Boolean,
    accent: Color,
    track: Color,
) {
    when {
        active -> {
            val pulse = rememberInfiniteTransition(label = "nodePulse")
            val halo by pulse.animateFloat(
                initialValue = 0.55f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2_000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "nodeHalo",
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(22.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            val s = 0.72f + 0.28f * halo
                            scaleX = s
                            scaleY = s
                            alpha = 0.22f + 0.28f * halo
                        }
                        .clip(CircleShape)
                        .background(accent),
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
        reached -> {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)),
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .border(
                        width = 1.5.dp,
                        color = track.copy(alpha = 0.9f),
                        shape = CircleShape,
                    ),
            )
        }
    }
}

internal fun journeyStopIcon(kind: JourneyStopKind): ImageVector = when (kind) {
    JourneyStopKind.PICKED_UP -> Icons.Outlined.Inventory2
    JourneyStopKind.HUB -> Icons.Outlined.Warehouse
    JourneyStopKind.AIRPORT -> Icons.Outlined.Flight
    JourneyStopKind.LOCAL_DELIVERY -> Icons.Outlined.LocalShipping
    JourneyStopKind.HOME -> Icons.Outlined.Home
}

@Suppress("CyclomaticComplexMethod") // Ordered caption table — first match wins.
private fun stopCaption(
    stop: JourneyStop,
    active: Boolean,
    replaying: Boolean,
    isReturnJourney: Boolean,
): String? = when {
    active && replaying -> if (isReturnJourney) "Currently moving" else "Passing through"
    stop.isCurrent && !replaying -> "Now"
    stop.kind == JourneyStopKind.HOME && stop.reached && !isReturnJourney -> "Delivered"
    stop.kind == JourneyStopKind.HOME && stop.reached && isReturnJourney -> "Return started here"
    stop.kind == JourneyStopKind.PICKED_UP && stop.isDestination && isReturnJourney ->
        if (stop.reached) "Back with sender" else "Heading here"
    stop.kind == JourneyStopKind.HOME && !stop.reached -> "Still on the way"
    else -> null
}

@Composable
fun ScanHistoryHeader(
    scanCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    isReturnJourney: Boolean = false,
) {
    if (scanCount <= 0) return
    val headline = if (isReturnJourney) "Return history" else "Tracking history"
    val countLabel = when {
        isReturnJourney && scanCount == 1 -> "1 return event"
        isReturnJourney -> "$scanCount return events"
        scanCount == 1 -> "1 facility scan"
        else -> "$scanCount facility scans"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            IconText(
                icon = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                iconAtEnd = true,
                text = if (expanded) "Hide" else "View all",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun CollapsibleScanHistory(
    expanded: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Column { content() }
    }
}

@Composable
private fun EmptyJourneyCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Journey appears with the first hub scan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "We plot courier facilities from tracking updates — never fake GPS.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun openJourneyInGoogleMaps(context: Context, path: JourneyPath) {
    val points = journeyMapPoints(path)
    if (points.size < 2) {
        val query = path.stops.firstOrNull { it.isCurrent && it.point != null }?.label
            ?: path.stops.firstOrNull { it.point != null }?.label
            ?: return
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}")))
        return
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
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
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
