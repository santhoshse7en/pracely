package com.pracely.android.ui.brand

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Where the pin's tip sits in the symbol image, as a fraction of its square box.
private val PinTip = Offset(0.5f, 0.93f)

private const val STOP_POSITION = 0.55f

/**
 * The brand symbol dropped on a delivery route: a solid line for the distance covered and
 * dashes for the rest. Decorative, so screen readers skip it.
 */
@Composable
fun PracelyRouteArt(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 128.dp,
) {
    val line = MaterialTheme.colorScheme.primary
    val page = MaterialTheme.colorScheme.background
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                val symbol = symbolSize.toPx()
                val tip = Offset(
                    x = size.width / 2 + (PinTip.x - 0.5f) * symbol,
                    y = size.height / 2 + (PinTip.y - 0.5f) * symbol,
                )
                val covered = routeFrom(tip, endX = 0f, endY = tip.y - symbol * 0.35f, dip = symbol * 0.25f)
                val ahead = routeFrom(tip, endX = size.width, endY = tip.y - symbol * 0.6f, dip = symbol * 0.15f)
                val stops = listOf(covered, ahead).map { it.pointAt(STOP_POSITION) }
                // Both ends fade out, so the route seems to carry on past the screen.
                val fade = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.2f to line,
                    0.8f to line,
                    1f to Color.Transparent,
                )
                val width = 3.dp.toPx()
                val solid = Stroke(width = width, cap = StrokeCap.Round)
                val dashed = Stroke(
                    width = width,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 8.dp.toPx())),
                )
                val stopRadius = 6.dp.toPx()
                onDrawBehind {
                    drawPath(covered, fade, style = solid)
                    drawPath(ahead, fade, alpha = 0.6f, style = dashed)
                    stops.forEach { stop ->
                        drawCircle(page, stopRadius, stop)
                        drawCircle(line, stopRadius, stop, style = solid)
                    }
                }
            },
    ) {
        PracelyBrandSymbol(size = symbolSize, contentDescription = null)
    }
}

/** "Track simply. Stay private.", with the promise in the brand color. */
@Composable
fun PracelyTagline(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            append("Track simply. ")
            withStyle(SpanStyle(color = accent)) { append("Stay private.") }
        },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/** Leaves the pin level, dips under the symbol, then climbs to the edge. */
private fun routeFrom(tip: Offset, endX: Float, endY: Float, dip: Float): Path {
    val run = endX - tip.x
    return Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(tip.x + run * 0.45f, tip.y + dip, tip.x + run * 0.6f, endY, endX, endY)
    }
}

private fun Path.pointAt(fraction: Float): Offset {
    val measure = PathMeasure()
    measure.setPath(this, forceClosed = false)
    return measure.getPosition(measure.length * fraction)
}
