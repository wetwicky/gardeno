package io.github.wetwicky.gardeno

import android.Manifest
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf

/** Tapping a calendar line opens a bottom sheet explaining why the date was chosen. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class DateExplanationSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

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

    private fun line(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).also {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag(tag.replace("bar:", "line:")))
    }

    private fun storyGarden(vararg crops: String = arrayOf("tomatoes")) {
        toggle(*crops)
        typeFrostDates("29/04", "14/10")
        openCalendar()
    }

    private fun pressBack() = compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun tappingTheTomatoTransplantLineExplainsItsDatesRuleAndSource() {
        storyGarden()

        line("line:tomatoes:transplant").performClick()

        compose.onNodeWithTag("explain:crop").assertTextEquals("Tomates")
        compose.onNodeWithTag("explain:dates").assertTextEquals("Repiquage : le 3 juin")
        compose.onNodeWithTag("explain:rule").assertTextEquals("Dernier gel 29 avril + 5 semaines")
        compose.onNodeWithTag("explain:frost").assertTextEquals("Dernier gel : 29 avril — date entrée")
        compose.onNodeWithTag("explain:source").assertTextEquals(
            "Rapport de recherche agronomique, 22 novembre 2026, section 3, ligne « Tomatoes ».",
        )
        compose.onNodeWithTag("explain:source-note").assertTextEquals(
            "Repères généraux pour le Québec (confiance moyenne) : ajustez selon votre microclimat.",
        )
    }

    @Test
    fun theDatesInTheSheetAreTheCalendarLineOfTheTappedBar() {
        storyGarden("tomatoes", "garlic", "onions")
        listOf(
            "tomatoes:indoor-start" to "Semis à l'intérieur : le 22 avril",
            "garlic:plant" to "Plantation : du 14 octobre au 4 novembre",
            "onions:transplant" to "Repiquage : du 29 avril au 6 mai",
        ).forEach { (barId, dates) ->
            line("line:$barId").performClick()
            compose.onNodeWithTag("explain:dates").assertTextEquals(dates)
            compose.onNodeWithTag("action:close-explanation").performClick()
        }
    }

    @Test
    fun closingWithFermerReturnsToTheCalendarWhereItWas() {
        storyGarden()
        line("line:tomatoes:transplant").performClick()

        compose.onNodeWithTag("action:close-explanation").performClick()

        compose.onNodeWithTag("explain:dates").assertDoesNotExist()
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        line("line:tomatoes:transplant").assertIsDisplayed()
    }

    @Test
    fun backClosesTheSheetAndStaysOnTheCalendar() {
        storyGarden()
        line("line:tomatoes:transplant").performClick()
        compose.onNodeWithTag("explain:dates").assertIsDisplayed()

        pressBack()
        compose.waitForIdle()

        compose.onNodeWithTag("explain:dates").assertDoesNotExist()
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        line("line:tomatoes:transplant").assertIsDisplayed()
    }

    @Test
    fun theTomatoIndoorStartExplainsThatItIsCountedFromTheTransplant() {
        storyGarden()

        line("line:tomatoes:indoor-start").performClick()

        compose.onNodeWithTag("explain:dates").assertTextEquals("Semis à l'intérieur : le 22 avril")
        compose.onNodeWithTag("explain:rule").assertTextEquals(
            "6 semaines avant le repiquage du 3 juin\nRepiquage : dernier gel 29 avril + 5 semaines",
        )
        compose.onNodeWithTag("explain:frost").assertTextEquals("Dernier gel : 29 avril — date entrée")
    }

    @Test
    fun garlicExplainsItsRuleFromTheFirstFrost() {
        storyGarden("garlic")

        line("line:garlic:plant").performClick()

        compose.onNodeWithTag("explain:dates").assertTextEquals("Plantation : du 14 octobre au 4 novembre")
        compose.onNodeWithTag("explain:rule").assertTextEquals("Du premier gel, 14 octobre, à 3 semaines après")
        compose.onNodeWithTag("explain:frost").assertTextEquals("Premier gel : 14 octobre — date entrée")
        compose.onNodeWithTag("explain:source").assertTextEquals(
            "Rapport de recherche agronomique, 22 novembre 2026, section 3, ligne « Garlic ».",
        )
    }

    @Test
    fun tappingTheCropNameOpensNoSheet() {
        storyGarden()

        compose.onNodeWithText("Tomates").performClick()

        compose.onNodeWithTag("explain:dates").assertDoesNotExist()
    }

    @Test
    fun aHorizontalDragOnTheBarTrackScrollsAndOpensNoSheet() {
        storyGarden("tomatoes", "garlic")

        line("bar:garlic:plant").performTouchInput { swipeLeft() }
        compose.waitForIdle()

        compose.onNodeWithTag("explain:dates").assertDoesNotExist()
    }

    @Test
    fun theOpenSheetSurvivesRecreationWithTheSameContent() {
        storyGarden()
        line("line:tomatoes:transplant").performClick()

        compose.activityRule.scenario.recreate()

        compose.onNodeWithTag("explain:dates").assertTextEquals("Repiquage : le 3 juin")
        compose.onNodeWithTag("explain:rule").assertTextEquals("Dernier gel 29 avril + 5 semaines")
    }

    @Test
    fun aStationFrostDateShowsItsStationInTheOriginLine() {
        shadowOf(ApplicationProvider.getApplicationContext<GardenApp>()).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        toggle("tomatoes")
        compose.onNodeWithTag("tab:frost-dates").performClick()
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:use-location"))
        compose.onNodeWithTag("action:use-location").performClick()
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:accept-suggestion"))
        compose.onNodeWithTag("action:accept-suggestion").performClick()
        openCalendar()

        line("line:tomatoes:transplant").performClick()

        compose.onNodeWithTag("explain:frost").assertTextEquals(
            "Dernier gel : 29 avril — médiane 1947–2012, station MONTREAL TRUDEAU (AIRPORT)",
        )
    }

    @Test
    fun aLineIsOneButtonOfAtLeast48dpNamedLikeItsBar() {
        storyGarden()

        compose.onNodeWithTag("line:tomatoes:transplant")
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertContentDescriptionEquals(
                "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin",
            )
        compose.onNodeWithText("Tomates").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))

        val merged = compose.onNodeWithTag("line:tomatoes:transplant").fetchSemanticsNode()
        assertEquals("Voir pourquoi cette date a été choisie", merged.config[SemanticsActions.OnClick].label)
        assertEquals("the merged line is one accessibility node", emptyList<Any>(), merged.children)

        line("line:tomatoes:transplant").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("explain:dates").assertTextEquals("Repiquage : le 3 juin")
    }

    @Test
    fun aLineTakesKeyboardFocusAndOpensWithTheKeyboard() {
        storyGarden()

        val mergedLine = compose.onNodeWithTag("line:tomatoes:transplant")
        // Robolectric runs in touch mode, where clickable is not focusable (Focusability.SystemDefined).
        // AndroidComposeView is internal, so reach its InputModeManager by reflection.
        compose.activityRule.scenario.onActivity { a ->
            fun find(v: android.view.View): android.view.View? {
                if (v.javaClass.name == "androidx.compose.ui.platform.AndroidComposeView") return v
                if (v is android.view.ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i))?.let { return it }
                return null
            }
            val owner = find(a.window.decorView)!!
            val manager = owner.javaClass.getMethod("getInputModeManager").invoke(owner) as androidx.compose.ui.input.InputModeManager
            manager.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)
        }
        mergedLine.requestFocus()
        mergedLine.assertIsFocused()
        mergedLine.performKeyInput { pressKey(Key.Enter) }

        compose.onNodeWithTag("explain:dates").assertTextEquals("Repiquage : le 3 juin")
    }

    @Test
    fun theNextSeasonSheetExplainsTheDisplayedSeason() {
        storyGarden()
        compose.onNodeWithTag("action:next-season").performClick()

        line("line:tomatoes:transplant").performClick()

        compose.onNodeWithTag("explain:crop").assertIsDisplayed()
        compose.onNodeWithTag("explain:rule").assertTextEquals("Dernier gel 29 avril + 5 semaines")
        compose.onAllNodes(hasText("Saison 2027")).fetchSemanticsNodes().isNotEmpty().let { org.junit.Assert.assertTrue(it) }
    }
}
