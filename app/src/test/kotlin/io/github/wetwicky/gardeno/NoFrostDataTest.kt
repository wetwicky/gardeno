package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A build without the locally generated frost data (CI, a fresh clone): typed dates still work (ADR 0002 option 1). */
@RunWith(AndroidJUnit4::class)
@Config(application = NoFrostDataGardenApp::class)
class NoFrostDataTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:dates-de-gel").performScrollToNode(hasTestTag(tag))
    }

    @Test
    fun theScreenSaysTheDataIsMissingAndTypedDatesStillWork() {
        compose.onNodeWithTag("tab:dates-de-gel").performClick()
        compose.onNodeWithTag("frost:no-data").assertIsDisplayed()
        compose.onNodeWithTag("action:use-location").assertDoesNotExist()
        compose.onNodeWithTag("field:place-search").assertDoesNotExist()

        node("field:last-frost").performTextInput("29/04")
        node("field:first-frost").performTextInput("14/10")
        node("action:use-typed-dates").performClick()
        node("frost:used-last").assertTextContains("29 avril", substring = true)
    }
}
