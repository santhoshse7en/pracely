package com.pracely.android

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick

/** A tracking number left on the device's clipboard makes Home offer it instead of the plain button. */
internal fun ComposeTestRule.dismissCopiedNumber() {
    waitForIdle()
    val dismiss = onAllNodesWithContentDescription("Dismiss")
    if (dismiss.fetchSemanticsNodes().isNotEmpty()) dismiss.onFirst().performClick()
    waitForIdle()
}
