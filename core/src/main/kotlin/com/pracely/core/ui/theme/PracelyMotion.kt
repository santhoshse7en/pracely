package com.pracely.core.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

/**
 * The app's only animation timings. Springs, so a change of mind mid-way carries on from where
 * things are. Android's "Remove animations" setting makes all of them instant.
 */
object PracelyMotion {

    /** Position and size. Settles with almost no bounce: a board, not a toy. */
    fun <T> spatial(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = 500f, visibilityThreshold = visibilityThreshold)

    /** A whole screen or a long distance. */
    fun <T> spatialSlow(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = 260f, visibilityThreshold = visibilityThreshold)

    /** Color and opacity, which must never overshoot. */
    fun <T> effects(): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1_600f)
}
