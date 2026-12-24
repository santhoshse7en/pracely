package com.pracely.android.ui.brand

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pracely.android.R
import com.pracely.core.ui.theme.LocalDarkTheme

/**
 * Official Pracely brand marks for in-app use.
 *
 * Prefer [PracelyBrandSymbol] for About heroes and in-app marks on Material
 * surfaces — full lockups live under `brand/logo/` for marketing, not APK.
 *
 * See `brand/README.md`. Launcher icons are separate (mark-only).
 */

/** Mark-only launcher glyph matched to the active app theme. */
@Composable
fun pracelyBrandMarkRes(): Int {
    return if (LocalDarkTheme.current) {
        R.drawable.ic_launcher_foreground_dark
    } else {
        R.drawable.ic_launcher_foreground_light
    }
}

/** Transparent symbol (no plate) — prefer this for About heroes and in-app marks. */
@Composable
fun pracelyBrandSymbolRes(): Int {
    return if (LocalDarkTheme.current) {
        R.drawable.pracely_symbol_dark
    } else {
        R.drawable.pracely_symbol_light
    }
}

@Composable
fun PracelyBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(pracelyBrandMarkRes()),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

/** Transparent brand symbol for floating heroes — no white/dark plate. */
@Composable
fun PracelyBrandSymbol(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    contentDescription: String? = "Pracely",
) {
    Image(
        painter = painterResource(pracelyBrandSymbolRes()),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}
