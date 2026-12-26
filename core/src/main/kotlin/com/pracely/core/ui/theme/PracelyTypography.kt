package com.pracely.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pracely.core.R

/**
 * Quicksand is one variable file that starts at Light, so each weight has to be asked for.
 * [drawnAt] is the weight actually used, because Quicksand looks lighter than the phone's font.
 */
@OptIn(ExperimentalTextApi::class)
private fun quicksand(weight: FontWeight, drawnAt: FontWeight = weight) = Font(
    resId = R.font.quicksand,
    weight = weight,
    variationSettings = FontVariation.Settings(drawnAt, FontStyle.Normal),
)

private val Quicksand = FontFamily(
    quicksand(FontWeight.Medium),
    quicksand(FontWeight.SemiBold, drawnAt = FontWeight.Bold),
    quicksand(FontWeight.Bold),
)

private fun TextStyle.inQuicksand(weight: FontWeight? = fontWeight) =
    copy(fontFamily = Quicksand, fontWeight = weight)

/**
 * Material's sizes, with headings in the rounded font that matches the logo's lettering.
 * Titles name packages and sections, so they are SemiBold from the start.
 */
internal val PracelyTypography = Typography().run {
    copy(
        displayLarge = displayLarge.inQuicksand(),
        displayMedium = displayMedium.inQuicksand(),
        displaySmall = displaySmall.inQuicksand(),
        headlineLarge = headlineLarge.inQuicksand(),
        headlineMedium = headlineMedium.inQuicksand(),
        headlineSmall = headlineSmall.inQuicksand(FontWeight.SemiBold),
        titleLarge = titleLarge.inQuicksand(FontWeight.SemiBold),
        titleMedium = titleMedium.inQuicksand(FontWeight.SemiBold),
        titleSmall = titleSmall.inQuicksand(FontWeight.SemiBold),
        // Material spaces this one out for long reading; here it names rows and scans.
        bodyLarge = bodyLarge.copy(letterSpacing = 0.1.sp),
    )
}

/**
 * The same style in the phone's own font, for text at a heading's size that isn't a heading:
 * statuses, scans, places in a list, choices, controls and tracking numbers.
 */
fun TextStyle.inPhoneFont(): TextStyle = copy(fontFamily = FontFamily.Default)

/** Figures of equal width, so times and numbers line up and don't move as they change. */
fun TextStyle.withEvenFigures(): TextStyle = copy(fontFeatureSettings = "tnum")
