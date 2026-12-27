package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class CatalogScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun cropRow(id: String) = compose.onNodeWithTag("crop:$id")

    @Test
    fun launchShowsEachCropWithItsPlantingMethod() {
        cropRow("garlic")
            .assertIsDisplayed()
            .assertTextContains("Ail")
            .assertTextContains("Plantation d'automne des caïeux")
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:strawberries"))
        cropRow("strawberries")
            .assertIsDisplayed()
            .assertTextContains("Fraises")
            .assertTextContains("Vivace : plants achetés, plantés une fois")
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:tomatoes"))
        cropRow("tomatoes")
            .assertIsDisplayed()
            .assertTextContains("Tomates")
            .assertTextContains("Semis à l'intérieur, puis repiquage après le gel")
    }

    @Test
    fun aCropWithTwoMethodsShowsBothJoinedByOuInOneLine() {
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:lettuce"))
        cropRow("lettuce")
            .assertIsDisplayed()
            .assertTextContains("Laitue")
            .assertTextContains("Semis à l'intérieur, puis repiquage ou Semis direct")
    }

    @Test
    fun theLastCropOfTheCatalogCanBeReached() {
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:potatoes"))
        cropRow("potatoes")
            .assertIsDisplayed()
            .assertTextContains("Pommes de terre")
            .assertTextContains("Plantation de tubercules (pommes de terre de semence)")
    }
}
