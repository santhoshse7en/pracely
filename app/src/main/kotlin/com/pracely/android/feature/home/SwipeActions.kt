package com.pracely.android.feature.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** One tappable button revealed behind a swiped card. */
data class SwipeAction(
    val icon: ImageVector,
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    /** What a screen reader calls it, where the short label is unclear on its own. */
    val spokenLabel: String = label,
    val onClick: () -> Unit,
)

/** Swiping is out of reach with a screen reader, so the same actions go in its actions menu. */
fun Modifier.swipeActionsForScreenReader(actions: List<SwipeAction>): Modifier = semantics {
    customActions = actions.map { action ->
        CustomAccessibilityAction(action.spokenLabel) {
            action.onClick()
            true
        }
    }
}

/**
 * Progressive iOS Mail-style reveal on the trailing (left-swipe) side:
 * little → favorite, more → delete, full swipe past the commit threshold →
 * delete fires immediately.
 */
enum class SwipeRevealValue {
    LeadingRevealed,
    Centered,
    TrailingPeek, // favorite only
    TrailingActions, // favorite + delete
    TrailingCommit, // past the point of no return
}

private val ACTION_WIDTH = 76.dp
private val COMMIT_EXTRA = 56.dp

/**
 * Apple-style swipe row with progressive trailing reveal and full-swipe commit.
 * Leading rail (right swipe) keeps multi-action buttons. Trailing (left swipe)
 * peeks Favorite first, then expands Delete; dragging past the commit anchor
 * triggers [onTrailingFullSwipe] and springs shut.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeActionsRow(
    leadingActions: List<SwipeAction>,
    trailingPeek: SwipeAction?,
    trailingDestructive: SwipeAction?,
    closeSignal: Boolean,
    onOpened: () -> Unit,
    onTrailingFullSwipe: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable (isOpen: Boolean, requestClose: () -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val leadingWidthPx = with(density) { (ACTION_WIDTH * leadingActions.size).toPx() }
    val peekWidthPx = with(density) { if (trailingPeek != null) ACTION_WIDTH.toPx() else 0f }
    val actionsWidthPx = with(density) {
        val count = listOfNotNull(trailingPeek, trailingDestructive).size
        (ACTION_WIDTH * count).toPx()
    }
    val commitWidthPx = with(density) { actionsWidthPx + COMMIT_EXTRA.toPx() }

    val dragState = remember(leadingWidthPx, peekWidthPx, actionsWidthPx, commitWidthPx) {
        AnchoredDraggableState(
            initialValue = SwipeRevealValue.Centered,
            anchors = DraggableAnchors {
                if (leadingWidthPx > 0f) {
                    SwipeRevealValue.LeadingRevealed at leadingWidthPx
                }
                SwipeRevealValue.Centered at 0f
                if (peekWidthPx > 0f) {
                    SwipeRevealValue.TrailingPeek at -peekWidthPx
                }
                if (actionsWidthPx > peekWidthPx) {
                    SwipeRevealValue.TrailingActions at -actionsWidthPx
                }
                if (onTrailingFullSwipe != null && commitWidthPx > actionsWidthPx) {
                    SwipeRevealValue.TrailingCommit at -commitWidthPx
                }
            },
            positionalThreshold = { distance -> distance * 0.45f },
            velocityThreshold = { with(density) { 140.dp.toPx() } },
            snapAnimationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            decayAnimationSpec = exponentialDecay(),
        )
    }

    val requestClose: () -> Unit = {
        scope.launch { dragState.animateTo(SwipeRevealValue.Centered) }
    }

    LaunchedEffect(dragState) {
        snapshotFlow { dragState.settledValue }
            .distinctUntilChanged()
            .collect { value ->
                when (value) {
                    SwipeRevealValue.Centered -> Unit
                    SwipeRevealValue.TrailingCommit -> {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTrailingFullSwipe?.invoke()
                        dragState.animateTo(SwipeRevealValue.Centered)
                    }
                    else -> {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpened()
                    }
                }
            }
    }
    LaunchedEffect(closeSignal) {
        if (closeSignal && dragState.settledValue != SwipeRevealValue.Centered) {
            dragState.animateTo(SwipeRevealValue.Centered)
        }
    }

    val offset = dragState.requireOffset()
    val isOpen = dragState.settledValue != SwipeRevealValue.Centered

    // While dragging past actions, stretch the delete rail so it feels like iOS.
    val trailingStretch = if (offset < -actionsWidthPx && actionsWidthPx > 0f) {
        abs(offset) - actionsWidthPx
    } else {
        0f
    }

    Box(modifier = modifier) {
        if (offset > 0f && leadingActions.isNotEmpty()) {
            ActionRail(
                actions = leadingActions,
                alignment = Alignment.CenterStart,
                onAction = { action ->
                    requestClose()
                    action.onClick()
                },
                modifier = Modifier.matchParentSize(),
            )
        }
        if (offset < 0f && (trailingPeek != null || trailingDestructive != null)) {
            TrailingRail(
                peek = trailingPeek,
                destructive = trailingDestructive,
                stretchPx = trailingStretch,
                commitReady = abs(offset) >= commitWidthPx * 0.85f,
                onAction = { action ->
                    requestClose()
                    action.onClick()
                },
                modifier = Modifier.matchParentSize(),
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                .anchoredDraggable(dragState, Orientation.Horizontal),
        ) {
            content(isOpen, requestClose)
        }
    }
}

@Composable
private fun ActionRail(
    actions: List<SwipeAction>,
    alignment: Alignment,
    onAction: (SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.clip(MaterialTheme.shapes.extraLarge), contentAlignment = alignment) {
        Row(modifier = Modifier.fillMaxHeight()) {
            actions.forEach { action ->
                ActionCell(
                    action = action,
                    width = ACTION_WIDTH,
                    onClick = { onAction(action) },
                )
            }
        }
    }
}

@Composable
private fun TrailingRail(
    peek: SwipeAction?,
    destructive: SwipeAction?,
    stretchPx: Float,
    commitReady: Boolean,
    onAction: (SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.clip(MaterialTheme.shapes.extraLarge), contentAlignment = Alignment.CenterEnd) {
        Row(modifier = Modifier.fillMaxHeight()) {
            if (peek != null) {
                ActionCell(
                    action = peek,
                    width = ACTION_WIDTH,
                    onClick = { onAction(peek) },
                )
            }
            if (destructive != null) {
                val stretchDp = with(LocalDensity.current) { stretchPx.toDp() }
                ActionCell(
                    action = destructive.copy(
                        label = if (commitReady) "Release" else destructive.label,
                    ),
                    width = ACTION_WIDTH + stretchDp,
                    onClick = { onAction(destructive) },
                )
            }
        }
    }
}

@Composable
private fun ActionCell(
    action: SwipeAction,
    width: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(action.containerColor)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = action.label,
            tint = action.contentColor,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall,
            color = action.contentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
