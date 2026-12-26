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
import org.robolectric.annotation.Config

/** ADR 0010: a bottom bar, the cold-start destination, back to the start destination, then out of the app. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class NavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun back() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun aColdStartWithNoCropOpensTheCatalog() {
        compose.onNodeWithTag("screen:catalog").assertIsDisplayed()
        compose.onNodeWithTag("tab:catalog").assertIsSelected()
        compose.onNodeWithTag("tab:frost-dates").assertIsNotSelected()
        compose.onNodeWithTag("tab:calendar").assertIsNotSelected()
    }

    @Test
    fun theCalendarTabOpensItsScreenAndBackReturnsToTheCatalog() {
        compose.onNodeWithTag("tab:calendar").performClick()
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        compose.onNodeWithTag("tab:calendar").assertIsSelected()

        back()
        compose.onNodeWithTag("screen:catalog").assertIsDisplayed()
    }

    @Test
    fun theFrostDatesTabOpensItsScreenAndBackReturnsToTheCatalog() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        compose.onNodeWithTag("screen:frost-dates").assertIsDisplayed()
        compose.onNodeWithTag("tab:frost-dates").assertIsSelected()

        back()
        compose.onNodeWithTag("screen:catalog").assertIsDisplayed()
        compose.onNodeWithTag("tab:catalog").assertIsSelected()
    }

    @Test
    fun backFromTheStartDestinationLeavesTheApp() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        compose.onNodeWithTag("tab:catalog").performClick()
        compose.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
            assertTrue(it.isFinishing)
        }
    }

    @Test
    fun theOpenTabSurvivesTheActivityBeingRecreated() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("screen:frost-dates").assertIsDisplayed()
    }
}
