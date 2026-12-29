package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.DataStoreGardenMapsRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

class UnknownPlantingGardenApp : GardenApp() {
    override val container: AppContainer by lazy {
        val map = "123e4567-e89b-12d3-a456-426614174000"
        val bed = "123e4567-e89b-12d3-a456-426614174001"
        val planting = "123e4567-e89b-12d3-a456-426614174002"
        val polygon = """{"vertices":[{"xMeters":0.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":2.0},{"xMeters":0.0,"yMeters":2.0}]}"""
        gardenMapsFile().apply {
            parentFile?.mkdirs()
            writeText(
                """{"schemaVersion":7,"maps":[{"id":"$map","name":"Future garden","displayUnits":"METRIC","growingArea":$polygon,"beds":[{"id":"$bed","name":"Bed","polygon":$polygon}],"plantings":[{"id":"$planting","bedId":"$bed","cropId":"future-crop","center":{"xMeters":1.0,"yMeters":1.0},"widthMeters":0.8,"heightMeters":0.8}]}],"selectedMapId":"$map"}""",
            )
        }
        AppContainer(null, null, nearDorval, mapsRepository = DataStoreGardenMapsRepository(gardenMapsFile()))
    }
}

@RunWith(AndroidJUnit4::class)
@Config(application = UnknownPlantingGardenApp::class, qualifiers = "fr-rCA-w360dp-h800dp")
class UnknownPlantingScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun unknownCropStillOpensAndRemainsSelectableAfterRecreation() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        fun assertPlantingAvailable() {
            compose.onNodeWithTag("workspace:rail:objects")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:object:planting:0"))
            compose.onNodeWithTag("map:object:planting:0").assertIsDisplayed()
                .assertTextContains("Plante inconnue", substring = true).performClick()
        }
        assertPlantingAvailable()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 2f
        val center = Offset(18f + scale, size.height - 18f - scale * 0.72f)
        val leaf = center + Offset(0.19f * 0.8f * scale, -0.67f * 0.8f * scale)
        canvas.performTouchInput {
            down(leaf)
            moveTo(leaf + Offset(0.3f * scale, 0f))
            up()
        }
        compose.onNodeWithTag("workspace:rail:properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        compose.onNodeWithTag("field:inspector:x").assertTextContains("1,3")
        compose.activityRule.scenario.recreate()
        assertPlantingAvailable()
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.onNodeWithTag("workspace:rail:properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        compose.onNodeWithTag("field:inspector:x").assertTextContains("1,3")
    }
}
