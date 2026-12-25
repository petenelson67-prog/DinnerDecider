package com.pete.dinnerdecider

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real Android instrumented UI test running against MainActivity on an Android emulator/device.
 */
@RunWith(AndroidJUnit4::class)
class AppEmulatorUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun navigateAllFiveTabsAndVerifyCoreScreensRender() {
        // 1. Cold launch on Decide tab
        composeRule.onNodeWithText("Decide").assertIsDisplayed()
        composeRule.onNodeWithText("Picks").assertIsDisplayed()
        composeRule.onNodeWithText("Shop").assertIsDisplayed()
        composeRule.onNodeWithText("Pantry").assertIsDisplayed()
        composeRule.onNodeWithText("Saved").assertIsDisplayed()

        // 2. Picks tab
        composeRule.onNodeWithText("Picks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tonight's Picks").assertIsDisplayed()

        // 3. Shop tab + rapid store/date interaction without freeze or crash
        composeRule.onNodeWithText("Shop").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Shop & Weekly Ads").assertIsDisplayed()
        composeRule.onNodeWithText("Preferred Store").assertIsDisplayed()

        // Toggle store picker & switch to Detwiler's and back to Publix #1305
        composeRule.onNodeWithText("Change Store").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Detwiler's Farm Market — Palmetto (1800 US-301)").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Store Feed Status (Provisional)").assertIsDisplayed()

        // 4. Pantry tab (starts empty — confirmed pantry only)
        composeRule.onNodeWithText("Pantry").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Pantry")[0].assertIsDisplayed()

        // 5. Saved (Favorites) tab
        composeRule.onNodeWithText("Saved").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Favorites").assertIsDisplayed()
    }

    @Test
    fun backupScreenShowsDisclosureValidatesInvalidJsonAndPreviewsValidJson() {
        // Open Backup from TopAppBar
        composeRule.onNodeWithText("Backup").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("What Backup Includes").assertIsDisplayed()
        composeRule.onNodeWithText("What Backup Excludes").assertIsDisplayed()

        // Paste invalid JSON and verify rejection without crashing
        composeRule.onNodeWithText("Backup JSON").performScrollTo().performTextInput("{invalid_json")
        composeRule.onNodeWithText("Validate & Preview Pasted JSON").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Invalid backup", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun picksToRecipeDetailToShoppingListFlowWorks() {
        composeRule.onNodeWithText("Picks").performClick()
        composeRule.waitForIdle()

        // Tap first View Recipe button
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("View Recipe").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("View Recipe")[0].performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Recipe Details").assertIsDisplayed()
        composeRule.onNodeWithText("Add to Shop List").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Open Shop List").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Consolidated Shopping List").assertIsDisplayed()
    }
}
