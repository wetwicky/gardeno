package io.github.wetwicky.gardeno.bdd

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.DayWidth
import io.github.wetwicky.gardeno.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private object ScreenScenario {
    var compose: ComposeTestRule? = null
    var completed = false
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class ScreenStoriesTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun stationReliabilityScenario() = runScenario("US-APP-10-station-reliability.feature")

    @Test
    fun emptyCalendarScenario() = runScenario("US-APP-09-empty-calendar.feature")

    @Test
    fun selectedCalendarScenario() = runScenario("US-APP-09-selected-calendar.feature")

    @Test
    fun dateExplanationScenario() = runScenario("US-APP-28-date-explanation.feature")

    @Test
    fun exportHelpScenario() = runScenario("US-APP-06-export-help.feature")

    private fun runScenario(feature: String) {
        ScreenScenario.compose = compose
        ScreenScenario.completed = false
        try {
            val result = io.cucumber.core.cli.Main.run(
                arrayOf("--glue", "io.github.wetwicky.gardeno.bdd", "--plugin", "summary", "classpath:features/$feature"),
                requireNotNull(javaClass.classLoader),
            )
            assertEquals(0, result.toInt())
            assertTrue("The scenario did not complete", ScreenScenario.completed)
        } finally {
            ScreenScenario.compose = null
        }
    }
}

class StationReliabilitySteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
    }

    @Given("the gardener opens the frost dates screen")
    fun opensFrostDates() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
    }

    @When("the gardener chooses the place {string}")
    fun choosesPlace(name: String) {
        node("field:place-search").performTextInput(name)
        node("place:F8").performClick()
    }

    @Then("the screen shows the grid estimate, station alternative, distance, dates, statistics and period")
    fun showsGridDetails() {
        node("frost:suggestion-grid").assertTextContains("Estimation AAFC : grille d’environ 10 km", substring = true)
        node("frost:suggestion-distance").assertTextContains("Distance à vol d’oiseau : environ 222,4 km")
        node("frost:suggestion-last").assertTextContains("17 mai — moyenne, normale 1991–2020", substring = true)
        node("frost:suggestion-first").assertTextContains("2 octobre — moyenne, normale 1991–2020", substring = true)
        node("action:accept-station-alternative").assertIsDisplayed()
    }

    @Then("the screen says AAFC publishes no numerical error margin for the grid")
    fun explainsGridUncertainty() {
        node("frost:uncertainty-unavailable").assertTextContains("AAFC ne publie pas de marge d’erreur", substring = true)
    }

    @When("the gardener enters 29 April and 14 October instead")
    fun entersDates() {
        node("field:last-frost").performTextInput("29/04")
        node("field:first-frost").performTextInput("14/10")
        node("action:use-typed-dates").performClick()
    }

    @Then("the screen uses those typed dates")
    fun showsTypedDates() {
        node("frost:used-last").assertTextContains("Dernier gel : 29 avril — date entrée")
        node("frost:used-first").assertTextContains("Premier gel : 14 octobre — date entrée")
        ScreenScenario.completed = true
    }
}

class EmptyCalendarSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
    }

    @Given("no crop is selected and the gardener has entered frost dates")
    fun noCropsWithFrostDates() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        node("field:last-frost").performTextInput("29/04")
        node("field:first-frost").performTextInput("14/10")
        node("action:use-typed-dates").performClick()
    }

    @When("the gardener opens the in-app calendar")
    fun opensCalendar() {
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("the calendar shows its season and asks the gardener to select a crop")
    fun showsEmptyCalendarHint() {
        compose.onNodeWithTag("calendar:season").assertIsDisplayed()
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("calendar:no-crop"))
        compose.onNodeWithTag("calendar:no-crop").assertTextEquals("Choisissez au moins une culture dans le Catalogue.")
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true).assertDoesNotExist()
        ScreenScenario.completed = true
    }
}

class ExportHelpSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @Given("the gardener opens the calendar without selecting crops")
    fun opensEmptyCalendar() {
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("the screen explains how Google Calendar imports ICS files")
    fun showsGoogleCalendarHelp() {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("calendar:export-help"))
        compose.onNodeWithTag("calendar:export-help").assertTextEquals(
            "Google Agenda importe les fichiers .ics dans sa version Web, pas dans son application Android.",
        )
    }

    @Then("exporting an empty garden is disabled")
    fun emptyExportIsDisabled() {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("action:export-calendar"))
        compose.onNodeWithTag("action:export-calendar").assertIsNotEnabled()
        ScreenScenario.completed = true
    }
}

class DateExplanationSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private var lineOnCalendar = ""

    private fun line(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).also {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag(tag.replace("bar:", "line:")))
    }

    @Given("the gardener has selected Tomates, with last frost = 29 April")
    fun selectedTomatoes() {
        compose.onNodeWithTag("tab:catalog").performClick()
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        compose.onNodeWithTag("tab:frost-dates").performClick()
        listOf("field:last-frost" to "29/04", "field:first-frost" to "14/10").forEach { (tag, text) ->
            compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTextClearance()
            compose.onNodeWithTag(tag).performTextInput(text)
        }
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:use-typed-dates"))
        compose.onNodeWithTag("action:use-typed-dates").performClick()
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @When("they tap the tomato transplant line in the calendar")
    fun tapsTransplantLine() {
        line("line:tomatoes:transplant")
        lineOnCalendar = compose.onNodeWithTag("line:tomatoes:transplant").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].single().substringAfterLast(" — ")
        line("line:tomatoes:transplant").performClick()
    }

    @Then("they see the dates in words, the rule that produced them and the source of that rule")
    fun seesExplanation() {
        compose.onNodeWithTag("explain:dates").assertTextEquals("Repiquage : le 3 juin")
        compose.onNodeWithTag("explain:rule").assertTextEquals("Dernier gel 29 avril + 5 semaines")
        compose.onNodeWithTag("explain:source").assertTextEquals(
            "Rapport de recherche agronomique, 22 novembre 2026, section 3, ligne « Tomatoes ».",
        )
        compose.onNodeWithTag("explain:source-note").assertTextEquals(
            "Repères généraux pour le Québec (confiance moyenne) : ajustez selon votre microclimat.",
        )
    }

    @Then("the dates shown are the same as on the calendar line")
    fun datesMatchTheLine() {
        assertEquals("Repiquage : le 3 juin", lineOnCalendar)
        compose.onNodeWithTag("explain:dates").assertTextEquals(lineOnCalendar)
    }

    @Then("they can close it and return to the calendar where they were")
    fun closesAndReturns() {
        compose.onNodeWithTag("action:close-explanation").performClick()
        compose.onNodeWithTag("explain:dates").assertDoesNotExist()
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        line("line:tomatoes:transplant").assertIsDisplayed()
        ScreenScenario.completed = true
    }
}

class CalendarScreenSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    private fun selectCrop(id: String) {
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:$id"))
        compose.onNodeWithTag("crop:$id").performClick()
    }

    private fun enterFrostDates(last: String, first: String) {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        listOf("field:last-frost" to last, "field:first-frost" to first).forEach { (tag, date) ->
            compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTextClearance()
            compose.onNodeWithTag(tag).performTextInput(date)
        }
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:use-typed-dates"))
        compose.onNodeWithTag("action:use-typed-dates").performClick()
    }

    private fun bar(tag: String, description: String) {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag(tag.replace("bar:", "line:")))
        compose.onNodeWithTag(tag, useUnmergedTree = true).assertContentDescriptionEquals(description)
    }

    @Given("the gardener selects Tomates and Ail, and enters last frost = 29 April and first frost = 14 October")
    fun selectsStoryCrops() {
        compose.onNodeWithTag("tab:catalog").performClick()
        selectCrop("tomatoes")
        selectCrop("garlic")
        enterFrostDates("29/04", "14/10")
    }

    @When("they open the in-app calendar")
    fun opensCalendar() {
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("Tomates and Ail appear with the story dates, without Pois")
    fun showsStoryCropBars() {
        bar(
            "bar:tomatoes:indoor-start",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 22 avril",
        )
        bar(
            "bar:tomatoes:transplant",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin",
        )
        bar("bar:garlic:plant", "Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")
        compose.onNodeWithTag("row:peas").assertDoesNotExist()
    }

    @When("they select Pois and return to the calendar")
    fun selectsPeas() {
        compose.onNodeWithTag("tab:catalog").performClick()
        selectCrop("peas")
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("Pois appears as one bar from 1 April to 29 April")
    fun showsPeaWindowAsOneBar() {
        bar("bar:peas:sow", "Pois — Semis direct — Semis : du 1 avril au 29 avril")
        compose.onAllNodes(hasTestTag("bar:peas:sow"), useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithTag("bar:peas:sow", useUnmergedTree = true).assertWidthIsEqualTo(DayWidth * 29)
    }

    @When("they change last frost to 11 May, first frost to 5 October and remove Ail")
    fun changesDatesAndSelection() {
        enterFrostDates("11/05", "05/10")
        compose.onNodeWithTag("tab:catalog").performClick()
        selectCrop("garlic")
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("the calendar updates the tomato dates and removes Ail without a refresh")
    fun showsRecalculatedCalendar() {
        bar(
            "bar:tomatoes:indoor-start",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 4 mai",
        )
        bar(
            "bar:tomatoes:transplant",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 15 juin",
        )
        bar("bar:peas:sow", "Pois — Semis direct — Semis : du 13 avril au 11 mai")
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true).assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @Then("the calendar shows February 2026 and cannot navigate to the previous month")
    fun showsFirstCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("février 2026")
        compose.onNodeWithTag("action:previous-month")
            .assertContentDescriptionEquals("Mois précédent")
            .assertIsNotEnabled()
        compose.onNodeWithTag("action:next-month").assertContentDescriptionEquals("Mois suivant")
    }

    @When("they navigate to the next calendar month")
    fun navigatesToNextCalendarMonth() {
        compose.onNodeWithTag("action:next-month").performClick()
    }

    @Then("the calendar shows March 2026")
    fun showsNextCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("mars 2026")
    }

    @When("they navigate to the previous calendar month")
    fun navigatesToPreviousCalendarMonth() {
        compose.onNodeWithTag("action:previous-month").performClick()
    }

    @Then("the calendar shows February 2026")
    fun returnsToFirstCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("février 2026")
    }

    @When("they navigate to the last calendar month")
    fun navigatesToLastCalendarMonth() {
        repeat(9) { compose.onNodeWithTag("action:next-month").performClick() }
    }

    @Then("the calendar shows November 2026 and cannot navigate further")
    fun showsLastCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("novembre 2026")
        compose.onNodeWithTag("action:next-month").assertIsNotEnabled()
        ScreenScenario.completed = true
    }
}
