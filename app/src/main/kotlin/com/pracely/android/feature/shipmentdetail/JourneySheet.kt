package com.pracely.android.feature.shipmentdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.inPhoneFont
import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyStop

private val DotColumn = 28.dp

/** Under the map: the stops in order, the newest scan marked. */
@Composable
internal fun JourneySheet(
    path: JourneyPath,
    highlightIndex: Int,
    routeAccent: Color,
    replaying: Boolean,
    canReplay: Boolean,
    onReplay: () -> Unit,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PracelySpacing.screen)
            .padding(bottom = PracelySpacing.lg),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PracelySpacing.xs, Alignment.End),
        ) {
            // Replay moves the map, so it waits until there is one.
            if (canReplay) {
                TextButton(onClick = onReplay) {
                    Icon(
                        if (replaying) Icons.Outlined.Stop else Icons.Outlined.Replay,
                        contentDescription = null,
                        modifier = Modifier.padding(end = PracelySpacing.xs).size(18.dp),
                    )
                    Text(if (replaying) "Stop" else "Replay")
                }
            }
            TextButton(onClick = onOpenExternal) {
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.padding(end = PracelySpacing.xs).size(18.dp),
                )
                Text("Open in Maps")
            }
        }
        path.stops.forEachIndexed { index, stop ->
            StopRow(stop, isLit = index == highlightIndex, routeAccent)
        }
        Text(
            "Drawn from the courier's scans, not live GPS.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = PracelySpacing.md),
        )
    }
}

@Composable
private fun StopRow(stop: JourneyStop, isLit: Boolean, accent: Color) {
    val colors = MaterialTheme.colorScheme
    val isAhead = !stop.reached && !stop.isCurrent
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(DotColumn)) {
            Box(
                Modifier
                    .size(if (isLit) 14.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isLit -> accent
                            isAhead -> colors.outlineVariant
                            else -> colors.onSurfaceVariant
                        },
                    ),
            )
        }
        Text(
            stop.label,
            style = MaterialTheme.typography.bodyLarge.inPhoneFont(),
            color = if (isAhead) colors.onSurfaceVariant else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        val note = when {
            stop.isCurrent -> "Latest scan"
            isAhead -> "Ahead"
            else -> null
        }
        if (note != null) {
            Text(
                note,
                style = MaterialTheme.typography.bodyMedium,
                color = if (stop.isCurrent) accent else colors.onSurfaceVariant,
                modifier = Modifier.padding(start = PracelySpacing.sm),
            )
        }
    }
}
