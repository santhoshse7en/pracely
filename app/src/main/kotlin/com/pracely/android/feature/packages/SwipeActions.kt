package com.pracely.android.feature.packages

import androidx.compose.animation.core.exponentialDecay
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.pracely.core.ui.theme.PracelyMotion
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sign

/** One tappable button revealed behind a swiped row. */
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

enum class SwipeRevealValue {
    LeadingRevealed,
    Centered,
    TrailingPeek, // the main action only
    TrailingActions, // both
    TrailingCommit, // far enough to run the main action on release
}

private val ACTION_WIDTH = 76.dp
private val COMMIT_EXTRA = 56.dp

/**
 * A row with actions behind both edges. Swiping left shows [trailingMain] first, then
 * [trailingMore]; swiping all the way runs [trailingMain], so it must be safe to do by accident.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeActionsRow(
    leadingActions: List<SwipeAction>,
    trailingMain: SwipeAction,
    trailingMore: SwipeAction,
    closeSignal: Boolean,
    onOpened: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (isOpen: Boolean, requestClose: () -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val leadingWidthPx = with(density) { (ACTION_WIDTH * leadingActions.size).toPx() }
    val peekWidthPx = with(density) { ACTION_WIDTH.toPx() }
    val actionsWidthPx = with(density) { (ACTION_WIDTH * 2).toPx() }
    val commitWidthPx = with(density) { actionsWidthPx + COMMIT_EXTRA.toPx() }

    val dragState = remember(leadingWidthPx, commitWidthPx) {
        AnchoredDraggableState(
            initialValue = SwipeRevealValue.Centered,
            anchors = DraggableAnchors {
                if (leadingWidthPx > 0f) {
                    SwipeRevealValue.LeadingRevealed at leadingWidthPx
                }
                SwipeRevealValue.Centered at 0f
                SwipeRevealValue.TrailingPeek at -peekWidthPx
                SwipeRevealValue.TrailingActions at -actionsWidthPx
                SwipeRevealValue.TrailingCommit at -commitWidthPx
            },
            positionalThreshold = { distance -> distance * 0.45f },
            velocityThreshold = { with(density) { 140.dp.toPx() } },
            snapAnimationSpec = PracelyMotion.spatial(),
            decayAnimationSpec = exponentialDecay(),
        )
    }

    val requestClose: () -> Unit = {
        scope.launch { dragState.animateTo(SwipeRevealValue.Centered) }
    }

    val currentMain by rememberUpdatedState(trailingMain)
    LaunchedEffect(dragState) {
        snapshotFlow { dragState.settledValue }
            .distinctUntilChanged()
            .collect { value ->
                when (value) {
                    SwipeRevealValue.Centered -> Unit
                    SwipeRevealValue.TrailingCommit -> {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentMain.onClick()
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

    val isOpen = dragState.settledValue != SwipeRevealValue.Centered

    // Derived, so a drag moves the row without recomposing it on every frame.
    val side by remember(dragState) { derivedStateOf { dragState.requireOffset().sign } }
    val commitReady by remember(dragState) {
        derivedStateOf { dragState.requireOffset() <= -commitWidthPx * 0.85f }
    }
    // Past both actions, the main one grows to show it will run.
    val trailingStretch by remember(dragState) {
        derivedStateOf { (-dragState.requireOffset() - actionsWidthPx).coerceAtLeast(0f) }
    }

    Box(modifier = modifier) {
        if (side > 0f && leadingActions.isNotEmpty()) {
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
        if (side < 0f) {
            TrailingRail(
                main = trailingMain,
                more = trailingMore,
                stretchPx = trailingStretch,
                commitReady = commitReady,
                onAction = { action ->
                    requestClose()
                    action.onClick()
                },
                modifier = Modifier.matchParentSize(),
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(dragState.requireOffset().roundToInt(), 0) }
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
    Box(modifier = modifier, contentAlignment = alignment) {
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
    main: SwipeAction,
    more: SwipeAction,
    stretchPx: Float,
    commitReady: Boolean,
    onAction: (SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
        Row(modifier = Modifier.fillMaxHeight()) {
            ActionCell(action = more, width = ACTION_WIDTH, onClick = { onAction(more) })
            val stretch = with(LocalDensity.current) { stretchPx.toDp() }
            ActionCell(
                action = if (commitReady) main.copy(label = "Release") else main,
                width = ACTION_WIDTH + stretch,
                onClick = { onAction(main) },
            )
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
            contentDescription = null,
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
