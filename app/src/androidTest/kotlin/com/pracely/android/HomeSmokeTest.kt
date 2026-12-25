package com.pracely.android

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun home_showsBrandAndGreeting() {
        composeRule.onNodeWithContentDescription("Pracely Home").assertExists()
        composeRule.onNodeWithText("Deliveries").assertExists()
    }

    @Test
    fun fab_navigatesToAddShipment() {
        composeRule.onNodeWithTag("fab_track").performClick()
        composeRule.onNodeWithText("Tracking number").assertExists()
    }

    @Test
    fun filterChips_areSelectable() {
        // Substring-matches labels with live counts, e.g. "Completed (3)".
        composeRule.onNodeWithText("Completed", substring = true).performClick()
        composeRule.onNodeWithText("Active", substring = true).assertExists()
    }
}
