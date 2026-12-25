package com.pracely.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity

private const val LARGE_TEXT_SCALE = 1.3f

/** True when the user's text size is too big for side-by-side controls. */
@Composable
@ReadOnlyComposable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > LARGE_TEXT_SCALE
