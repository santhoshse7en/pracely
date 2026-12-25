package com.pracely.android

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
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

/** TalkBack users can't swipe a card, so its actions menu has to do the same things. */
@RunWith(AndroidJUnit4::class)
class HomeCardActionsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val repository get() = composeRule.activity.writeRepository

    /** Saved straight to the database, so nothing is sent to the courier. */
    @Before
    fun savePackage() {
        runBlocking { repository.addShipment(TrackingNumber(TEST_NUMBER), CourierId.Delhivery) }
        composeRule.waitUntil(TIMEOUT_MS) { cards().isNotEmpty() }
    }

    @After
    fun removeTestPackage() = runBlocking {
        val saved = repository.addShipment(TrackingNumber(TEST_NUMBER), CourierId.Delhivery)
        if (saved is Outcome.Success) repository.deleteShipment(saved.value)
        Unit
    }

    @Test
    fun card_offersItsSwipeActions() {
        assertThat(actionLabels())
            .containsExactly("Mark delivered", "Add to favorites", "Share", "Archive", "Delete")
            .inOrder()
    }

    @Test
    fun archiveAction_archivesAndCanBeUndone() {
        perform("Archive")
        composeRule.waitUntil(TIMEOUT_MS) { cards().isEmpty() }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitUntil(TIMEOUT_MS) { cards().isNotEmpty() }
    }

    @Test
    fun favoriteAction_changesItsName() {
        perform("Add to favorites")
        composeRule.waitUntil(TIMEOUT_MS) { "Remove from favorites" in actionLabels() }
    }

    /** The same element must open the package and hold the actions, or TalkBack stops on it twice. */
    private fun cards(): List<SemanticsNode> = composeRule.onAllNodes(
        SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions) and hasClickAction(),
    ).fetchSemanticsNodes()

    private fun actions() = cards().single().config[SemanticsActions.CustomActions]

    private fun actionLabels() = actions().map { it.label }

    private fun perform(label: String) {
        val action = actions().single { it.label == label }
        composeRule.runOnUiThread { action.action() }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L

        /** Made up; 15 digits is recognized as Delhivery without asking. */
        const val TEST_NUMBER = "100000000000008"
    }
}
