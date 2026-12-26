package com.pracely.android.feature.shipmentdetail

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.pracely.android.feature.packages.packageStatusColor
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.SectionHeading
import com.pracely.core.ui.component.shipmentStatusColor
import com.pracely.core.ui.theme.PracelyMotion
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.inPhoneFont
import com.pracely.core.ui.theme.isLargeText
import com.pracely.core.ui.theme.withEvenFigures

/** Enough to see where it is and where it came from. */
private const val SCANS_SHOWN = 4

private val TimeColumn = 76.dp
private val LineColumn = 28.dp
private val StopCenter = 24.dp

/** Where it goes next, where it is, and every place it has been, newest first on one line. */
internal fun LazyListScope.packageJourney(
    facts: PackageFacts,
    showAll: Boolean,
    onShowAll: () -> Unit,
    onOpenMap: () -> Unit,
) {
    val scans = scanLines(facts.eventsNewestFirst)
    if (scans.isEmpty()) {
        if (!facts.websiteOnly) item(key = "no-scans") { ReadableColumn { NoScansYet(facts.courierName) } }
        return
    }
    item(key = "journey-heading") {
        ReadableColumn {
            SectionHeading(
                if (facts.path.isReturnJourney) "Way back" else "Journey",
                Modifier.padding(start = PracelySpacing.screen, end = PracelySpacing.xs),
                top = PracelySpacing.xs,
                trailing = {
                    if (facts.path.hasPlottableStops) TextButton(onClick = onOpenMap) { Text("See on map") }
                },
            )
        }
    }
    nextStop(facts)?.let { next ->
        item(key = "next-stop") { JourneyItem { NextStopRow(next) } }
    }
    val shown = if (showAll || scans.size <= SCANS_SHOWN + 1) scans else scans.take(SCANS_SHOWN)
    val hidden = scans.size - shown.size
    items(shown, key = { "scan-${it.index}" }) { scan ->
        JourneyItem {
            ScanRow(
                scan = scan,
                color = if (scan.index == 0) {
                    packageStatusColor(facts.shipment, plain = MaterialTheme.colorScheme.primary)
                } else {
                    scanColor(scan)
                },
                hasLineAbove = scan.index > 0 || nextStop(facts) != null,
                hasLineBelow = scan.index < scans.lastIndex,
            )
        }
    }
    if (hidden > 0) {
        item(key = "more-scans") {
            JourneyItem {
                TextButton(
                    onClick = onShowAll,
                    modifier = Modifier.padding(start = PracelySpacing.xs),
                ) { Text("Show $hidden earlier updates") }
            }
        }
    }
}

@Composable
private fun LazyItemScope.JourneyItem(content: @Composable () -> Unit) {
    ReadableColumn(
        Modifier.animateItem(PracelyMotion.effects(), PracelyMotion.spatial(), PracelyMotion.effects()),
        content,
    )
}

@Composable
private fun NoScansYet(courierName: String) {
    Column(Modifier.padding(horizontal = PracelySpacing.screen)) {
        SectionHeading("Journey")
        Text(
            "Nothing yet. Every place it passes shows up here once $courierName scans it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NextStopRow(next: String) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val ring = MaterialTheme.colorScheme.outline
    StopRow(
        leading = {},
        rail = { Rail(line, ring, above = false, below = true, stop = Stop.AHEAD) },
    ) {
        Text(
            "Next: $next",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ScanRow(scan: ScanLine, color: Color, hasLineAbove: Boolean, hasLineBelow: Boolean) {
    var showOriginal by rememberSaveable { mutableStateOf(false) }
    val isLatest = scan.index == 0
    val stacked = isLargeText()
    val toggle = if (scan.original == null) {
        Modifier
    } else {
        Modifier.clickable(
            role = Role.Button,
            onClickLabel = if (showOriginal) "Hide the courier's words" else "Show the courier's words",
        ) { showOriginal = !showOriginal }
    }
    StopRow(
        modifier = toggle.semantics(mergeDescendants = true) {},
        leading = { if (!stacked) ScanTime(scan) },
        rail = {
            Rail(
                line = MaterialTheme.colorScheme.outlineVariant,
                color = color,
                above = hasLineAbove,
                below = hasLineBelow,
                stop = if (isLatest) Stop.NOW else Stop.PASSED,
            )
        },
        trailing = {
            if (scan.original != null) {
                Icon(
                    if (showOriginal) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        if (stacked) {
            Text(
                listOfNotNull(scan.day, scan.time).joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            scan.title,
            style = if (isLatest) {
                MaterialTheme.typography.titleMedium.inPhoneFont()
            } else {
                MaterialTheme.typography.bodyLarge
            },
        )
        scan.subtitle?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (showOriginal && scan.original != null) {
            Text(
                "Courier's words: ${scan.original}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = PracelySpacing.xxs),
            )
        }
    }
}

@Composable
private fun ScanTime(scan: ScanLine) {
    Column {
        if (scan.startsDay) {
            Text(
                scan.day,
                style = MaterialTheme.typography.labelLarge.inPhoneFont(),
                fontWeight = FontWeight.SemiBold,
            )
        }
        scan.time?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium.withEvenFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun scanColor(scan: ScanLine): Color =
    if (scan.isSetback) shipmentStatusColor(scan.status) else MaterialTheme.colorScheme.onSurfaceVariant

private enum class Stop { AHEAD, NOW, PASSED }

/** The piece of line beside one row. */
private class Rail(val line: Color, val color: Color, val above: Boolean, val below: Boolean, val stop: Stop)

/** Time, line and text side by side. The line is drawn behind so it joins up between rows. */
@Composable
private fun StopRow(
    leading: @Composable () -> Unit,
    rail: @Composable () -> Rail,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
    text: @Composable () -> Unit,
) {
    val timeColumn: Dp = if (isLargeText()) 0.dp else TimeColumn
    val piece = rail()
    val background = MaterialTheme.colorScheme.surface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val along = (PracelySpacing.screen + timeColumn + LineColumn / 2 - PracelySpacing.xxs).toPx()
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - along else along
                val stop = Offset(x, StopCenter.toPx())
                val width = 2.dp.toPx()
                if (piece.above) drawLine(piece.line, Offset(x, 0f), stop, width)
                if (piece.below) drawLine(piece.line, stop, Offset(x, size.height), width)
                when (piece.stop) {
                    Stop.AHEAD -> {
                        drawCircle(background, 5.dp.toPx(), stop)
                        drawCircle(piece.color, 5.dp.toPx(), stop, style = Stroke(width))
                    }
                    Stop.NOW -> {
                        drawCircle(background, 10.dp.toPx(), stop)
                        drawCircle(piece.color, 7.dp.toPx(), stop)
                    }
                    Stop.PASSED -> {
                        drawCircle(background, 6.dp.toPx(), stop)
                        drawCircle(piece.color, 4.dp.toPx(), stop)
                    }
                }
            }
            .animateContentSize(PracelyMotion.spatial())
            .heightIn(min = PracelySpacing.touchTarget)
            .padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.sm),
    ) {
        if (timeColumn > 0.dp) Column(Modifier.width(timeColumn)) { leading() }
        Column(
            Modifier
                .weight(1f)
                .padding(start = LineColumn, end = PracelySpacing.xs),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) { text() }
        trailing()
    }
}
