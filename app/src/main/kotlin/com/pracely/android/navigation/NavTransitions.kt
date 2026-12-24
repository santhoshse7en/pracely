package com.pracely.android.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavBackStackEntry

/*
 * Material shared-axis motion: the old screen fades out while the new one slides a short way in.
 * Going back mirrors going forward, and Start/End flip for right-to-left languages.
 * Compose scales these with the system animator setting, so "Remove animations" makes them instant.
 */
private const val DURATION_MS = 300
private const val FADE_OUT_MS = 90
private const val SLIDE_FRACTION = 10

private typealias NavScope = AnimatedContentTransitionScope<NavBackStackEntry>

internal fun NavScope.slideFadeIn(towards: SlideDirection): EnterTransition =
    slideIntoContainer(
        towards = towards,
        animationSpec = tween(DURATION_MS, easing = FastOutSlowInEasing),
        initialOffset = { it / SLIDE_FRACTION },
    ) + fadeIn(
        tween(DURATION_MS - FADE_OUT_MS, delayMillis = FADE_OUT_MS, easing = LinearOutSlowInEasing),
    )

internal fun NavScope.slideFadeOut(towards: SlideDirection): ExitTransition =
    slideOutOfContainer(
        towards = towards,
        animationSpec = tween(DURATION_MS, easing = FastOutSlowInEasing),
        targetOffset = { it / SLIDE_FRACTION },
    ) + fadeOut(tween(FADE_OUT_MS, easing = FastOutLinearInEasing))
