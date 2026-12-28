package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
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
    fun selectingBedWaitsForExplicitPropertiesAndKeepsSelectionWhenClosed() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Passive selection")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:object:bed:North"))
        compose.onNodeWithTag("map:object:bed:North").performClick()

        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:selection-properties"))
        compose.onNodeWithTag("action:selection-properties").assertIsDisplayed().performClick()
        compose.onNodeWithTag("inspector:sheet").assertIsDisplayed()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("action:inspector:close"))
        compose.onNodeWithTag("action:inspector:close").performClick()
        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
        compose.onNodeWithTag("action:selection-properties").assertIsDisplayed()
    }

    @Test
    fun measurementGridIsOptionalAndRejectsInvalidSpacing() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Measurement grid")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:grid-enable"))
        compose.onNodeWithTag("field:grid-spacing").performTextClearance()
        compose.onNodeWithTag("field:grid-spacing").performTextInput("0")
        compose.onNodeWithTag("action:grid-enable").assertIsNotEnabled()
        compose.onNodeWithTag("field:grid-spacing").performTextClearance()
        compose.onNodeWithTag("field:grid-spacing").performTextInput("0,25")
        compose.onNodeWithTag("action:grid-enable").assertIsEnabled().performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:grid-disable"))
        compose.onNodeWithTag("action:grid-disable").assertIsDisplayed()
    }

    @Test
    fun areaPlacementRemainsDraftUntilFinishAndCanBeUndone() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement draft")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-area-rectangle"))
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("placement:canvas"))
        compose.onNodeWithTag("placement:canvas").assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-cancel"))
        compose.onNodeWithTag("action:placement-cancel").performClick()
        compose.onNodeWithTag("map:geometry-preview").assertDoesNotExist()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-area-rectangle"))
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-finish"))
        compose.onNodeWithTag("action:placement-finish").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:geometry-preview"))
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-undo"))
        compose.onNodeWithTag("action:placement-undo").performClick()
        compose.onNodeWithTag("map:geometry-preview").assertDoesNotExist()
        compose.onNodeWithTag("action:placement-redo").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:geometry-preview"))
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
    }

    @Test
    fun polygonGrowingAreaIsTracedWithSuccessiveCanvasTaps() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Polygon placement")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-area-polygon"))
        compose.onNodeWithTag("action:placement-area-polygon").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("placement:canvas"))
        compose.onNodeWithTag("placement:canvas").performTouchInput {
            click(Offset(width * 0.2f, height * 0.2f))
            click(Offset(width * 0.8f, height * 0.2f))
            click(Offset(width * 0.5f, height * 0.8f))
        }
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-finish"))
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:geometry-preview"))
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
    }

    @Test
    fun bedPlacementRejectsOutsideAreaAndFinishesInside() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Bed placement")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-bed-rectangle"))
        compose.onNodeWithTag("action:placement-bed-rectangle").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-name"))
        compose.onNodeWithTag("field:placement-name").performTextInput("North")
        compose.onNodeWithTag("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("10")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-finish"))
        compose.onNodeWithTag("action:placement-finish").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("message:placement-invalid"))
        compose.onNodeWithTag("message:placement-invalid").assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-x"))
        compose.onNodeWithTag("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("0,5")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-finish"))
        compose.onNodeWithTag("action:placement-finish").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:bed:North"))
        compose.onNodeWithTag("map:bed:North").assertIsDisplayed()
    }

    @Test
    fun polygonBedCanBeCreatedWithExactVertices() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Polygon bed")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-bed-polygon"))
        compose.onNodeWithTag("action:placement-bed-polygon").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-name"))
        compose.onNodeWithTag("field:placement-name").performTextInput("Polygon bed")
        listOf("0,5" to "0,5", "2" to "0,5", "1" to "1,5").forEach { (x, y) ->
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-x"))
            compose.onNodeWithTag("field:placement-x").performTextClearance()
            compose.onNodeWithTag("field:placement-x").performTextInput(x)
            compose.onNodeWithTag("field:placement-y").performTextClearance()
            compose.onNodeWithTag("field:placement-y").performTextInput(y)
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-add-vertex"))
            compose.onNodeWithTag("action:placement-add-vertex").performClick()
        }
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-finish"))
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:bed:Polygon bed:0:length"))
        compose.onNodeWithTag("field:bed:Polygon bed:0:length").assertTextContains("1,50")
    }

    @Test
    fun plantingPlacementRequiresBedAndCropAndFinishesAtExactCoordinates() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Planting placement")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-planting"))
        compose.onNodeWithTag("action:placement-planting").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-bed"))
        compose.onNodeWithTag("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:North").performClick()
        compose.onNodeWithTag("action:placement-crop").performClick()
        compose.onNodeWithTag("placement:crop-menu").performScrollToNode(hasTestTag("placement:crop:tomatoes"))
        compose.onNodeWithTag("placement:crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "0,2", "height" to "0,3").forEach { (field, value) ->
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-$field"))
            compose.onNodeWithTag("field:placement-$field").performTextClearance()
            compose.onNodeWithTag("field:placement-$field").performTextInput(value)
        }
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-finish"))
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        compose.onNodeWithTag("message:placement-invalid").assertDoesNotExist()
        compose.onNodeWithTag("action:placement-finish").assertDoesNotExist()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-edit:0-x"))
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,5")
    }

    @Test
    fun rowGroupPlacementCreatesMembersTogether() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Group placement")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-group"))
        compose.onNodeWithTag("action:placement-group").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-bed"))
        compose.onNodeWithTag("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:North").performClick()
        compose.onNodeWithTag("action:placement-crop").performClick()
        compose.onNodeWithTag("placement:crop-menu").performScrollToNode(hasTestTag("placement:crop:tomatoes"))
        compose.onNodeWithTag("placement:crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "0,2", "height" to "0,2",
            "count" to "2", "in-row" to "0,3").forEach { (field, value) ->
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-$field"))
            compose.onNodeWithTag("field:placement-$field").performTextClearance()
            compose.onNodeWithTag("field:placement-$field").performTextInput(value)
        }
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-finish"))
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-edit:1-x"))
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("0,8")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-undo"))
        compose.onNodeWithTag("action:placement-undo").performClick()
        compose.onNodeWithTag("field:planting-edit:0-x").assertDoesNotExist()
        compose.onNodeWithTag("field:planting-edit:1-x").assertDoesNotExist()
        compose.onNodeWithTag("action:placement-redo").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-edit:1-x"))
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("0,8")
    }

    @Test
    fun switchingMapsDiscardsUnfinishedPlacement() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement original")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-area-rectangle"))
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:map-name"))
        createMap("Placement other")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:Placement original"))
        compose.onNodeWithTag("map:item:Placement original").performClick()
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-area-rectangle"))
        compose.onNodeWithTag("action:placement-area-rectangle").assertIsDisplayed()
    }

    @Test
    fun backgroundingCancelsUnfinishedPlacement() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Interrupted placement")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:placement-area-rectangle"))
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        compose.onNodeWithTag("map:geometry-preview").assertDoesNotExist()
    }

    @Test
    fun gardenerRenamesSelectedMapAndKeepsItsVisibleContents() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Kitchen")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("Main")

        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:map-rename"))
        compose.onNodeWithTag("field:map-rename").performTextClearance()
        compose.onNodeWithTag("field:map-rename").performTextInput("Kitchen garden")
        compose.onNodeWithTag("action:rename-map").performClick()

        compose.onAllNodesWithTag("map:item:Kitchen").assertCountEquals(0)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:Kitchen garden"))
        compose.onNodeWithTag("map:item:Kitchen garden").assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:selected"))
        compose.onNodeWithTag("map:selected").assertTextContains("Kitchen garden", substring = true)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:bed:Main"))
        compose.onNodeWithTag("map:bed:Main").assertIsDisplayed()
    }

    @RunWith(AndroidJUnit4::class)
    @Config(qualifiers = "fr-rCA-w700dp-h800dp")
    class GardenMapWideInspectorTest {
        @get:Rule
        val compose = createAndroidComposeRule<MainActivity>()

        @Test
        fun selectedBedUsesSidePanelBesideTheVisibleCanvas() {
            compose.onNodeWithTag("tab:garden-maps").performClick()
            val mapName = "Wide garden ${System.nanoTime()}"
            compose.onNodeWithTag("field:map-name").performTextInput(mapName)
            compose.onNodeWithTag("action:create-map").performClick()
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
            compose.onNodeWithTag("action:area-rectangle").performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithTag("field:bed-name").fetchSemanticsNodes().isNotEmpty() ||
                    compose.onAllNodesWithTag("message:map-geometry-error").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onAllNodesWithTag("message:map-geometry-error").assertCountEquals(0)
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:bed-name"))
            compose.onNodeWithTag("field:bed-name").performTextInput("North")
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-bed"))
            compose.onNodeWithTag("action:add-bed").performClick()
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:object:bed:North"))
            compose.onNodeWithTag("map:object:bed:North").performClick()
            compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:selection-properties"))
            compose.onNodeWithTag("action:selection-properties").performClick()

            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:geometry-preview"))
            val canvas = compose.onNodeWithTag("map:geometry-preview")
            val panel = compose.onNodeWithTag("inspector:panel")
            canvas.assertIsDisplayed()
            panel.assertIsDisplayed()
            compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
            assert(canvas.fetchSemanticsNode().boundsInRoot.right <= panel.fetchSemanticsNode().boundsInRoot.left)
        }
    }

    @Test
    fun gardenerCreatesAndMovesAPlantingGroup() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Group garden")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("Main")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:choose-crop"))
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:lettuce"))
        compose.onNodeWithTag("crop:lettuce").performClick()
        for ((field, value) in listOf("x" to "0,2", "y" to "0,2", "count" to "2", "in-row" to "0,2",
            "orientation" to "0", "width" to "0,1", "height" to "0,1")) {
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:group-new:$field"))
            compose.onNodeWithTag("field:group-new:$field").performTextInput(value)
        }
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:group-new:apply"))
        compose.onNodeWithTag("action:group-new:apply").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:group-0:x"))
        compose.onNodeWithTag("field:group-0:x").performTextClearance()
        compose.onNodeWithTag("field:group-0:x").performTextInput("0,3")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:group-0:apply"))
        compose.onNodeWithTag("action:group-0:apply").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-edit:0-x"))
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,3")
    }

    @Test
    fun gardenerEntersContextualGuidanceWithoutFootprintWarning() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Guidance garden")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("Main")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:choose-crop"))
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-x"))
        compose.onNodeWithTag("field:planting-x").performTextInput("0,4")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,4")
        compose.onNodeWithTag("field:planting-width").performTextInput("0,2")
        compose.onNodeWithTag("field:planting-height").performTextInput("0,2")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-planting"))
        compose.onNodeWithTag("action:add-planting").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:guidance:0:in-row"))
        compose.onNodeWithTag("field:guidance:0:in-row").performTextInput("1")
        compose.onNodeWithTag("field:guidance:0:between-rows").performTextInput("1,5")
        compose.onNodeWithTag("field:guidance:0:method").performTextInput("Tuteur")
        compose.onNodeWithTag("field:guidance:0:source").performTextInput("Source exemple")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:guidance:0:apply"))
        compose.onNodeWithTag("action:guidance:0:apply").performClick()
        compose.onNodeWithTag("message:planting-outside").assertDoesNotExist()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("guidance:0:status"))
        compose.onNodeWithTag("guidance:0:status").assertTextContains("personnalis", substring = true)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:guidance-legend"))
        compose.onNodeWithTag("map:guidance-legend").assertIsDisplayed()
    }

    @Test
    fun gardenerPlacesCropWithCustomFootprintAndCanSaveDespiteWarning() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Kitchen")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:choose-crop"))
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-planting"))
        compose.onNodeWithTag("action:add-planting").assertIsNotEnabled()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-x"))
        compose.onNodeWithTag("field:planting-x").performTextInput("0,3")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,3")
        compose.onNodeWithTag("field:planting-width").performTextInput("1")
        compose.onNodeWithTag("field:planting-height").performTextInput("1")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-planting"))
        compose.onNodeWithTag("action:add-planting").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("message:planting-outside"))
        compose.onNodeWithTag("message:planting-outside").assertIsDisplayed()
        compose.onAllNodesWithText("Personnalisé / sans source", substring = true).assertCountEquals(2)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-edit:0-width"))
        compose.onNodeWithTag("field:planting-edit:0-width").performTextClearance()
        compose.onNodeWithTag("field:planting-edit:0-width").performTextInput("0,05")
        compose.onNodeWithTag("field:planting-edit:0-height").performTextClearance()
        compose.onNodeWithTag("field:planting-edit:0-height").performTextInput("0,05")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:planting-edit:0:apply"))
        compose.onNodeWithTag("action:planting-edit:0:apply").performClick()
        compose.onNodeWithTag("message:planting-outside").assertDoesNotExist()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:planting-width"))
        compose.onNodeWithTag("field:planting-width").performTextClearance()
        compose.onNodeWithTag("field:planting-width").performTextInput("0,05")
        compose.onNodeWithTag("field:planting-height").performTextClearance()
        compose.onNodeWithTag("field:planting-height").performTextInput("0,05")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-planting"))
        compose.onNodeWithTag("action:add-planting").performClick()
        compose.onAllNodesWithTag("message:planting-overlap").assertCountEquals(2)
    }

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

    @Test
    fun gardenerShapesGrowingAreaAddsBedsEditsConnectedSegmentAndDisplaysSelectedUnits() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Kitchen plot")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:area-rectangle"))
        compose.onNodeWithTag("action:area-rectangle").performClick()
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:area:0:length"))
        compose.onNodeWithTag("field:area:0:length").assertTextContains("4,00")

        addBed("North")
        addBed("South")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-bed-segment:North"))
        compose.onNodeWithTag("action:add-bed-segment:North").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:bed:North:4:length"))
        compose.onNodeWithTag("field:bed:North:4:length").assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:geometry-preview"))

        compose.onNodeWithTag("screen:garden-maps")
            .performScrollToNode(hasTestTag("field:area:1:length"))
        compose.onNodeWithTag("field:area:1:length").performTextClearance()
        compose.onNodeWithTag("field:area:1:length").performTextInput("3,5")
        compose.onNodeWithTag("action:area:1:apply").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("label:area:1"))
        compose.onNodeWithText("Segment 2 · 3,50 m", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:area:1:direction"))
        compose.onNodeWithTag("field:area:1:direction").performTextClearance()
        compose.onNodeWithTag("field:area:1:direction").performTextInput("85")
        compose.onNodeWithTag("action:area:1:apply").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("label:area:1"))
        compose.onNodeWithText("Segment 2 · 3,50 m · 85", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:unit:IMPERIAL"))
        compose.onNodeWithTag("map:unit:IMPERIAL").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("label:area:1"))
        compose.onNodeWithText("Segment 2 · 11,48 ft", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-area-segment"))
        compose.onNodeWithTag("action:add-area-segment").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:area:4:length"))
        compose.onNodeWithTag("field:area:4:length").assertIsDisplayed()
    }

    private fun createMap(name: String) {
        compose.onNodeWithTag("field:map-name").performTextInput(name)
        compose.onNodeWithTag("action:create-map").performClick()
    }

    private fun addBed(name: String) {
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:bed-name"))
        compose.onNodeWithTag("field:bed-name").performTextInput(name)
        compose.onNodeWithTag("field:bed-name").assertTextContains(name)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:add-bed"))
        compose.onNodeWithTag("action:add-bed").assertIsEnabled()
        compose.onNodeWithTag("action:add-bed").performClick()
        compose.onNodeWithTag("field:bed-name").assertTextContains("")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:bed-count"))
        compose.onNodeWithTag("map:bed-count").assertIsDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:bed:$name"))
        compose.onNodeWithTag("map:bed:$name").assertIsDisplayed()
    }
}
