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
    val xxl = 48.dp

    /** Minimum recommended touch target (Material accessibility). */
    val touchTarget = 48.dp

    /** Home / detail shipment cards — compact Material padding. */
    val cardPadding = sm
}
