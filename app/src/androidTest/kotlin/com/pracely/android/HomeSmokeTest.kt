package com.pracely.android

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun showThePlainDock() = composeRule.dismissCopiedNumber()

    @Test
    fun home_showsBrandAndTheWayIn() {
        composeRule.onNodeWithContentDescription("Pracely").assertExists()
        composeRule.onNodeWithTag("fab_track").assertExists()
    }

    @Test
    fun dock_opensAddShipment() {
        composeRule.onNodeWithTag("fab_track").performClick()
        composeRule.onNodeWithText("Tracking number").assertExists()
    }

    @Test
    fun search_opensAllPackagesWithSelectableFilters() {
        composeRule.onNodeWithContentDescription("Search packages").performClick()
        // Substring-matches labels with live counts, e.g. "Finished 3".
        composeRule.onNodeWithText("Finished", substring = true).performClick().assertIsSelected()
        composeRule.onNodeWithText("Archived", substring = true).performClick().assertIsSelected()
    }
}
