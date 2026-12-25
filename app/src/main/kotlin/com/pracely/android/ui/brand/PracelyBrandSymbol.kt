package com.pracely.android.ui.brand

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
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

/** The mark beside the name, for a top bar. */
@Composable
fun PracelyLogo(height: Dp, contentDescription: String?, modifier: Modifier = Modifier) {
    BrandDrawing(R.drawable.ic_pracely_logo, height, contentDescription, modifier)
}

/** The name in the logo's lettering, for places that already show the mark. */
@Composable
fun PracelyWordmark(height: Dp, contentDescription: String?, modifier: Modifier = Modifier) {
    BrandDrawing(R.drawable.ic_pracely_wordmark, height, contentDescription, modifier)
}

@Composable
private fun BrandDrawing(
    @DrawableRes drawing: Int,
    height: Dp,
    contentDescription: String?,
    modifier: Modifier,
) {
    val painter = painterResource(drawing)
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .height(height)
            .aspectRatio(painter.intrinsicSize.let { it.width / it.height }, matchHeightConstraintsFirst = true),
    )
}
