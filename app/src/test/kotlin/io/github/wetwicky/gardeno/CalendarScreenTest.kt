package io.github.wetwicky.gardeno

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import java.io.File

/** Calendar screen: a season timeline with one tagged bar per planting window (ADR 0008). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class CalendarScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val storyCrops = listOf("peas", "radish", "green-beans", "strawberries", "tomatoes", "garlic")

    private fun toggle(vararg ids: String) {
        compose.onNodeWithTag("tab:catalog").performClick()
        ids.forEach { id ->
            compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:$id"))
            compose.onNodeWithTag("crop:$id").performClick()
        }
    }

    private fun typeFrostDates(lastFrost: String, firstFrost: String) {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        listOf("field:last-frost" to lastFrost, "field:first-frost" to firstFrost).forEach { (tag, text) ->
            compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTextClearance()
            compose.onNodeWithTag(tag).performTextInput(text)
        }
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:use-typed-dates"))
        compose.onNodeWithTag("action:use-typed-dates").performClick()
    }

    private fun openCalendar() = compose.onNodeWithTag("tab:calendar").performClick()

    private fun node(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).also {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag(tag.replace("bar:", "line:")))
    }

    private fun bar(tag: String, description: String) = node(tag).assertContentDescriptionEquals(description)

    private fun assertOneNode(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).assertCountEquals(1)

    @Test
    fun theStoryGardenShowsGarlicAsOneBarFrom14OctoberTo4NovemberAndTheTomatoDays() {
        toggle("tomatoes", "garlic")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        assertOneNode("bar:garlic:plant")
        bar("bar:garlic:plant", "Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")
            .assertWidthIsEqualTo(DayWidth * 22)
        bar("bar:tomatoes:indoor-start", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 22 avril")
        bar("bar:tomatoes:transplant", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin")
        compose.onNodeWithTag("row:peas").assertDoesNotExist()
        compose.onNodeWithTag("bar:peas:sow", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun peasFrom1To29AprilAreOneBarCoveringEveryDay() {
        toggle("peas")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        assertOneNode("bar:peas:sow")
        bar("bar:peas:sow", "Pois — Semis direct — Semis : du 1 avril au 29 avril").assertWidthIsEqualTo(DayWidth * 29)
    }

    @Test
    fun theStoryCropsShowTheOfficialExampleDates() {
        toggle(*storyCrops.toTypedArray())
        typeFrostDates("29/04", "14/10")
        openCalendar()

        bar("bar:peas:sow", "Pois — Semis direct — Semis : du 1 avril au 29 avril")
        bar("bar:radish:sow", "Radis — Semis direct — Semis : du 29 avril au 6 mai")
        bar("bar:green-beans:sow", "Haricots verts — Semis direct après le gel — Semis : du 13 mai au 27 mai")
        bar("bar:strawberries:plant", "Fraises — Vivace : plants achetés, plantés une fois — Plantation : du 1 avril au 15 avril")
        node("tip:strawberries").assertTextEquals(
            "Pour établir ou renouveler une fraisière, pas un semis annuel. La plantation d'automne n'est pas recommandée.",
        )
        bar("bar:tomatoes:indoor-start", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 22 avril")
        bar("bar:tomatoes:transplant", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin")
        bar("bar:garlic:plant", "Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")
    }

    @Test
    fun successionGuidanceAppearsForRadishesSpinachAndLettuceButNotTomatoes() {
        toggle("radish", "spinach", "lettuce", "tomatoes")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        node("succession:radish").assertTextEquals(
            "Semer toutes les 2 semaines jusqu'à la mi-juin, puis de nouveau de la fin août au début septembre.",
        )
        node("succession:spinach").assertTextEquals(
            "Semer toutes les 2 à 3 semaines jusqu'à la mi-juin, puis de nouveau à la mi-août.",
        )
        node("succession:lettuce").assertTextEquals("Semer toutes les 2 semaines.")
        node("row:tomatoes")
        compose.onNodeWithTag("succession:tomatoes").assertDoesNotExist()
    }

    @Test
    fun newFrostDatesAndANewCropSelectionShowWithoutAnyRefresh() {
        toggle("tomatoes", "garlic")
        typeFrostDates("29/04", "14/10")
        openCalendar()
        bar("bar:tomatoes:transplant", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin")

        typeFrostDates("11/05", "05/10")
        toggle("garlic", "peas")
        openCalendar()
        bar("bar:tomatoes:indoor-start", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 4 mai")
        bar("bar:tomatoes:transplant", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 15 juin")
        bar("bar:peas:sow", "Pois — Semis direct — Semis : du 13 avril au 11 mai")
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun courgettesGoOutAsTransplantsOrDirectSowingOnTheSameDayAndLeeksHaveATransplantWindow() {
        toggle("zucchini", "leeks")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        val zucchini = "Courgettes — Semis à l'intérieur, puis repiquage après le gel"
        bar("bar:zucchini:indoor-start", "$zucchini — Semis à l'intérieur : le 6 mai")
        bar("bar:zucchini:transplant", "$zucchini — Repiquage : le 3 juin")
        bar("bar:zucchini:sow", "Courgettes — Semis direct après le gel — Semis : le 3 juin")
        bar("bar:leeks:indoor-start", "Poireaux — Semis à l'intérieur, puis repiquage — Semis à l'intérieur : le 4 mars")
        bar("bar:leeks:transplant", "Poireaux — Semis à l'intérieur, puis repiquage — Repiquage : du 29 avril au 6 mai")
    }

    @Test
    fun raspberriesAndRhubarbShowTheirPerennialTip() {
        toggle("raspberries", "rhubarb")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        bar("bar:raspberries:plant", "Framboises — Vivace : cannes, plantées une fois — Plantation : du 1 avril au 15 avril")
        node("tip:raspberries").assertTextEquals("Pour établir ou renouveler une plantation de framboisiers, pas un semis annuel.")
        bar("bar:rhubarb:plant", "Rhubarbe — Vivace : couronnes ou divisions, plantées une fois — Plantation : du 1 avril au 15 avril")
        node("tip:rhubarb").assertTextEquals(
            "Pour établir ou renouveler une plantation de rhubarbe à partir de couronnes ou de divisions, pas un semis annuel.",
        )
    }

    @Test
    fun withoutFrostDatesTheCalendarAsksForThem() {
        toggle("tomatoes")
        openCalendar()
        node("calendar:no-frost-dates").assertIsDisplayed()
        compose.onNodeWithTag("row:tomatoes").assertDoesNotExist()
    }

    @Test
    fun withoutCropsTheCalendarIsEmptyWithItsSeasonAndAHint() {
        typeFrostDates("29/04", "14/10")
        openCalendar()
        node("calendar:season").assertIsDisplayed()
        node("calendar:no-crop").assertTextEquals("Choisissez au moins une culture dans le Catalogue.")
        compose.onAllNodes(hasTestTag("bar:garlic:plant"), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun exportExplainsGoogleCalendarImportAndIsDisabledWithoutCrops() {
        openCalendar()
        node("calendar:export-help").assertTextEquals(
            "Google Agenda importe les fichiers .ics dans sa version Web, pas dans son application Android.",
        )
        node("action:export-calendar").assertIsNotEnabled()
    }

    @Test
    fun savingCalendarWritesTheSelectedSeasonToTheChosenDocument() {
        toggle("tomatoes", "garlic")
        typeFrostDates("29/04", "14/10")
        openCalendar()
        node("action:export-calendar").performClick()

        val shadow = shadowOf(compose.activity)
        val intent = shadow.nextStartedActivityForResult.intent
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
        assertEquals("text/calendar", intent.type)
        val file = File.createTempFile("gardeno-export-", ".ics", compose.activity.cacheDir)
        try {
            compose.runOnUiThread {
                shadow.receiveResult(intent, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
            }
            compose.waitForIdle()
            val text = file.readText(Charsets.UTF_8)
            assertTrue(text.contains("SUMMARY:Tomates"))
            assertTrue(text.contains("SUMMARY:Ail"))
            assertTrue(!text.contains("SUMMARY:Pois"))
        } finally {
            file.delete()
        }
    }
}
