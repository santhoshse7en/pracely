// Filename hosts the journey rail composable plus the milestone enum/helpers.
@file:Suppress("MatchingDeclarationName")

package com.pracely.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pracely.domain.model.CanonicalStatus
import kotlin.math.roundToInt

/**
 * Five journey milestones users understand at a glance —
 * Package → Hub → Airport → Truck → Home. Compact mode is a quiet summary;
 * the vertical journey is the primary visualization.
 */
enum class JourneyMilestone(val label: String, val icon: ImageVector) {
    PICKED_UP("Picked up", Icons.Outlined.Inventory2),
    HUB("Hub", Icons.Outlined.Warehouse),
    AIRPORT("In flight", Icons.Outlined.Flight),
    OUT_FOR_DELIVERY("Local", Icons.Outlined.LocalShipping),
    DELIVERED("Home", Icons.Outlined.Home),
}

/** Maps canonical status onto the five-step journey; null when a bar doesn't apply. */
fun journeyStepIndex(status: CanonicalStatus): Int? = when (status) {
    CanonicalStatus.CREATED, CanonicalStatus.PICKED_UP -> 0
    CanonicalStatus.AT_HUB, CanonicalStatus.RESCHEDULED -> 1
    CanonicalStatus.IN_TRANSIT, CanonicalStatus.DELAYED, CanonicalStatus.REROUTED -> 2
    CanonicalStatus.OUT_FOR_DELIVERY, CanonicalStatus.FAILED, CanonicalStatus.EXCEPTION,
    CanonicalStatus.ATTEMPT_MISSED,
    -> 3
    CanonicalStatus.DELIVERED -> 4
    else -> null
}

@Composable
fun JourneyMilestoneRail(
    status: CanonicalStatus,
    accent: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val step = journeyStepIndex(status) ?: return
    val milestones = JourneyMilestone.entries
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (compact) 0.35f else 0.55f)
    val lastIndex = (milestones.size - 1).coerceAtLeast(1)
    val target = (step.toFloat() / lastIndex.toFloat()).coerceIn(0f, 1f)

    val progress = remember { Animatable(0f) }
    LaunchedEffect(target) {
        // Drive the truck to the new milestone — no spinner, just progress.
        progress.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 36.dp else 44.dp),
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val padPx = widthPx / (milestones.size * 2f)
            val travelPx = (widthPx - padPx * 2f).coerceAtLeast(1f)

            Canvas(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                val y = size.height / 2f
                val startX = padPx
                val endX = size.width - padPx
                drawLine(
                    color = track,
                    start = Offset(startX, y),
                    end = Offset(endX, y),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round,
                )
                val filledEnd = startX + travelPx * progress.value
                drawLine(
                    color = accent.copy(alpha = 0.85f),
                    start = Offset(startX, y),
                    end = Offset(filledEnd, y),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                milestones.forEachIndexed { index, milestone ->
                    val reached = index <= step
                    val current = index == step
                    val tint by animateColorAsState(
                        targetValue = when {
                            current -> accent
                            reached -> accent.copy(alpha = 0.85f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        animationSpec = tween(280),
                        label = "milestoneTint$index",
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (current) 1.12f else 1f,
                        animationSpec = tween(280),
                        label = "milestoneScale$index",
                    )
                    Icon(
                        imageVector = milestone.icon,
                        contentDescription = milestone.label,
                        tint = tint,
                        modifier = Modifier
                            .size(if (compact) 18.dp else 28.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                alpha = if (compact && !current && !reached) 0.45f else 1f
                            },
                    )
                }
            }

            // Package rides the rail — progress is the delight, not a loader.
            Icon(
                imageVector = Icons.Outlined.Inventory2,
                contentDescription = null,
                tint = accent.copy(alpha = if (compact) 0.85f else 1f),
                modifier = Modifier
                    .size(if (compact) 14.dp else 18.dp)
                    .align(Alignment.CenterStart)
                    .offset {
                        val x = padPx + travelPx * progress.value - with(density) { 7.dp.toPx() }
                        IntOffset(x.roundToInt(), with(density) { (-10).dp.roundToPx() })
                    },
            )
        }
        if (!compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                milestones.forEachIndexed { index, milestone ->
                    val current = index == step
                    Text(
                        text = milestone.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (current) {
                            accent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
