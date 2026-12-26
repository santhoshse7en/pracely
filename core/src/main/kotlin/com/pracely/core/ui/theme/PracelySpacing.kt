package com.pracely.core.ui.theme

import androidx.compose.ui.unit.dp

/**
 * 8dp grid spacing — use with MaterialTheme, not hard-coded magic numbers.
 */
object PracelySpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp

    /** Space between a screen's edge and its content. */
    val screen = 20.dp

    /** The date column on the board and the line on a package, so both start text at the same place. */
    val leadingColumn = 64.dp

    /** Text stays readable on wide screens: nothing in a single column grows past this. */
    val readableWidth = 640.dp

    /** From this width the board and the open package sit side by side. */
    val twoPaneWidth = 840.dp

    /** Minimum recommended touch target (Material accessibility). */
    val touchTarget = 48.dp
}
