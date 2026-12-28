package io.github.wetwicky.gardeno.bdd

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA-w360dp-h800dp")
class PassiveSelectionStoriesTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun passivePropertiesScenario() {
        ScreenScenario.compose = compose
        ScreenScenario.completed = false
        ScreenScenario.recreate = { compose.activityRule.scenario.recreate() }
        try {
            val result = io.cucumber.core.cli.Main.run(
                arrayOf("--glue", "io.github.wetwicky.gardeno.bdd", "--plugin", "summary",
                    "classpath:features/US-APP-56-passive-properties.feature"),
                requireNotNull(javaClass.classLoader),
            )
            assertEquals(0, result.toInt())
            assertTrue(ScreenScenario.completed)
        } finally {
            ScreenScenario.compose = null
            ScreenScenario.recreate = null
        }
    }
}

class PassiveSelectionSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private var selectedTag = ""
    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag(tag))
    }

    @When("the gardener passively selects {string}")
    fun selectObject(tag: String) {
        selectedTag = "map:object:$tag"
        node(selectedTag).performClick()
    }

    @When("the gardener selects a Bed and Planting in multiple selection")
    fun selectMultiple() {
        node("action:multi-mode").performClick()
        node("map:object:bed:North").performClick()
        node("map:object:planting:0").performClick()
    }

    @Then("one property button is available without an inspector")
    fun explicitEntry() {
        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        node("action:selection-properties").assertIsDisplayed()
        compose.onAllNodesWithTag("action:selection-properties").assertCountEquals(1)
        compose.onNodeWithTag("selection:common-properties").assertDoesNotExist()
    }

    @When("the gardener opens the common selection properties")
    fun openCommonProperties() {
        node("action:selection-properties").performClick()
    }

    @When("the gardener opens the selected object properties")
    fun openObjectProperties() {
        node("action:selection-properties").performClick()
    }

    @Then("the selected object property {string} contains {string}")
    fun propertyValue(field: String, value: String) {
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:$field"))
        compose.onNodeWithTag("field:inspector:$field").assertTextContains(value, substring = true)
        ScreenScenario.completed = true
    }

    @When("the gardener closes selected object properties")
    fun closeObjectProperties() {
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("action:inspector:close"))
        compose.onNodeWithTag("action:inspector:close").performClick()
    }

    @Then("the object remains selected without an inspector")
    fun retainedObject() {
        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        node(selectedTag).assertIsSelected()
        node("action:selection-properties").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @When("the gardener changes the Bed width without applying")
    fun changeWidth() {
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:width"))
        compose.onNodeWithTag("field:inspector:width").performTextClearance()
        compose.onNodeWithTag("field:inspector:width").performTextInput("2")
    }

    @Then("closing properties offers Apply, Discard, or Stay")
    fun draftChoices() {
        compose.onNodeWithTag("dialog:draft:apply").assertIsDisplayed()
        compose.onNodeWithTag("dialog:draft:discard").assertIsDisplayed()
        compose.onNodeWithTag("dialog:draft:stay").assertIsDisplayed()
    }

    @When("the gardener keeps the property draft")
    fun keepDraft() {
        compose.onNodeWithTag("dialog:draft:stay").performClick()
    }

    @Then("the changed Bed width remains in the open inspector")
    fun retainedDraft() {
        compose.onNodeWithTag("field:inspector:width").assertTextContains("2", substring = true)
        compose.onNodeWithTag("inspector:panel").assertIsDisplayed()
    }

    @When("the gardener abandons the property draft")
    fun discardDraft() {
        compose.onNodeWithTag("dialog:draft:discard").performClick()
    }

    @Then("common editing actions are available without creating a Planting Group")
    fun commonActions() {
        node("selection:common-properties").assertIsDisplayed()
        node("action:duplicate").assertIsEnabled()
        node("action:multi-delete").assertIsEnabled()
        node("multi:count").assertTextContains("2", substring = true)
        node("map:object:group:0").assertExists()
        compose.onNodeWithTag("map:object:group:1").assertDoesNotExist()
    }

    @When("the gardener closes common selection properties")
    fun closeCommonProperties() {
        node("action:common-properties-close").performClick()
    }

    @Then("both objects remain selected without an open property menu")
    fun preservesMultipleSelection() {
        compose.onNodeWithTag("selection:common-properties").assertDoesNotExist()
        node("multi:count").assertTextContains("2", substring = true)
        node("action:selection-properties").assertIsDisplayed()
        ScreenScenario.completed = true
    }
}
