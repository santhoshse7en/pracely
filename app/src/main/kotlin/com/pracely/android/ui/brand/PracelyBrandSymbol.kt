package com.pracely.android.ui.brand

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pracely.core.R

/**
 * The Pracely mark in the theme's primary color. It always sits beside the name or a heading,
 * so screen readers skip it. See `brand/README.md`.
 */
@Composable
fun PracelyBrandSymbol(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
) {
    Icon(
        painter = painterResource(R.drawable.ic_pracely_mark),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(size),
    )
}
