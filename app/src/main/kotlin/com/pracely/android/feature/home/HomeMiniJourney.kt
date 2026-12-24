package com.pracely.android.feature.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.component.shipmentStatusColor
import com.pracely.core.ui.icon.PracelyIcons
import com.pracely.domain.journey.HomeJourneyMilestones
import com.pracely.domain.journey.JourneyMilestone
import com.pracely.domain.model.CanonicalStatus

/**
 * Signature home-card journey — outlined Pracely icons, never emoji.
 *
 * Delivery: Package → Hub → Airport → Truck → Home
 * Return:   Home → Truck → Hub → Package
 */
@Composable
fun MiniJourneyRail(
    status: CanonicalStatus,
    modifier: Modifier = Modifier,
) {
    val milestones = remember(status) { HomeJourneyMilestones.milestones(status) }
    val currentIndex = remember(status) { HomeJourneyMilestones.currentIndex(status) }
    val delivered = status == CanonicalStatus.DELIVERED

    val accent = shipmentStatusColor(status)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    val pulse = rememberInfiniteTransition(label = "deliveredPulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (delivered) 1.25f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "deliveredScale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        milestones.forEachIndexed { index, milestone ->
            val reached = index <= currentIndex
            val isFinal = index == milestones.lastIndex && delivered
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = milestone.icon(),
                    contentDescription = null,
                    tint = if (reached) accent else muted,
                    modifier = Modifier
                        .size(13.dp)
                        .then(if (isFinal) Modifier.scale(pulseScale) else Modifier),
                )
                if (index == currentIndex) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 6.dp)
                            .size(if (isFinal) 7.dp else 6.dp)
                            .scale(if (isFinal) pulseScale else 1f)
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
            if (index < milestones.lastIndex) {
                val filled = index < currentIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (filled) 3.dp else 1.dp)
                        .clip(CircleShape)
                        .background(if (filled) accent else track),
                )
            }
        }
    }
}

private fun JourneyMilestone.icon(): ImageVector = when (this) {
    JourneyMilestone.Package -> PracelyIcons.Package
    JourneyMilestone.Hub -> PracelyIcons.Hub
    JourneyMilestone.Airport -> PracelyIcons.Airport
    JourneyMilestone.Truck -> PracelyIcons.Truck
    JourneyMilestone.Home -> PracelyIcons.Delivered
}
