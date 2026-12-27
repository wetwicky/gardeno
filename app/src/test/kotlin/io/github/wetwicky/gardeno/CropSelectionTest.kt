package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Crop selection state shown on the catalog rows (ADR 0010). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class CropSelectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun row(id: String) = compose.onNodeWithTag("crop:$id").also {
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:$id"))
    }

    private fun toggle(id: String) = row(id).performClick()

    @Test
    fun noCropIsSelectedAtLaunch() {
        row("garlic").assertIsOff()
        row("peas").assertIsOff()
        row("tomatoes").assertIsOff()
    }

    @Test
    fun selectingCropsSelectsExactlyThoseRows() {
        toggle("tomatoes")
        toggle("radish")
        toggle("garlic")
        row("garlic").assertIsOn()
        row("radish").assertIsOn()
        row("tomatoes").assertIsOn()
        row("peas").assertIsOff()
    }

    @Test
    fun deselectingACropClearsOnlyThatRow() {
        toggle("tomatoes")
        toggle("radish")
        toggle("garlic")
        toggle("radish")
        row("radish").assertIsOff()
        row("tomatoes").assertIsOn()
        row("garlic").assertIsOn()
    }

    @Test
    fun theSelectionSurvivesTheActivityBeingRecreated() {
        toggle("tomatoes")
        compose.activityRule.scenario.recreate()
        row("tomatoes").assertIsOn().assertIsDisplayed()
        row("garlic").assertIsOff()
    }
}
