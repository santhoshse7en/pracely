package com.pracely.android

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Leaving a screen must always land on a visible screen, even mid-transition. */
@RunWith(AndroidJUnit4::class)
class NavigationTransitionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun back_showsHome() {
        repeat(3) {
            composeRule.onNodeWithContentDescription("Settings").performClick()
            composeRule.onNodeWithContentDescription("Back").performClick()
            assertHomeIsVisible()
        }
    }

    @Test
    fun doubleTapOnBack_keepsHome() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.mainClock.advanceTimeBy(MID_TRANSITION_MS)
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.mainClock.autoAdvance = true
        assertHomeIsVisible()
    }

    @Test
    fun backDuringEnterTransition_showsHome() {
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.mainClock.advanceTimeBy(MID_TRANSITION_MS)
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.mainClock.autoAdvance = true
        assertHomeIsVisible()
    }

    /** Existing in the tree is not enough: a screen stuck at alpha 0 still exists. */
    private fun assertHomeIsVisible() {
        composeRule.onNodeWithText("Deliveries").assertExists()
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        val colors = buildSet {
            for (y in 0 until pixels.height step SAMPLE_STEP) {
                for (x in 0 until pixels.width step SAMPLE_STEP) add(pixels[x, y])
            }
        }
        assertThat(colors.size).isGreaterThan(MIN_COLORS)
    }

    private companion object {
        const val MID_TRANSITION_MS = 100L
        const val SAMPLE_STEP = 4
        const val MIN_COLORS = 20
    }
}
