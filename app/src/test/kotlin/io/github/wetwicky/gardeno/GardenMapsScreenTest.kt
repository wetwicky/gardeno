package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class GardenMapsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun gardenerCreatesSeveralMapsSwitchesBetweenThemAndSetsUnitsIndependently() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        compose.onNodeWithTag("screen:garden-maps").assertIsDisplayed()

        createMap("Back yard")
        createMap("Greenhouse")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:Greenhouse"))
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:selected"))
        compose.onNodeWithText("Carte sélectionnée : Greenhouse").assertIsDisplayed()

        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:Back yard"))
        compose.onNodeWithTag("map:item:Back yard").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:unit:IMPERIAL"))
        compose.onNodeWithText("Carte sélectionnée : Back yard").assertIsDisplayed()
        compose.onNodeWithTag("map:unit:IMPERIAL").performClick()
        compose.onNodeWithTag("map:unit:IMPERIAL").assertIsNotEnabled()

        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:Greenhouse"))
        compose.onNodeWithTag("map:item:Greenhouse").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:unit:METRIC"))
        compose.onNodeWithText("Carte sélectionnée : Greenhouse").assertIsDisplayed()
        compose.onNodeWithTag("map:unit:METRIC").assertIsNotEnabled()
        compose.onNodeWithTag("map:unit:IMPERIAL").assertIsEnabled()
    }

    private fun createMap(name: String) {
        compose.onNodeWithTag("field:map-name").performTextInput(name)
        compose.onNodeWithTag("action:create-map").performClick()
    }
}
