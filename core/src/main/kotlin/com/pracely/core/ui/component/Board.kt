package com.pracely.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.theme.LocalStatusColors
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.PracelyThemeTokens

/**
 * The arrivals board: one solid panel for the package that matters most. Use it once per
 * screen. Anything drawn inside gets status colors that are readable on it.
 */
@Composable
fun Board(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val board = PracelyThemeTokens.board
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoardCorner),
        color = board.surface,
        contentColor = board.ink,
    ) {
        CompositionLocalProvider(LocalStatusColors provides board.status, LocalContentColor provides board.ink) {
            Column(
                modifier = Modifier.padding(PracelySpacing.screen),
                verticalArrangement = Arrangement.spacedBy(PracelySpacing.md),
                content = content,
            )
        }
    }
}

/** The largest words on a screen: "Tomorrow", over "By 6 PM". */
@Composable
fun BoardHeadlineText(headline: String, detail: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = headline,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.titleMedium,
                color = PracelyThemeTokens.board.quiet,
            )
        }
    }
}

val BoardCorner = 24.dp
