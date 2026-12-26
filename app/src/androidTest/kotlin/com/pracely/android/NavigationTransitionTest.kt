package com.pracely.android

import android.Manifest
import android.os.Build
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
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

    @Test
    fun backAfterSavingAPackage_showsHome() {
        savePackage()
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertHomeIsVisible()
    }

    @Test
    fun systemBackAfterSavingAPackage_showsHome() {
        savePackage()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        assertHomeIsVisible()
    }

    /** Leaves the new package's detail screen open. */
    private fun savePackage() {
        composeRule.dismissCopiedNumber()
        composeRule.onNodeWithTag("fab_track").performClick()
        composeRule.onNodeWithText("Tracking number").performTextInput(TEST_NUMBER)
        composeRule.onNodeWithText("Track package").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Tap to copy", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Saving asks for this on Android 13+, and the system dialog would cover the app. */
    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
            composeRule.activity.packageName,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    /** Adding a number that is already saved returns its id, so this removes the test's package. */
    @After
    fun removeTestPackage() = runBlocking {
        val repository = composeRule.activity.writeRepository
        val saved = repository.addShipment(TrackingNumber(TEST_NUMBER), CourierId.Delhivery)
        if (saved is Outcome.Success) repository.deleteShipment(saved.value)
        Unit
    }

    /** Existing in the tree is not enough: a screen stuck at alpha 0 still exists. */
    private fun assertHomeIsVisible() {
        composeRule.onNodeWithContentDescription("Search packages").assertExists()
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
        const val TIMEOUT_MS = 5_000L

        /** Made up; 15 digits is recognized as Delhivery without asking. */
        const val TEST_NUMBER = "100000000000009"
    }
}
