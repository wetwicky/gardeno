package io.github.wetwicky.gardeno

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.CropId
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** What an earlier launch wrote to garden.json, as the app writes it: Tomates and Ail, typed 29 April and 14 October. */
class PreviousSessionGardenApp : FixtureGardenApp() {
    override fun onCreate() {
        super.onCreate()
        gardenFile().apply { parentFile!!.mkdirs() }.writeText(
            """{"schemaVersion":2,"gardenId":"fec2423c-1aca-4600-bcce-589ffd63454b","selectedCropIds":["tomatoes","garlic"],""" +
                """"lastFrost":{"date":"04-29","provenance":null},"firstFrost":{"date":"10-14","provenance":null},""" +
                """"marginDays":null,"marginPolicyVersion":null}""",
        )
    }
}

/** A cold start restores the garden saved during the previous launch (ADR 0004, ADR 0010). */
@RunWith(AndroidJUnit4::class)
@Config(application = PreviousSessionGardenApp::class, qualifiers = "fr-rCA")
class GardenRestartTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun cropRow(id: String) = compose.onNodeWithTag("crop:$id").also {
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:$id"))
    }

    @Test
    fun theSavedGardenOpensOnTheCalendarWithTheTomatoTransplantOn3June() {
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        compose.onNodeWithTag("bar:tomatoes:transplant", useUnmergedTree = true)
            .assertContentDescriptionEquals("Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin")
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("line:garlic:plant"))
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true)
            .assertContentDescriptionEquals("Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")

        compose.onNodeWithTag("tab:catalog").performClick()
        cropRow("tomatoes").assertIsOn()
        cropRow("garlic").assertIsOn()
        cropRow("peas").assertIsOff()
    }
}

/** Changes made on the screens are persisted to garden.json for the next launch. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class GardenSavedFromTheScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun selectingCropsAndTypingFrostDatesSavesThemToGardenJson() {
        compose.onNodeWithTag("tab:catalog").performClick()
        listOf("tomatoes", "garlic").forEach { id ->
            compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:$id"))
            compose.onNodeWithTag("crop:$id").performClick()
        }
        compose.onNodeWithTag("tab:frost-dates").performClick()
        listOf("field:last-frost" to "29/04", "field:first-frost" to "14/10").forEach { (tag, text) ->
            compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTextClearance()
            compose.onNodeWithTag(tag).performTextInput(text)
        }
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:use-typed-dates"))
        compose.onNodeWithTag("action:use-typed-dates").performClick()
        val saved = awaitSavedGarden { it.has("firstFrost") && !it.isNull("firstFrost") }
        val ids = saved.getJSONArray("selectedCropIds").let { array -> (0 until array.length()).map(array::getString).toSet() }
        assertEquals(setOf("tomatoes", "garlic"), ids)
        assertEquals("04-29", saved.getJSONObject("lastFrost").getString("date"))
        assertEquals("10-14", saved.getJSONObject("firstFrost").getString("date"))
    }
}

/** ADR 0004: writes are deferred, so a test waits (up to 5 s) for garden.json to hold what it expects. */
fun awaitSavedGarden(expected: (JSONObject) -> Boolean): JSONObject {
    val file = ApplicationProvider.getApplicationContext<Context>().gardenFile()
    val deadline = System.currentTimeMillis() + 5_000
    while (true) {
        val saved = file.takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }?.let(::JSONObject)
        if (saved != null && expected(saved)) return saved
        check(System.currentTimeMillis() < deadline) { "garden.json was not saved as expected: $saved" }
        Thread.sleep(20)
    }
}

/** The app's own container (not a test one) saves to garden.json. It reads no frost value, fixture or generated. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class ProductionContainerSavesTest {
    @Test
    fun theContainerBuiltFromAssetsSavesTheSelectionToGardenJson() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppContainer.fromAssets(context).gardenService.select(CropId("tomatoes"))

        val saved = awaitSavedGarden { it.getJSONArray("selectedCropIds").length() > 0 }
        assertEquals("tomatoes", saved.getJSONArray("selectedCropIds").getString(0))
    }
}
