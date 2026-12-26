package com.pracely.android.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.component.PracelyEmptyState
import com.pracely.core.ui.theme.PracelySpacing

@Composable
internal fun isWideEnoughForTwoPanes(): Boolean {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() } >= PracelySpacing.twoPaneWidth
}

/** The board and a package side by side. Each keeps clear only of the screen edges it touches. */
@Composable
internal fun TwoPanes(start: @Composable () -> Unit, end: @Composable () -> Unit) {
    val edges = WindowInsets.safeDrawing
    Surface {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(BoardPaneWidth).consumeWindowInsets(edges.only(WindowInsetsSides.End))) { start() }
            VerticalDivider(Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.weight(1f).consumeWindowInsets(edges.only(WindowInsetsSides.Start))) { end() }
        }
    }
}

@Composable
internal fun NoPackageOpen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        PracelyEmptyState(title = "No package open", message = "Tap one on the left to see its journey here.")
    }
}

private val BoardPaneWidth = 400.dp
