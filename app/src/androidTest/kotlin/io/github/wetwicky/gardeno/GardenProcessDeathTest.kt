package io.github.wetwicky.gardeno

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * US-APP-05 on a device (ADR 0006, Archie's spec of 2026-12-10, point 6). The Test Orchestrator runs each test in a new
 * app process, so the second test starts after the process of the first one has died. Run the whole class, in order.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class GardenProcessDeathTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val test2Ran: java.io.File get() = java.io.File(context.filesDir, "test2-ran")
    private val transplant = "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin"

    private fun cropRow(id: String) = compose.onNodeWithTag("crop:$id").also {
        compose.onNodeWithTag("screen:catalogue").performScrollToNode(hasTestTag("crop:$id"))
    }

    @Test
    fun test1_aColdStartWithNoGardenFileOpensTheCatalogue() {
        context.gardenFile().delete()
        test2Ran.delete()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("screen:catalogue").assertIsDisplayed()
            cropRow("tomatoes").assertIsOff()
        }
    }

    @Test
    fun test2_theGardenChosenOnTheScreensIsSaved() {
        context.gardenFile().delete()
        ActivityScenario.launch(MainActivity::class.java).use {
            listOf("tomatoes", "garlic").forEach { cropRow(it).performClick() }
            compose.onNodeWithTag("tab:dates-de-gel").performClick()
            listOf("field:last-frost" to "29/04", "field:first-frost" to "14/10").forEach { (tag, text) ->
                compose.onNodeWithTag("screen:dates-de-gel").performScrollToNode(hasTestTag(tag))
                compose.onNodeWithTag(tag).performTextClearance()
                compose.onNodeWithTag(tag).performTextInput(text)
            }
            compose.onNodeWithTag("screen:dates-de-gel").performScrollToNode(hasTestTag("action:use-typed-dates"))
            compose.onNodeWithTag("action:use-typed-dates").performClick()
            compose.onNodeWithTag("tab:calendrier").performClick()
            compose.onNodeWithTag("bar:tomatoes:transplant", useUnmergedTree = true).assertContentDescriptionEquals(transplant)
            compose.waitUntil(5_000) { context.gardenFile().readTextOrNull()?.contains("\"10-14\"") == true }
            test2Ran.writeText("done")
        }
    }

    @Test
    fun test3_afterProcessDeathTheGardenOpensOnTheCalendrierUnchanged() {
        assertTrue("test2 has not run since test1: run the whole class in order", test2Ran.exists())
        assertTrue("garden.json does not hold test2's dates", context.gardenFile().readTextOrNull()?.contains("\"10-14\"") == true)
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("screen:calendrier").assertIsDisplayed()
            compose.onNodeWithTag("bar:tomatoes:transplant", useUnmergedTree = true).assertContentDescriptionEquals(transplant)
            compose.onNodeWithTag("tab:catalogue").performClick()
            cropRow("tomatoes").assertIsOn()
            cropRow("garlic").assertIsOn()
            cropRow("peas").assertIsOff()
        }
    }

    private fun java.io.File.readTextOrNull() = takeIf { it.exists() }?.readText()
}
