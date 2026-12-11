package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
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
import org.junit.runner.RunWith

/** US-APP-04 on the Calendrier screen: the story crops, typed frost dates, one readable node per date. */
@RunWith(AndroidJUnit4::class)
class CalendarScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val storyCrops = listOf("peas", "radish", "green-beans", "strawberries", "tomatoes", "garlic")

    private fun select(vararg ids: String) {
        compose.onNodeWithTag("tab:catalogue").performClick()
        ids.forEach { id ->
            compose.onNodeWithTag("screen:catalogue").performScrollToNode(hasTestTag("crop:$id"))
            compose.onNodeWithTag("crop:$id").performClick()
        }
    }

    private fun typeFrostDates(lastFrost: String, firstFrost: String) {
        compose.onNodeWithTag("tab:dates-de-gel").performClick()
        listOf("field:last-frost" to lastFrost, "field:first-frost" to firstFrost).forEach { (tag, text) ->
            compose.onNodeWithTag("screen:dates-de-gel").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTextClearance()
            compose.onNodeWithTag(tag).performTextInput(text)
        }
        compose.onNodeWithTag("screen:dates-de-gel").performScrollToNode(hasTestTag("action:use-typed-dates"))
        compose.onNodeWithTag("action:use-typed-dates").performClick()
    }

    private fun openCalendar() = compose.onNodeWithTag("tab:calendrier").performClick()

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:calendrier").performScrollToNode(hasTestTag(tag))
    }

    private fun date(tag: String, description: String) = node(tag).assertContentDescriptionEquals(description)

    @Test
    fun theStoryCropsShowTheOfficialExampleDates() {
        select(*storyCrops.toTypedArray())
        typeFrostDates("29/04", "14/10")
        openCalendar()

        date("date:peas:sow", "Pois — Semis direct — Semis : du 1er avril au 29 avril")
        date("date:radish:sow", "Radis — Semis direct — Semis : du 29 avril au 6 mai")
        date("date:green-beans:sow", "Haricots verts — Semis direct après le gel — Semis : du 13 mai au 27 mai")
        date("date:strawberries:plant", "Fraises — Vivace : plants achetés, plantés une fois — Plantation : du 1er avril au 15 avril")
        node("tip:strawberries").assertTextEquals(
            "Pour établir ou renouveler une fraisière, pas un semis annuel. La plantation d'automne n'est pas recommandée.",
        )
        date("date:tomatoes:indoor-start", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 22 avril")
        date("date:tomatoes:transplant", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin")
        date("date:garlic:plant", "Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")
    }

    @Test
    fun newFrostDatesMoveTheDatesWithoutAnyRefresh() {
        select("tomatoes", "garlic")
        typeFrostDates("29/04", "14/10")
        openCalendar()
        date("date:tomatoes:transplant", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin")

        typeFrostDates("11/05", "05/10")
        openCalendar()
        date("date:tomatoes:indoor-start", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 4 mai")
        date("date:tomatoes:transplant", "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 15 juin")
        date("date:garlic:plant", "Ail — Plantation d'automne des caïeux — Plantation : du 5 octobre au 26 octobre")
    }

    @Test
    fun cropsThatAreNotSelectedAreNotShown() {
        select("tomatoes", "garlic")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        node("dates:garlic").assertIsDisplayed()
        node("dates:tomatoes").assertIsDisplayed()
        listOf("peas", "radish", "carrots").forEach { compose.onNodeWithTag("dates:$it").assertDoesNotExist() }
    }

    @Test
    fun courgettesGoOutAsTransplantsOrDirectSowingOnTheSameDayAndLeeksHaveATransplantWindow() {
        select("zucchini", "leeks")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        val zucchini = "Courgettes — Semis à l'intérieur, puis repiquage après le gel"
        date("date:zucchini:indoor-start", "$zucchini — Semis à l'intérieur : le 6 mai")
        date("date:zucchini:transplant", "$zucchini — Repiquage : le 3 juin")
        date("date:zucchini:sow", "Courgettes — Semis direct après le gel — Semis : le 3 juin")
        date("date:leeks:indoor-start", "Poireaux — Semis à l'intérieur, puis repiquage — Semis à l'intérieur : le 4 mars")
        date("date:leeks:transplant", "Poireaux — Semis à l'intérieur, puis repiquage — Repiquage : du 29 avril au 6 mai")
    }

    @Test
    fun raspberriesAndRhubarbShowTheirPerennialTip() {
        select("raspberries", "rhubarb")
        typeFrostDates("29/04", "14/10")
        openCalendar()

        date("date:raspberries:plant", "Framboises — Vivace : cannes, plantées une fois — Plantation : du 1er avril au 15 avril")
        node("tip:raspberries").assertTextEquals("Pour établir ou renouveler une plantation de framboisiers, pas un semis annuel.")
        date("date:rhubarb:plant", "Rhubarbe — Vivace : couronnes ou divisions, plantées une fois — Plantation : du 1er avril au 15 avril")
        node("tip:rhubarb").assertTextEquals(
            "Pour établir ou renouveler une plantation de rhubarbe à partir de couronnes ou de divisions, pas un semis annuel.",
        )
    }

    @Test
    fun withoutFrostDatesTheCalendarAsksForThem() {
        select("tomatoes")
        openCalendar()
        node("calendar:no-frost-dates").assertIsDisplayed()
        compose.onNodeWithTag("dates:tomatoes").assertDoesNotExist()
    }

    @Test
    fun withoutCropsTheCalendarAsksForOne() {
        typeFrostDates("29/04", "14/10")
        openCalendar()
        node("calendar:no-crop").assertIsDisplayed()
    }
}
