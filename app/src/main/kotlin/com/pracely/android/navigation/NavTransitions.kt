package com.pracely.android.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import com.pracely.core.ui.theme.PracelyMotion

/*
 * The new screen slides a short way in while the old one fades. Going back mirrors going forward,
 * and Start/End flip for right-to-left languages. Springs, so going back mid-way turns around
 * from where the screens are, and "Remove animations" makes them instant.
 */
private const val SLIDE_FRACTION = 10

private typealias NavScope = AnimatedContentTransitionScope<NavBackStackEntry>

internal fun NavScope.slideFadeIn(towards: SlideDirection): EnterTransition =
    slideIntoContainer(
        towards = towards,
        animationSpec = PracelyMotion.spatial(IntOffset.VisibilityThreshold),
        initialOffset = { it / SLIDE_FRACTION },
    ) + fadeIn(PracelyMotion.effects())

internal fun NavScope.slideFadeOut(towards: SlideDirection): ExitTransition =
    slideOutOfContainer(
        towards = towards,
        animationSpec = PracelyMotion.spatial(IntOffset.VisibilityThreshold),
        targetOffset = { it / SLIDE_FRACTION },
    ) + fadeOut(PracelyMotion.effects())
