package com.pracely.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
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

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

/** App dark-theme flag — prefer over surface luminance for brand asset selection. */
val LocalDarkTheme = staticCompositionLocalOf { false }

private val PracelyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp),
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
    background = Color(0xFFF4FBF9),
    onBackground = Color(0xFF161D1C),
    surface = Color(0xFFF4FBF9),
    onSurface = Color(0xFF161D1C),
    surfaceVariant = Color(0xFFDAE5E3),
    onSurfaceVariant = Color(0xFF3F4948),
    surfaceTint = Color(0xFF0F6E6A),
    inverseSurface = Color(0xFF2B3231),
    inverseOnSurface = Color(0xFFECF2F0),
    outline = Color(0xFF6F7978),
    outlineVariant = Color(0xFFBEC9C7),
    surfaceBright = Color(0xFFF4FBF9),
    surfaceDim = Color(0xFFD5DBDA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5F3),
    surfaceContainer = Color(0xFFE9EFED),
    surfaceContainerHigh = Color(0xFFE3E9E8),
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
    background = Color(0xFF0E1514),
    onBackground = Color(0xFFDDE4E2),
    surface = Color(0xFF0E1514),
    onSurface = Color(0xFFDDE4E2),
    surfaceVariant = Color(0xFF3F4948),
    onSurfaceVariant = Color(0xFFBEC9C7),
    surfaceTint = Color(0xFF4DB6AC),
    inverseSurface = Color(0xFFDDE4E2),
    inverseOnSurface = Color(0xFF2B3231),
    outline = Color(0xFF889391),
    outlineVariant = Color(0xFF3F4948),
    surfaceBright = Color(0xFF343A3A),
    surfaceDim = Color(0xFF0E1514),
    surfaceContainerLowest = Color(0xFF090F0F),
    surfaceContainerLow = Color(0xFF161D1C),
    surfaceContainer = Color(0xFF1A2120),
    surfaceContainerHigh = Color(0xFF252B2A),
    surfaceContainerHighest = Color(0xFF2F3635),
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
    CompositionLocalProvider(
        LocalStatusColors provides statusColors,
        LocalDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography(),
            shapes = PracelyShapes,
            content = content,
        )
    }
}

object PracelyThemeTokens {
    val status: StatusColors
        @Composable
        get() = LocalStatusColors.current
}
