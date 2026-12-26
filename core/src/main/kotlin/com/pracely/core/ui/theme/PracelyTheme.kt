package com.pracely.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Fixed semantic status colors — brand surfaces can follow wallpaper colors when the user opts in,
 * but status meaning must be stable regardless of wallpaper (DESIGN_SYSTEM.md).
 * Used as text on cards and tinted chips: StatusColorContrastTest keeps them at 4.5:1.
 */
@Immutable
data class StatusColors(
    val created: Color,
    val transit: Color,
    val outForDelivery: Color,
    val delivered: Color,
    val delayed: Color,
    val failed: Color,
    val exception: Color,
    val returned: Color,
    val unknown: Color,
    /** Archived shipments — always gray, never mixed with lifecycle status. */
    val archived: Color,
)

internal val LightStatusColors = StatusColors(
    created = Color(0xFF445963),
    transit = Color(0xFF115794),
    outForDelivery = Color(0xFF8B3F00),
    delivered = Color(0xFF246227),
    delayed = Color(0xFF695000),
    failed = Color(0xFFA12020),
    exception = Color(0xFF992F0F),
    returned = Color(0xFF6A1B9A),
    unknown = Color(0xFF445963),
    archived = Color(0xFF565656),
)

internal val DarkStatusColors = StatusColors(
    created = Color(0xFFA4B4BD),
    transit = Color(0xFF68B7F6),
    outForDelivery = Color(0xFFFFB74D),
    delivered = Color(0xFF81C784),
    delayed = Color(0xFFFFD54F),
    failed = Color(0xFFEC9B9B),
    exception = Color(0xFFFF9371),
    returned = Color(0xFFD39FDC),
    unknown = Color(0xFFA4B4BD),
    archived = Color(0xFFBDBDBD),
)

/**
 * The arrivals board: the one solid panel on a screen, for the package that matters most.
 * It is dark in both themes, so statuses on it always use the dark set.
 */
@Immutable
data class BoardColors(
    val surface: Color,
    val ink: Color,
    /** Supporting text. Still 4.5:1. */
    val quiet: Color,
    /** The part of a route still ahead, and rules. Never text. */
    val line: Color,
    val status: StatusColors,
)

internal val LightBoardColors = BoardColors(
    surface = Color(0xFF0D3B39),
    ink = Color(0xFFF3F8F6),
    quiet = Color(0xFFABC8C4),
    line = Color(0xFF5E8582),
    status = DarkStatusColors,
)

internal val DarkBoardColors = LightBoardColors.copy(
    surface = Color(0xFF143331),
    ink = Color(0xFFE9F1EF),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

val LocalBoardColors = staticCompositionLocalOf { LightBoardColors }

/** App dark-theme flag — prefer over surface luminance for brand asset selection. */
val LocalDarkTheme = staticCompositionLocalOf { false }

private val PracelyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

// Every role is set: anything left out falls back to Material's default purple.
private val LightColors = lightColorScheme(
    primary = Color(0xFF0F6E6A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBFEBE7),
    onPrimaryContainer = Color(0xFF00201E),
    inversePrimary = Color(0xFF80D5CF),
    secondary = Color(0xFF4A6361),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E5),
    onSecondaryContainer = Color(0xFF051F1E),
    tertiary = Color(0xFF4B607C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD3E4FF),
    onTertiaryContainer = Color(0xFF041C35),
    background = Color(0xFFF8FAF9),
    onBackground = Color(0xFF161D1C),
    surface = Color(0xFFF8FAF9),
    onSurface = Color(0xFF161D1C),
    surfaceVariant = Color(0xFFDAE5E3),
    onSurfaceVariant = Color(0xFF3F4948),
    surfaceTint = Color(0xFF0F6E6A),
    inverseSurface = Color(0xFF2B3231),
    inverseOnSurface = Color(0xFFECF2F0),
    outline = Color(0xFF6F7978),
    outlineVariant = Color(0xFFC8D0CE),
    surfaceBright = Color(0xFFF8FAF9),
    surfaceDim = Color(0xFFD6DBD9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4F3),
    surfaceContainer = Color(0xFFEBEFED),
    surfaceContainerHigh = Color(0xFFE4E9E7),
    surfaceContainerHighest = Color(0xFFDDE4E2),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DB6AC),
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF004440),
    onPrimaryContainer = Color(0xFFBFEBE7),
    inversePrimary = Color(0xFF0F6E6A),
    secondary = Color(0xFFB0CCCA),
    onSecondary = Color(0xFF1C3533),
    secondaryContainer = Color(0xFF273F3D),
    onSecondaryContainer = Color(0xFFCCE8E5),
    tertiary = Color(0xFFB3C8E8),
    onTertiary = Color(0xFF1C314B),
    tertiaryContainer = Color(0xFF334863),
    onTertiaryContainer = Color(0xFFD3E4FF),
    background = Color(0xFF0B1110),
    onBackground = Color(0xFFDDE4E2),
    surface = Color(0xFF0B1110),
    onSurface = Color(0xFFDDE4E2),
    surfaceVariant = Color(0xFF3F4948),
    onSurfaceVariant = Color(0xFFBEC9C7),
    surfaceTint = Color(0xFF4DB6AC),
    inverseSurface = Color(0xFFDDE4E2),
    inverseOnSurface = Color(0xFF2B3231),
    outline = Color(0xFF889391),
    outlineVariant = Color(0xFF33403E),
    surfaceBright = Color(0xFF343A3A),
    surfaceDim = Color(0xFF0B1110),
    surfaceContainerLowest = Color(0xFF060B0A),
    surfaceContainerLow = Color(0xFF131A19),
    surfaceContainer = Color(0xFF182020),
    surfaceContainerHigh = Color(0xFF212928),
    surfaceContainerHighest = Color(0xFF2B3433),
)

@Composable
fun PracelyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors
    val boardColors = when {
        colorScheme !== LightColors && colorScheme !== DarkColors -> wallpaperBoard(colorScheme, darkTheme)
        darkTheme -> DarkBoardColors
        else -> LightBoardColors
    }
    CompositionLocalProvider(
        LocalBoardColors provides boardColors,
        LocalStatusColors provides statusColors,
        LocalDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PracelyTypography,
            shapes = PracelyShapes,
            content = content,
        )
    }
}

/** The same dark panel in the wallpaper's hue. These roles keep their tone whatever the hue. */
private fun wallpaperBoard(scheme: ColorScheme, darkTheme: Boolean) = LightBoardColors.copy(
    surface = if (darkTheme) scheme.surfaceContainerHigh else scheme.inverseSurface,
    ink = if (darkTheme) scheme.onSurface else scheme.inverseOnSurface,
    quiet = if (darkTheme) scheme.onSurfaceVariant else scheme.surfaceDim,
    line = scheme.outline,
)

object PracelyThemeTokens {
    val board: BoardColors
        @Composable
        get() = LocalBoardColors.current

    val status: StatusColors
        @Composable
        get() = LocalStatusColors.current
}
