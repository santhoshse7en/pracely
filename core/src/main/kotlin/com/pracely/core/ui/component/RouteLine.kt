package com.pracely.core.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.theme.PracelyMotion
import com.pracely.domain.arrivals.DeliveryStep

/**
 * The delivery as a transit line with four stops: solid behind, thin ahead, one filled stop
 * for now. [reached] is null when the package hasn't been picked up.
 */
@Composable
fun RouteLine(
    reached: DeliveryStep?,
    color: Color,
    ahead: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val steps = DeliveryStep.entries
    val position by animateFloatAsState(
        targetValue = reached?.ordinal?.toFloat() ?: 0f,
        animationSpec = PracelyMotion.spatialSlow(),
        label = "route position",
    )
    val description = when (reached) {
        null -> "No scans yet"
        else -> "Step ${reached.ordinal + 1} of ${steps.size}: ${reached.label}"
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
            .semantics { contentDescription = description },
    ) {
        val ring = 7.dp.toPx()
        val dot = 3.5.dp.toPx()
        val last = steps.lastIndex
        val mirrored = layoutDirection == LayoutDirection.Rtl
        fun x(index: Float): Float {
            val along = ring + (size.width - 2 * ring) * (index / last)
            return if (mirrored) size.width - along else along
        }
        fun at(index: Float) = Offset(x(index), center.y)

        drawLine(ahead, at(0f), at(last.toFloat()), strokeWidth = 2.dp.toPx())
        val now = position.coerceIn(0f, last.toFloat())
        if (reached != null && now > 0f) {
            drawLine(color, at(0f), at(now), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        }
        steps.forEach { step ->
            val passed = reached != null && step.ordinal <= now
            if (passed) {
                drawCircle(color, dot, at(step.ordinal.toFloat()))
            } else {
                drawCircle(background, dot, at(step.ordinal.toFloat()))
                drawCircle(ahead, dot, at(step.ordinal.toFloat()), style = Stroke(2.dp.toPx()))
            }
        }
        if (reached != null) {
            drawCircle(background, ring, at(now))
            drawCircle(color, ring - 1.5.dp.toPx(), at(now))
        }
    }
}
