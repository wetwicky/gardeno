package io.github.wetwicky.gardeno

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en")
class AppearanceSettingsTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun cozyIsSelectedInGeneralSettingsAndSurvivesRecreation() {
        compose.onNodeWithTag("action:settings").performClick()
        compose.onNodeWithTag("screen:settings").assertIsDisplayed()
        compose.onNodeWithTag("appearance:cozy").assertIsSelected().performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("appearance:cozy").assertIsSelected()
    }

    @Test
    fun theOnlyAppearanceChoiceHasAnAccessibleName() {
        compose.onNodeWithTag("action:settings").performClick()
        compose.onAllNodes(hasAnyAncestor(hasTestTag("screen:settings")) and hasClickAction()).assertCountEquals(1)
        compose.onNodeWithTag("appearance:cozy")
            .assertContentDescriptionEquals("Garden Map style: Cozy")
    }

    @Test
    fun selectedStyleIsStoredIndependentlyAndUsedForMultipleMaps() {
        compose.onNodeWithTag("action:settings").performClick()
        compose.onNodeWithTag("appearance:cozy").performClick()
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("COZY", context.getSharedPreferences("app-settings", Context.MODE_PRIVATE).getString("map-appearance", null))
        assertEquals(MapAppearance.COZY, AppPreferences(context).mapAppearance())
        compose.onNodeWithTag("tab:garden-maps").performClick()
        for (name in listOf("First garden", "Second garden")) {
            compose.onNodeWithTag("workspace:rail:plans")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("field:map-name").performTextInput(name)
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:create-map"))
            compose.onNodeWithTag("action:create-map").performClick()
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:$name"))
            compose.onNodeWithTag("map:item:$name").performClick()
            compose.onNodeWithTag("workspace:canvas").assertIsDisplayed()
        }
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:First garden"))
        compose.onNodeWithTag("map:item:First garden").performClick()
        compose.onNodeWithTag("workspace:canvas").assertIsDisplayed()
        assertEquals(MapAppearance.COZY, AppPreferences(context).mapAppearance())
    }
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class FrenchAppearanceSettingsTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun theSelectedChoiceHasAFrenchAccessibleName() {
        compose.onNodeWithTag("action:settings").performClick()
        compose.onNodeWithTag("appearance:cozy").assertIsSelected()
            .assertContentDescriptionEquals("Style de la carte du jardin : chaleureux")
    }
}
