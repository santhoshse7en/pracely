package com.pracely.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Fixed semantic status colors — brand surfaces follow Material You dynamic color,
 * but status meaning must be stable regardless of wallpaper (DESIGN_TOKENS).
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

private val LightStatusColors = StatusColors(
    created = Color(0xFF546E7A),
    transit = Color(0xFF1E88E5),
    outForDelivery = Color(0xFFEF6C00),
    delivered = Color(0xFF2E7D32),
    delayed = Color(0xFFB26A00),
    failed = Color(0xFFC62828),
    exception = Color(0xFFD84315),
    returned = Color(0xFF6A1B9A),
    unknown = Color(0xFF607D8B),
    archived = Color(0xFF757575),
)

private val DarkStatusColors = StatusColors(
    created = Color(0xFF90A4AE),
    transit = Color(0xFF64B5F6),
    outForDelivery = Color(0xFFFFB74D),
    delivered = Color(0xFF81C784),
    delayed = Color(0xFFFFD54F),
    failed = Color(0xFFE57373),
    exception = Color(0xFFFF8A65),
    returned = Color(0xFFCE93D8),
    unknown = Color(0xFF90A4AE),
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

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F6E6A),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF4A6361),
    tertiary = Color(0xFF4B607C),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DB6AC),
    onPrimary = Color(0xFF003735),
    secondary = Color(0xFFB0CCCA),
    tertiary = Color(0xFFB3C8E8),
)

@Composable
fun PracelyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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
