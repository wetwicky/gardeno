package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** ADR 0010: a bottom bar, the cold-start destination, back to the start destination, then out of the app. */
@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun back() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun aColdStartWithNoCropOpensTheCatalogue() {
        compose.onNodeWithTag("screen:catalogue").assertIsDisplayed()
        compose.onNodeWithTag("tab:catalogue").assertIsSelected()
        compose.onNodeWithTag("tab:dates-de-gel").assertIsNotSelected()
        compose.onNodeWithTag("tab:calendrier").assertIsNotSelected()
    }

    @Test
    fun theCalendrierTabOpensItsScreenAndBackReturnsToTheCatalogue() {
        compose.onNodeWithTag("tab:calendrier").performClick()
        compose.onNodeWithTag("screen:calendrier").assertIsDisplayed()
        compose.onNodeWithTag("tab:calendrier").assertIsSelected()

        back()
        compose.onNodeWithTag("screen:catalogue").assertIsDisplayed()
    }

    @Test
    fun theDatesDeGelTabOpensItsScreenAndBackReturnsToTheCatalogue() {
        compose.onNodeWithTag("tab:dates-de-gel").performClick()
        compose.onNodeWithTag("screen:dates-de-gel").assertIsDisplayed()
        compose.onNodeWithTag("tab:dates-de-gel").assertIsSelected()

        back()
        compose.onNodeWithTag("screen:catalogue").assertIsDisplayed()
        compose.onNodeWithTag("tab:catalogue").assertIsSelected()
    }

    @Test
    fun backFromTheStartDestinationLeavesTheApp() {
        compose.onNodeWithTag("tab:dates-de-gel").performClick()
        compose.onNodeWithTag("tab:catalogue").performClick()
        compose.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
            assertTrue(it.isFinishing)
        }
    }

    @Test
    fun theOpenTabSurvivesTheActivityBeingRecreated() {
        compose.onNodeWithTag("tab:dates-de-gel").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("screen:dates-de-gel").assertIsDisplayed()
    }
}
