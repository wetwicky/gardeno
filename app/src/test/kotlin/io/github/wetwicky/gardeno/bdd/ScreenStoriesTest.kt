package io.github.wetwicky.gardeno.bdd

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.DayWidth
import io.github.wetwicky.gardeno.GardenMapCanvasViewport
import io.github.wetwicky.gardeno.GardenMapWorldBounds
import io.github.wetwicky.gardeno.MainActivity
import io.github.wetwicky.gardeno.core.GardenPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

internal object ScreenScenario {
    var compose: ComposeTestRule? = null
    var completed = false
    var recreate: (() -> Unit)? = null
}

internal fun ComposeTestRule.openProperties() {
    openWorkspaceMenu("add")
    if (onAllNodesWithTag("action:selection-properties").fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithTag("action:selection-properties").performClick()
    }
    openWorkspaceMenu("properties")
}

internal fun ComposeTestRule.enterGardenMaps() {
    if (onAllNodesWithTag("workspace:screen").fetchSemanticsNodes().isEmpty()) {
        onNodeWithTag("tab:garden-maps").performClick()
    }
}

internal fun ComposeTestRule.openWorkspaceMenu(menu: String) {
    onNodeWithTag("workspace:rail:$menu")
        .performSemanticsAction(SemanticsActions.OnClick) { it() }
        .assertIsSelected()
}

internal fun ComposeTestRule.navigateToWorkspaceTag(tag: String) {
    if (tag == "map:geometry-preview" || tag == "placement:canvas") {
        if (onAllNodesWithTag("action:menu-close").fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }
        }
        return
    }
    val menu = when {
        tag.startsWith("map:item:") || tag == "map:selected" || tag.startsWith("field:map-") ||
            tag.startsWith("action:duplicate-map") || tag.startsWith("action:finish-duplicate-map") ||
            tag.startsWith("action:cancel-duplicate-map") || tag.startsWith("action:redo-duplicate-map") ||
            tag == "action:create-map" || tag == "action:rename-map" ||
            tag.startsWith("field:duplicate-map-") -> "plans"
        tag.startsWith("map:unit:") || tag.startsWith("field:grid-") || tag.startsWith("action:grid-") ||
            tag.startsWith("action:fit-map") || tag.startsWith("action:focus-selection") ||
            tag.startsWith("action:zoom-") || tag.startsWith("action:pan-") || tag == "map:viewport-zoom" -> "display"
        tag.startsWith("map:object:") || tag == "map:objects" || tag == "map:selection" ||
            tag == "action:select-object" || tag == "action:multi-mode" || tag == "multi:count" -> "objects"
        tag.startsWith("inspector:") || tag.startsWith("field:inspector:") ||
            tag.startsWith("action:inspector:") || tag == "selection:common-properties" ||
            tag.startsWith("action:common-properties") || tag == "action:duplicate" ||
            tag.startsWith("action:multi-") || tag.startsWith("field:multi-") ||
            tag == "group:vacancies" -> "properties"
        tag == "map:geometry-preview" || tag == "action:selection-properties" ||
            tag.startsWith("workspace:") -> null
        else -> "add"
    }
    if (menu != null) {
        openWorkspaceMenu(menu)
        onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag(tag))
    }
}

internal fun ComposeTestRule.workspaceCanvas() = run {
    navigateToWorkspaceTag("map:geometry-preview")
    onNodeWithTag("map:geometry-preview")
}

internal fun ComposeTestRule.scrollInspectorTo(tag: String) {
    openWorkspaceMenu("properties")
    val scrollHost = if (tag == "action:inspector:apply" || tag == "action:inspector:discard") {
        "screen:garden-maps"
    } else {
        "inspector:panel"
    }
    onNodeWithTag(scrollHost).performScrollToNode(hasTestTag(tag))
}

internal fun ComposeTestRule.propertyNode(tag: String) = onNodeWithTag(tag).also {
    scrollInspectorTo(tag)
}

private fun ComposeTestRule.ensureInspector() {
    if (onAllNodesWithTag("inspector:panel").fetchSemanticsNodes().isEmpty()) openProperties()
}

private fun ComposeTestRule.ensureCommonProperties() {
    if (onAllNodesWithTag("selection:common-properties").fetchSemanticsNodes().isEmpty()) {
        openWorkspaceMenu("properties")
    }
}

private fun ComposeTestRule.assertNumericField(tag: String, expected: Double, tolerance: Double = 1e-6) {
    val value = onNodeWithTag(tag).fetchSemanticsNode()
        .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text.replace(',', '.').toDouble()
    assertEquals(expected, value, tolerance)
}

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA-w360dp-h800dp")
class ScreenStoriesTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun stationReliabilityScenario() = runScenario("US-APP-10-station-reliability.feature")

    @Test
    fun emptyCalendarScenario() = runScenario("US-APP-09-empty-calendar.feature")

    @Test
    fun selectedCalendarScenario() = runScenario("US-APP-09-selected-calendar.feature")

    @Test
    fun dateExplanationScenario() = runScenario("US-APP-28-date-explanation.feature")

    @Test
    fun exportHelpScenario() = runScenario("US-APP-06-export-help.feature")

    @Test
    fun canvasSelectionScenario() = runScenario("US-APP-41-canvas-selection.feature")

    @Test
    fun canvasInspectorScenario() = runScenario("US-APP-42-canvas-inspector.feature")

    @Test
    fun canvasPlacementScenario() = runScenario("US-APP-44-canvas-placement.feature")

    @Test
    fun bedTransferScenario() = runScenario("US-APP-53-bed-transfer.feature")

    @Test
    fun groupVacanciesScenario() = runScenario("US-APP-47-group-vacancies.feature")

    @Test
    fun canvasMovementScenario() = runScenario("US-APP-43-canvas-movement.feature")

    @Test
    fun plantingOrientationScenario() = runScenario("US-APP-46-planting-orientation.feature")

    @Test
    fun mapDuplicationScenario() = runScenario("US-APP-52-map-duplication.feature")

    @Test
    fun groupRotationScenario() = runScenario("US-APP-48-group-rotation.feature")

    @Test
    fun canvasMultiSelectionScenario() = runScenario("US-APP-49-multi-selection.feature")

    @Test
    fun canvasDuplicationScenario() = runScenario("US-APP-51-selection-duplication.feature")

    @Test
    fun safeDeletionScenario() = runScenario("US-APP-50-safe-deletion.feature")

    @Test
    fun boundaryHandlesScenario() = runScenario("US-APP-45-boundary-handles.feature")

    @Test
    fun rectangleCornersScenario() = runScenario("US-APP-45-rectangle-corners.feature")

    @Test
    fun boundaryEdgeDraftScenario() = runScenario("US-APP-45-edge-draft.feature")

    @Test
    fun boundaryPreciseVertexScenario() = runScenario("US-APP-45-precise-vertex.feature")

    @Test
    fun measurementGridScenario() = runScenario("US-APP-54-measurement-grid.feature")

    @Test
    fun immersiveShellScenario() = runScenario("US-APP-57-immersive-shell.feature")

    @Test
    fun mapGesturesScenario() = runScenario("US-APP-59-map-gestures.feature")

    @Test
    fun adaptivePanelsScenario() = runScenario("US-APP-60-adaptive-panels.feature")

    @Test
    @Config(qualifiers = "fr-rCA-w700dp-h800dp")
    fun overlayFitScenario() = runScenario("US-APP-61-overlay-fit.feature")

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h360dp")
    fun curvedRailScenario() = runScenario("US-APP-58-curved-rail.feature")

    private fun runScenario(feature: String) {
        ScreenScenario.compose = compose
        ScreenScenario.completed = false
        ScreenScenario.recreate = { compose.activityRule.scenario.recreate() }
        try {
            val result = io.cucumber.core.cli.Main.run(
                arrayOf("--glue", "io.github.wetwicky.gardeno.bdd", "--plugin", "summary", "classpath:features/$feature"),
                requireNotNull(javaClass.classLoader),
            )
            assertEquals("Cucumber feature $feature failed", 0, result.toInt())
            assertTrue("The scenario did not complete", ScreenScenario.completed)
        } finally {
            ScreenScenario.compose = null
            ScreenScenario.recreate = null
        }
    }
}

class OverlayFitSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private var fittedBounds: androidx.compose.ui.geometry.Rect? = null

    @When("the gardener fits the map with the display panel open")
    fun fitMap() {
        compose.openWorkspaceMenu("display")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:fit-map"))
        compose.onNodeWithTag("action:fit-map").performClick()
        fittedBounds = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
    }

    @Then("the selected Bed remains clear of the display panel and rail")
    fun selectionClear() {
        val selected = requireNotNull(fittedBounds)
        val panel = compose.onNodeWithTag("screen:garden-maps").fetchSemanticsNode().boundsInRoot
        val rail = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().boundsInRoot
        assertTrue("Selection $selected overlaps panel $panel", !selected.overlaps(panel))
        assertTrue("Selection $selected overlaps rail $rail", !selected.overlaps(rail))
    }

    @When("the gardener inspects and closes the selected Bed properties")
    fun inspectAndClose() {
        compose.openWorkspaceMenu("properties")
        compose.onNodeWithTag("field:inspector:width").assertTextContains("1")
        compose.onNodeWithTag("action:menu-close").performClick()
    }

    @Then("the fitted selection stays in place and the Bed width remains unchanged")
    fun unchanged() {
        assertEquals(fittedBounds, compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot)
        compose.openWorkspaceMenu("properties")
        compose.onNodeWithTag("field:inspector:width").assertTextContains("1")
        ScreenScenario.completed = true
    }
}

class MapGestureSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @When("the gardener pans the shared rectangle placement canvas")
    fun panPlacement() {
        compose.navigateToWorkspaceTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.onNodeWithTag("placement:canvas").performTouchInput {
            down(Offset(width * 0.3f, height * 0.2f))
            moveTo(Offset(width * 0.45f, height * 0.2f))
        }
    }

    @Then("the workspace rail is unavailable during the gesture")
    fun railUnavailable() {
        compose.onNodeWithTag("workspace:rail:add").assertIsNotEnabled()
    }

    @When("the gardener cancels the map gesture")
    fun cancelGesture() {
        compose.onNodeWithTag("placement:canvas").performTouchInput { cancel() }
    }

    @Then("the rail is immediately available and the placement draft remains")
    fun railAndDraftReturn() {
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled().performClick()
        compose.navigateToWorkspaceTag("action:placement-cancel")
        compose.onNodeWithTag("action:placement-cancel").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @When("the gardener drags the map across the Add command")
    fun dragAcrossAdd() {
        compose.navigateToWorkspaceTag("map:geometry-preview")
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val target = compose.onNodeWithTag("workspace:rail:add").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        canvas.performTouchInput {
            down(Offset(bounds.width * 0.25f, target.y))
            moveTo(target)
        }
        compose.onNodeWithTag("workspace:rail:add").assertIsNotEnabled()
        canvas.performTouchInput { up() }
    }

    @Then("Add remains closed and can be opened deliberately")
    fun addRemainsAvailable() {
        compose.onNodeWithTag("workspace:menu:add").assertDoesNotExist()
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled().performTouchInput { click() }
        compose.onNodeWithTag("workspace:menu:add").assertIsDisplayed()
        ScreenScenario.completed = true
    }
}

class AdaptivePanelSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @When("the gardener switches to the display panel")
    fun switchPanel() {
        compose.onNodeWithTag("workspace:rail:display")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
    }

    @When("the gardener enters an invalid Bed width")
    fun invalidWidth() {
        compose.scrollInspectorTo("field:inspector:width")
        compose.onNodeWithTag("field:inspector:width").performTextClearance()
        compose.onNodeWithTag("field:inspector:width").performTextInput("invalid")
    }

    @When("the gardener applies the pending property draft")
    fun applyPending() = compose.onNodeWithTag("dialog:draft:apply").performClick()

    @Then("the invalid draft remains for correction")
    fun invalidDraftRemains() {
        compose.onNodeWithTag("dialog:inspector-draft").assertIsDisplayed()
        compose.onNodeWithTag("dialog:draft:stay").performClick()
        compose.onNodeWithTag("field:inspector:width").assertTextContains("invalid")
        compose.onNodeWithTag("action:inspector:discard").performClick()
        ScreenScenario.completed = true
    }
}

class ImmersiveWorkspaceSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @Given("the gardener enters the immersive Garden Maps workspace")
    fun enterGardenMaps() {
        compose.enterGardenMaps()
        compose.onNodeWithTag("workspace:screen").assertIsDisplayed()
    }

    @Then("the canvas and recovery controls remain available without navigation tabs")
    fun fixedWorkspaceControlsRemainAvailable() {
        listOf(
            "workspace:canvas",
            "workspace:return",
            "workspace:undo",
            "workspace:redo",
        ).forEach { compose.onNodeWithTag(it).assertIsDisplayed() }
        compose.onAllNodesWithTag("tab:calendar").assertCountEquals(0)
        ScreenScenario.completed = true
    }

    @When("the gardener opens the {string} workspace menu")
    fun openWorkspaceMenu(menu: String) {
        compose.openWorkspaceMenu(menu)
    }

    @Then("an invitation and map-name field are available with the canvas")
    fun emptyPlanInvitationRemainsWithCanvas() {
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
        compose.onNodeWithTag("field:map-name").assertIsDisplayed()
        compose.onNodeWithTag("workspace:canvas").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @Then("the {string} workspace menu is active")
    fun workspaceMenuIsActive(menu: String) {
        compose.onNodeWithTag("workspace:rail:$menu").assertIsSelected()
        compose.onNodeWithTag("workspace:menu:$menu").assertIsDisplayed()
        ScreenScenario.completed = true
    }
}

internal object CurvedRailStory {
    var canvasBounds: androidx.compose.ui.geometry.Rect? = null
    var viewportZoom: String? = null
    var selection: List<String> = emptyList()
    var propertiesBounds: androidx.compose.ui.geometry.Rect? = null
}

class CurvedRailSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private val menus = listOf("add", "properties", "objects", "plans", "display")
    private val descriptions = listOf(
        "Ajouter : créer des surfaces, des planches et des plantations",
        "Propriétés : consulter ou modifier l’objet sélectionné",
        "Objets : choisir un objet du plan de jardin",
        "Plans : choisir ou créer un plan de jardin",
        "Affichage : régler la grille et le cadrage du plan",
    )

    @Given("the gardener has an empty Garden Map open in the immersive workspace")
    fun openEmptyGardenMap() {
        compose.enterGardenMaps()
        compose.openWorkspaceMenu("plans")
        val name = "Rail story ${System.nanoTime()}"
        compose.onNodeWithTag("field:map-name").performTextInput(name)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:create-map"))
        compose.onNodeWithTag("action:create-map").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:$name"))
        compose.onNodeWithTag("map:item:$name").performClick()
        compose.openWorkspaceMenu("objects")
        CurvedRailStory.selection = compose.onAllNodesWithTag("map:selection").fetchSemanticsNodes()
            .map { node ->
                node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString { it.text }
            }
        CurvedRailStory.propertiesBounds = compose.onAllNodesWithTag("action:selection-properties")
            .fetchSemanticsNodes().firstOrNull()?.boundsInRoot
        compose.openWorkspaceMenu("display")
        compose.onNodeWithTag("action:zoom-in").performClick()
        CurvedRailStory.canvasBounds = compose.onNodeWithTag("map:geometry-preview").fetchSemanticsNode().boundsInRoot
        CurvedRailStory.viewportZoom = compose.onNodeWithTag("map:viewport-zoom").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString { it.text }
    }

    @When("the gardener scrolls the menu rail to its last command")
    fun scrollRailToLastCommand() {
        val initialLastCommandBounds =
            compose.onNodeWithTag("workspace:rail:display").fetchSemanticsNode().boundsInRoot
        listOf("add", "properties", "objects", "plans", "display").forEach { menu ->
            compose.onNodeWithTag("workspace:rail:$menu").performTouchInput { swipeUp() }
        }
        val lastCommandBounds = compose.onNodeWithTag("workspace:rail:display").fetchSemanticsNode().boundsInRoot
        assertTrue("Scrolling the rail must bring its last command into view", lastCommandBounds != initialLastCommandBounds)
        val lastCommand = compose.onNodeWithTag("workspace:rail:display")
        lastCommand.performTouchInput { swipeUp() }
        val railEndBounds = lastCommand.fetchSemanticsNode().boundsInRoot
        lastCommand.performTouchInput { swipeUp() }
        assertEquals(railEndBounds, lastCommand.fetchSemanticsNode().boundsInRoot)
    }

    @Then("all five menu commands remain accessible in their stable order")
    fun commandsRemainReachable() {
        val accessibleOrder = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().children.mapNotNull { node ->
            if (node.config.contains(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription)) {
                node.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].singleOrNull()
            } else null
        }
        assertEquals(descriptions, accessibleOrder)
        menus.forEachIndexed { index, menu ->
            val entry = compose.onNodeWithTag("workspace:rail:$menu")
            entry.assertContentDescriptionEquals(descriptions[index])
            entry.performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("workspace:menu:$menu").assertIsDisplayed()
        }
        compose.onNodeWithTag("workspace:return").assertIsDisplayed()
        compose.onNodeWithTag("workspace:undo").assertIsDisplayed()
        compose.onNodeWithTag("workspace:redo").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @Then("browsing the rail leaves the map view and selection unchanged")
    fun mapStateIsUnchanged() {
        val canvas = compose.onNodeWithTag("map:geometry-preview")
        assertEquals(CurvedRailStory.canvasBounds, canvas.fetchSemanticsNode().boundsInRoot)
        assertEquals(
            CurvedRailStory.viewportZoom,
            compose.onNodeWithTag("map:viewport-zoom").fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString { it.text },
        )
        compose.openWorkspaceMenu("objects")
        val currentSelection = compose.onAllNodesWithTag("map:selection").fetchSemanticsNodes()
            .map { node ->
                node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString { it.text }
            }
        assertEquals(CurvedRailStory.selection, currentSelection)
        val currentPropertiesBounds = compose.onAllNodesWithTag("action:selection-properties")
            .fetchSemanticsNodes().firstOrNull()?.boundsInRoot
        assertEquals(CurvedRailStory.propertiesBounds, currentPropertiesBounds)
    }
}

class MapDuplicationSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.navigateToWorkspaceTag(tag)
    }

    @When("the gardener cancels map duplication")
    fun cancel() {
        node("action:zoom-in").performClick()
        node("map:viewport-zoom").assertTextContains("125", substring = true)
        node("action:duplicate-map").performClick()
        node("field:duplicate-map-name").performTextInput("Cancelled")
        node("action:cancel-duplicate-map").performClick()
    }

    @Then("no copied map is created")
    fun noCopy() {
        compose.onNodeWithTag("map:item:Cancelled").assertDoesNotExist()
    }

    @When("the gardener duplicates the map as {string}")
    fun duplicate(name: String) {
        node("action:duplicate-map").performClick()
        node("field:duplicate-map-name").performTextInput(name)
        node("action:finish-duplicate-map").performClick()
    }

    @Then("the copied map contains the original plan")
    fun copied() {
        node("map:selected").assertTextContains("Copy", substring = true)
        node("map:viewport-zoom").assertTextContains("100", substring = true)
        node("map:object:bed:North").assertExists()
        node("map:object:planting:0").assertExists()
        ScreenScenario.completed = true
    }

    @When("the gardener undoes the copied map")
    fun undo() = node("workspace:undo").performClick()

    @Then("only the original map remains")
    fun original() {
        compose.onNodeWithTag("map:item:Copy").assertDoesNotExist()
        node("map:selected").assertTextContains("Original", substring = true)
    }

    @When("the gardener redoes the copied map")
    fun redo() = node("action:redo-duplicate-map").performClick()

    @When("the gardener edits the copied Planting")
    fun editCopy() {
        node("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").performTextClearance()
        compose.propertyNode("field:inspector:x").performTextInput("0,8")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
    }

    @Then("the original Planting remains unchanged")
    fun sourceUnchanged() {
        node("map:item:Original").performClick()
        node("map:viewport-zoom").assertTextContains("125", substring = true)
        node("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        node("map:item:Copy").performClick()
    }

    @Then("the copied Planting retains its independent edit")
    fun reopenedCopy() {
        node("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,8")
        ScreenScenario.completed = true
    }

    @When("the gardener starts a map duplication draft")
    fun startDraft() {
        node("action:duplicate-map").performClick()
        node("field:duplicate-map-name").performTextInput("Unfinished")
    }

    @Then("the map copy draft is cancelled before the transfer")
    fun transferCancelsDraft() {
        compose.onNodeWithTag("field:duplicate-map-name").assertDoesNotExist()
        node("action:placement-cancel").performClick()
        node("field:planting-edit:0-x").assertTextContains("1")
    }

    @Then("the copied map named {string} contains the original untransferred Planting")
    fun copiedWithoutTransfer(name: String) {
        node("map:selected").assertTextContains(name, substring = true)
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        node("field:planting-edit:0-x").assertTextContains("1")
        ScreenScenario.completed = true
    }

    @When("the gardener starts a selection copy instead")
    fun startSelectionCopy() {
        node("map:object:planting:0").performClick()
        compose.openProperties()
        compose.scrollInspectorTo("action:inspector:duplicate")
        compose.propertyNode("action:inspector:duplicate").performClick()
    }

    @Then("the map copy draft is cancelled before the selection copy")
    fun selectionCancelsDraft() {
        compose.onNodeWithTag("field:duplicate-map-name").assertDoesNotExist()
        node("placement:canvas").assertExists()
    }

    @Then("the map copy contains only the original Planting")
    fun copiedWithoutSelectionPreview() {
        node("map:selected").assertTextContains("After selection preview", substring = true)
        node("map:object:planting:0").assertExists()
        compose.onNodeWithTag("map:object:planting:1").assertDoesNotExist()
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        ScreenScenario.completed = true
    }
}

class GroupRotationSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @Given("the gardener has a Group with very small valid spacing and canopy dimensions")
    fun createsSmallGroup() {
        fun mapNode(tag: String) = compose.onNodeWithTag(tag).also {
            compose.navigateToWorkspaceTag(tag)
        }
        compose.enterGardenMaps()
        mapNode("field:map-name").performTextInput("Small group")
        mapNode("action:create-map").performClick()
        mapNode("action:area-rectangle").performClick()
        mapNode("field:bed-name").performTextInput("North")
        mapNode("action:add-bed").performClick()
        mapNode("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf("x" to "0,4", "y" to "0,4", "count" to "2", "in-row" to "0,00001",
            "orientation" to "0", "width" to "0,00001", "height" to "0,00001").forEach { (key, value) ->
            mapNode("field:group-new:$key").performTextInput(value)
        }
        mapNode("action:group-new:apply").performClick()
        mapNode("map:object:group:0").performClick()
    }

    private fun turnHandle(interrupt: Boolean, cancel: Boolean = false) {
        compose.ensureInspector()
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.onNodeWithTag("field:inspector:orientation").assertTextContains("0,0", substring = true)
        compose.navigateToWorkspaceTag("map:geometry-preview")
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val origin = viewport.worldToCanvas(GardenPoint(0.4, 0.4), Size(size.width.toFloat(), size.height.toFloat()))
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        canvas.performTouchInput {
            down(0, origin + Offset(0f, -80f * density))
            moveTo(0, origin + Offset(80f * density, 0f))
        }
        compose.onNodeWithTag("workspace:rail:properties").assertIsNotEnabled()
        canvas.performTouchInput {
            if (interrupt) {
                down(1, origin + Offset(0f, -40f * density))
                up(1)
            }
            if (cancel) cancel() else up(0)
        }
    }

    @When("the gardener turns the Group rotation handle")
    fun turnHandle() = turnHandle(false)

    @When("the gardener turns the Group rotation handle by 37 degrees")
    fun turnGridGroupHandle() {
        compose.navigateToWorkspaceTag("map:geometry-preview")
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val origin = viewport.worldToCanvas(GardenPoint(0.4, 0.4), Size(size.width.toFloat(), size.height.toFloat()))
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val radius = 80f * density
        val angle = Math.toRadians(37.0)
        canvas.performTouchInput {
            down(origin + Offset(0f, -radius))
            moveTo(origin + Offset((kotlin.math.sin(angle) * radius).toFloat(),
                (-kotlin.math.cos(angle) * radius * GardenMapCanvasViewport.GROUND_DEPTH_SCALE).toFloat()))
            up()
        }
    }

    @Then("the Group rotation is not snapped and can be undone")
    fun gridGroupRotationIsFree() {
        compose.ensureInspector()
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.assertNumericField("field:inspector:orientation", -37.0, 0.001)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.assertNumericField("field:inspector:orientation", 0.0)
        ScreenScenario.completed = true
    }

    @When("the gardener interrupts Group rotation with a second pointer")
    fun interrupt() = turnHandle(true)

    @When("the gardener cancels the Group rotation gesture")
    fun cancelRotation() = turnHandle(false, cancel = true)

    @Then("the Group angle changes and Undo restores it")
    fun angleUndo() {
        compose.ensureInspector()
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").assertTextContains("-90", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:orientation").assertTextContains("0,0", substring = true)
        compose.propertyNode("action:map-redo").performClick()
        compose.propertyNode("field:inspector:orientation").assertTextContains("-90", substring = true)
        ScreenScenario.completed = true
    }

    @Then("the Group angle remains unchanged without a rotation history entry")
    fun interrupted() {
        compose.ensureInspector()
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").assertTextContains("0,0", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("map:object:group:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener applies an exact Group rotation")
    fun applyAngle() {
        compose.ensureInspector()
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").performTextClearance()
        compose.propertyNode("field:inspector:orientation").performTextInput("90")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").assertIsEnabled()
        compose.propertyNode("action:inspector:apply").performClick()
    }

    @Then("the vacancy survives rotation and one-step Undo and Redo")
    fun vacancyUndoRedo() {
        compose.scrollInspectorTo("group:vacancies")
        compose.onNodeWithTag("group:vacancies").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:orientation").assertTextContains("0,0", substring = true)
        compose.propertyNode("action:map-redo").performClick()
        compose.propertyNode("field:inspector:orientation").assertTextContains("90", substring = true)
        compose.scrollInspectorTo("group:vacancies")
        compose.onNodeWithTag("group:vacancies").assertTextContains("2", substring = true)
        ScreenScenario.completed = true
    }

    @Then("the second member turns around the Group origin")
    fun memberTurns() {
        compose.ensureInspector()
    compose.onNodeWithTag("field:inspector:width").assertDoesNotExist()
    compose.onNodeWithTag("field:inspector:height").assertDoesNotExist()
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:1").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,4", substring = true)
        compose.propertyNode("field:inspector:y").assertTextContains("0,7", substring = true)
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").assertTextContains("90", substring = true)
        ScreenScenario.completed = true
    }

    @Then("the Group angle is ninety degrees")
    fun smallGroupTurns() {
        compose.ensureInspector()
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").assertTextContains("90", substring = true)
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("map:object:group:0")
        compose.onNodeWithTag("map:object:group:0").performClick()
        compose.openProperties()
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").assertTextContains("90", substring = true)
        ScreenScenario.completed = true
    }
}

class GardenCanvasDuplicationSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private fun mapNode(tag: String) = compose.onNodeWithTag(tag).also {
        compose.navigateToWorkspaceTag(tag)
    }

    @When("the gardener previews and cancels a duplicate Planting")
    fun cancelDuplicate() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.ensureCommonProperties()
        mapNode("action:duplicate").performClick()
        mapNode("field:duplicate-x").performTextInput("0,8")
        mapNode("field:duplicate-y").performTextInput("0,5")
        mapNode("action:placement-cancel").performClick()
        compose.onNodeWithTag("map:object:planting:1").assertDoesNotExist()
    }

    @Then("a duplicate can be placed and undone")
    fun finishAndUndo() {
        compose.ensureCommonProperties()
        mapNode("action:duplicate").performClick()
        mapNode("field:duplicate-x").performTextInput("0,8")
        mapNode("field:duplicate-y").performTextInput("0,5")
        mapNode("action:placement-finish").performClick()
        mapNode("map:object:planting:1").assertIsDisplayed()
        mapNode("workspace:undo").performClick()
        compose.onNodeWithTag("map:object:planting:1").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener duplicates the selected Planting from the inspector")
    fun duplicateSingle() {
        mapNode("action:pan-up").performClick()
        compose.ensureInspector()
        compose.scrollInspectorTo("action:inspector:duplicate")
        compose.propertyNode("action:inspector:duplicate").performClick()
        val canvas = mapNode("placement:canvas")
        assertEquals(compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().boundsInRoot,
            canvas.fetchSemanticsNode().boundsInRoot)
        val pixels = canvas.fetchSemanticsNode().size
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            .panBy(Offset(0f, -32f))
        val destination = viewport.worldToCanvas(GardenPoint(0.8, 0.5), Size(pixels.width.toFloat(), pixels.height.toFloat()))
        canvas.performTouchInput { click(destination) }
        mapNode("action:placement-finish").performClick()
    }

    @Then("the independent copy survives undo, redo, and reopening")
    fun singleUndoRedoAndReopen() {
        mapNode("map:object:planting:1").assertIsDisplayed()
        mapNode("workspace:undo").performClick()
        compose.onNodeWithTag("map:object:planting:1").assertDoesNotExist()
        mapNode("workspace:redo").performClick()
        mapNode("map:object:planting:1").assertIsDisplayed()
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
        mapNode("map:object:planting:1").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,9")
        ScreenScenario.completed = true
    }

    @When("the gardener duplicates the Bed, Group, and member together")
    fun duplicateNested() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:bed:North").performClick()
        mapNode("map:object:group:0").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.ensureCommonProperties()
        mapNode("action:duplicate").performClick()
        mapNode("field:duplicate-x").performTextInput("1,5")
        mapNode("field:duplicate-y").performTextInput("0,25")
        mapNode("action:placement-finish").performClick()
    }

    @Then("the copied arrangement is one undoable edit")
    fun nestedUndo() {
        mapNode("map:object:bed:North (1)").assertIsDisplayed()
        mapNode("map:object:group:1").assertIsDisplayed()
        mapNode("map:object:planting:3").assertIsDisplayed()
        compose.onNodeWithTag("map:object:planting:4").assertDoesNotExist()
        mapNode("workspace:undo").performClick()
        compose.onNodeWithTag("map:object:bed:North (1)").assertDoesNotExist()
        compose.onNodeWithTag("map:object:group:1").assertDoesNotExist()
        compose.onNodeWithTag("map:object:planting:2").assertDoesNotExist()
        mapNode("workspace:redo").performClick()
        mapNode("map:object:group:1").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @When("the gardener places a copy of one Group member")
    fun duplicateMember() {
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.scrollInspectorTo("action:inspector:duplicate")
        compose.propertyNode("action:inspector:duplicate").performClick()
        mapNode("field:duplicate-x").performTextInput("0,8")
        mapNode("field:duplicate-y").performTextInput("0,8")
        mapNode("action:placement-finish").performClick()
    }

    @Then("the copied Planting remains a Group member")
    fun memberRetained() {
        mapNode("map:object:planting:2").performClick()
        compose.openProperties()
        compose.onNodeWithTag("action:group-member:detach").assertExists()
        ScreenScenario.completed = true
    }

    @When("the gardener attempts to duplicate a selection containing the Growing Area")
    fun duplicateArea() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:area").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.ensureCommonProperties()
        mapNode("action:duplicate").performClick()
    }

    @Then("the Duplicate map guidance is shown and no preview starts")
    fun areaRejected() {
        compose.onNodeWithTag("message:duplicate-area").assertTextContains("Dupliquer la carte", substring = true)
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener previews an invalid duplicate destination")
    fun invalidDestination() {
        compose.ensureInspector()
        compose.scrollInspectorTo("action:inspector:duplicate")
        compose.propertyNode("action:inspector:duplicate").performClick()
        mapNode("field:duplicate-x").performTextInput("8")
        mapNode("field:duplicate-y").performTextInput("0,5")
    }

    @Then("finishing is disabled and cancellation leaves the Planting unchanged")
    fun invalidRejected() {
        mapNode("message:placement-invalid").assertIsDisplayed()
        mapNode("action:placement-finish").assertIsNotEnabled()
        mapNode("action:placement-cancel").performClick()
        compose.onNodeWithTag("map:object:planting:1").assertDoesNotExist()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        ScreenScenario.completed = true
    }

    @When("the gardener restarts during a duplicate preview")
    fun restartPreview() {
        compose.ensureInspector()
        compose.scrollInspectorTo("action:inspector:duplicate")
        compose.propertyNode("action:inspector:duplicate").performClick()
        mapNode("field:duplicate-x").performTextInput("0,8")
        mapNode("field:duplicate-y").performTextInput("0,5")
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
    }

    @Then("only the original Planting is present")
    fun previewNotSaved() {
        mapNode("map:object:planting:0").assertIsDisplayed()
        compose.onNodeWithTag("map:object:planting:1").assertDoesNotExist()
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        ScreenScenario.completed = true
    }
}

class GardenCanvasDeletionSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private fun mapNode(tag: String) = compose.onNodeWithTag(tag).also {
        compose.navigateToWorkspaceTag(tag)
    }

    @When("the gardener cancels and confirms deletion of a nested selection")
    fun deleteNested() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:bed:North").performClick()
        mapNode("map:object:group:0").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.ensureCommonProperties()
        mapNode("action:multi-delete").performClick()
        compose.onNodeWithTag("dialog:delete:contents").assertTextContains("North", substring = true)
        compose.onNodeWithTag("dialog:delete:contents").assertTextContains("Tomate", substring = true)
        compose.onNodeWithTag("dialog:delete:cancel").performClick()
        mapNode("multi:count").assertTextContains("3", substring = true)
        mapNode("action:multi-delete").performClick()
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
    }

    @Then("the complete Bed graph can be undone and redone")
    fun undoRedo() {
        mapNode("map:objects")
        compose.onNodeWithTag("map:object:bed:North").assertDoesNotExist()
        compose.onNodeWithTag("map:object:group:0").assertDoesNotExist()
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        mapNode("action:multi-undo").performClick()
        mapNode("map:object:bed:North").assertIsDisplayed()
        mapNode("map:object:group:0").assertIsDisplayed()
        mapNode("map:object:planting:1").assertIsDisplayed()
        mapNode("action:multi-redo").performClick()
        compose.onNodeWithTag("map:object:bed:North").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener confirms deletion of one Group member")
    fun deleteMember() {
        compose.ensureInspector()
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:1").performClick()
        compose.propertyNode("action:group-member:delete").performClick()
        compose.onNodeWithTag("dialog:delete:cancel").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,7")
        compose.propertyNode("action:group-member:delete").performClick()
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
    }

    @Then("the vacancy and surviving member can be undone, redone, and reopened")
    fun memberHistoryAndPersistence() {
        compose.ensureInspector()
        compose.scrollInspectorTo("group:vacancies")
        compose.onNodeWithTag("group:vacancies").assertTextContains("2", substring = true)
        compose.onNodeWithTag("group:active").assertTextContains("1", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("group:active").assertTextContains("2", substring = true)
        compose.propertyNode("action:map-redo").performClick()
        compose.onNodeWithTag("group:active").assertTextContains("1", substring = true)
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
        mapNode("map:object:group:0").performClick()
        compose.ensureInspector()
        compose.scrollInspectorTo("group:vacancies")
        compose.onNodeWithTag("group:vacancies").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:0").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,4")
        ScreenScenario.completed = true
    }

    @When("the gardener confirms deletion of the Growing Area")
    fun deleteArea() {
        compose.ensureInspector()
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:area").performClick()
        compose.scrollInspectorTo("action:delete-selection")
        compose.onNodeWithTag("action:delete-selection").performClick()
        compose.onNodeWithTag("dialog:delete:contents").assertTextContains("North", substring = true)
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
    }

    @Then("the complete Growing Area graph can be undone and redone")
    fun areaHistory() {
        compose.workspaceCanvas().assertIsDisplayed()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
        compose.openWorkspaceMenu("objects")
        compose.onNodeWithTag("map:object:area").assertDoesNotExist()
        mapNode("workspace:undo").performClick()
        mapNode("map:object:group:0").assertIsDisplayed()
        mapNode("map:object:planting:1").assertIsDisplayed()
        mapNode("workspace:redo").performClick()
        compose.workspaceCanvas().assertIsDisplayed()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
        compose.openWorkspaceMenu("objects")
        compose.onNodeWithTag("map:object:area").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener confirms deletion of the standalone Planting")
    fun deleteStandalone() {
        compose.ensureInspector()
        compose.scrollInspectorTo("action:delete-selection")
        compose.onNodeWithTag("action:delete-selection").performClick()
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
    }

    @Then("the Planting deletion can be undone and redone")
    fun plantingHistory() {
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        mapNode("workspace:undo").performClick()
        mapNode("map:object:planting:0").assertIsDisplayed()
        mapNode("workspace:redo").performClick()
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }
}

class GardenBedTransferSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.navigateToWorkspaceTag(tag)
    }

    @Given("the gardener creates a second Bed for transfer")
    fun secondBed() {
        node("action:placement-bed-rectangle").performClick()
        node("field:placement-name").performTextInput("Destination")
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("2")
        node("action:placement-finish").performClick()
    }

    @When("the gardener previews moving the Planting to the second Bed")
    fun preview() {
        node("map:object:planting:0").performClick()
        node("action:pan-up").performClick()
        compose.openProperties()
        compose.scrollInspectorTo("action:move-to-bed")
        compose.onNodeWithTag("action:move-to-bed").performClick()
        node("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:Destination").performClick()
        val canvas = node("placement:canvas")
        assertEquals(compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().boundsInRoot,
            canvas.fetchSemanticsNode().boundsInRoot)
        val size = canvas.fetchSemanticsNode().size
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            .panBy(Offset(0f, -32f))
        val destination = viewport.worldToCanvas(GardenPoint(2.5, 0.5), Size(size.width.toFloat(), size.height.toFloat()))
        canvas.performTouchInput { click(destination) }
        node("field:placement-x").assertTextContains("2,5")
        node("field:placement-y").assertTextContains("0,5")
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("2,5")
        node("field:placement-y").performTextClearance()
        compose.onNodeWithTag("field:placement-y").performTextInput("0,5")
    }

    @Then("the transfer can be completed and undone")
    fun finishAndUndo() {
        node("action:placement-finish").performClick()
        node("field:planting-edit:0-x").assertTextContains("2,5")
        node("workspace:undo").performClick()
        node("field:planting-edit:0-x").assertTextContains("1")
        node("workspace:redo").performClick()
        node("field:planting-edit:0-x").assertTextContains("2,5")
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
        node("field:planting-edit:0-x").assertTextContains("2,5")
        ScreenScenario.completed = true
    }

    @When("the gardener rejects and cancels an invalid transfer")
    fun cancelInvalid() {
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("10")
        node("message:placement-invalid").assertIsDisplayed()
        node("action:placement-finish").performClick()
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("2,05")
        node("message:transfer-outside").assertIsDisplayed()
        node("action:placement-cancel").performClick()
        node("field:planting-edit:0-x").assertTextContains("1")
    }

    @Then("reopening keeps the original Planting position")
    fun reopened() {
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
        node("field:planting-edit:0-x").assertTextContains("1")
        ScreenScenario.completed = true
    }

    @Then("reopening cancels the unfinished transfer")
    fun interrupted() {
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        node("field:planting-edit:0-x").assertTextContains("1")
        ScreenScenario.completed = true
    }

    @When("the gardener detaches a member and moves the Group")
    fun moveGroup() {
        node("map:object:planting:1").performClick()
        compose.openProperties()
        compose.scrollInspectorTo("action:group-member:detach")
        compose.onNodeWithTag("action:group-member:detach").performClick()
        compose.scrollInspectorTo("group:active")
        compose.onNodeWithTag("group:active").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("action:move-to-bed")
        compose.onNodeWithTag("action:move-to-bed").performClick()
        node("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:Destination").performClick()
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("2,5")
        node("field:placement-y").performTextClearance()
        compose.onNodeWithTag("field:placement-y").performTextInput("0,5")
        node("action:placement-finish").performClick()
    }

    @Then("the Group and its vacancy move together and can be undone")
    fun groupUndo() {
        node("field:planting-edit:0-x").assertTextContains("2,5")
        node("field:planting-edit:1-x").assertTextContains("1,2")
        node("workspace:undo").performClick()
        node("field:planting-edit:0-x").assertTextContains("0,9")
        ScreenScenario.completed = true
    }

    @When("the gardener detaches and transfers one member")
    fun detachAndTransfer() {
        node("map:object:planting:1").performClick()
        compose.openProperties()
        compose.onNodeWithTag("action:move-to-bed").assertDoesNotExist()
        compose.scrollInspectorTo("action:group-member:detach")
        compose.onNodeWithTag("action:group-member:detach").performClick()
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        node("map:object:planting:1").performClick()
        compose.openProperties()
        compose.scrollInspectorTo("action:move-to-bed")
        compose.onNodeWithTag("action:move-to-bed").performClick()
        node("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:Destination").performClick()
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("2,5")
        node("field:placement-y").performTextClearance()
        compose.onNodeWithTag("field:placement-y").performTextInput("0,5")
        node("action:placement-finish").performClick()
    }

    @Then("Undo restores the detached member and its source vacancy")
    fun detachedUndo() {
        node("field:planting-edit:1-x").assertTextContains("2,5")
        node("workspace:undo").performClick()
        node("field:planting-edit:1-x").assertTextContains("1,2")
        node("map:object:group:0").performClick()
        compose.openProperties()
        compose.scrollInspectorTo("group:active")
        compose.onNodeWithTag("group:active").assertTextContains("2", substring = true)
        ScreenScenario.completed = true
    }
}

class GardenCanvasMultiSelectionSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private fun mapNode(tag: String) = compose.onNodeWithTag(tag).also {
        compose.navigateToWorkspaceTag(tag)
    }

    private fun addTomatoAt(x: String) {
        mapNode("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf(
            "planting-x" to x,
            "planting-y" to "0,5",
            "planting-width" to "0,2",
            "planting-height" to "0,2",
        ).forEach { (tag, value) ->
            mapNode("field:$tag").performTextClearance()
            compose.onNodeWithTag("field:$tag").performTextInput(value)
        }
        mapNode("action:add-planting").assertIsEnabled().performClick()
    }

    @When("the gardener toggles multiple selection membership")
    fun toggleMembership() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:bed:North").performClick()
        mapNode("map:object:planting:0").performClick()
        mapNode("multi:count").assertTextContains("2", substring = true)
        mapNode("map:object:planting:0").performClick()
    }

    @Then("the count changes and Clear removes the selection")
    fun clearSelection() {
        mapNode("multi:count").assertTextContains("1", substring = true)
        compose.ensureCommonProperties()
        mapNode("action:multi-clear").performClick()
        mapNode("multi:count").assertTextContains("0", substring = true)
        ScreenScenario.completed = true
    }

    private fun startMulti() {
        mapNode("action:multi-mode").performClick()
    }

    private fun gesture(x1: Double, y1: Double, x2: Double, y2: Double, cancel: Boolean = false) {
        val canvas = mapNode("map:geometry-preview")
        val pixels = canvas.fetchSemanticsNode().size
        val size = androidx.compose.ui.geometry.Size(pixels.width.toFloat(), pixels.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val from = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(x1, y1), size)
        val to = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(x2, y2), size)
        canvas.performTouchInput {
            down(from)
            moveTo(to)
            if (cancel) cancel() else up()
        }
    }

    @When("the gardener uses the marquee around part and then all of the Planting")
    fun marquee() {
        startMulti()
        gesture(0.3, 0.3, 0.55, 0.7)
        mapNode("multi:count").assertTextContains("0", substring = true)
        gesture(0.3, 0.3, 0.7, 0.7)
    }

    @Then("only the fully enclosed Planting is selected and tapping toggles it")
    fun marqueeResult() {
        mapNode("multi:count").assertTextContains("1", substring = true)
        val canvas = mapNode("map:geometry-preview")
        val pixels = canvas.fetchSemanticsNode().size
        val size = androidx.compose.ui.geometry.Size(pixels.width.toFloat(), pixels.height.toFloat())
        val p = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            .worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), size)
        canvas.performTouchInput { down(p); up() }
        mapNode("multi:count").assertTextContains("0", substring = true)
        ScreenScenario.completed = true
    }

    @When("the gardener moves the Bed, Group and member together numerically")
    fun moveNested() {
        startMulti()
        mapNode("map:object:bed:North").performClick()
        mapNode("map:object:group:0").performClick()
        mapNode("map:object:planting:0").performClick()
        mapNode("multi:count").assertTextContains("3", substring = true)
        compose.ensureCommonProperties()
        mapNode("field:multi-dx").performTextClearance()
        compose.onNodeWithTag("field:multi-dx").performTextInput("0,4")
        mapNode("action:multi-move").performClick()
    }

    @Then("their movement is one reversible edit")
    fun verifyNested() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:group:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,8")
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:bed:North").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,65")
        compose.propertyNode("action:inspector:close").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,8")
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,4")
        compose.scrollInspectorTo("action:map-redo")
        compose.onNodeWithTag("action:map-redo").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,8")
        ScreenScenario.completed = true
    }

    @When("the gardener attempts invalid and interrupted multiple movements")
    fun invalidAndCancel() {
        startMulti()
        mapNode("map:object:planting:0").performClick()
        gesture(0.5, 0.5, 0.8, 0.5, cancel = true)
        compose.ensureCommonProperties()
        mapNode("field:multi-dx").performTextClearance()
        compose.onNodeWithTag("field:multi-dx").performTextInput("5")
        mapNode("action:multi-move").performClick()
        compose.onNodeWithTag("message:map-geometry-error").assertIsDisplayed()
    }

    @Then("the Planting retains its original coordinate")
    fun verifyUnchanged() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        ScreenScenario.completed = true
    }

    @When("the gardener drags the selected Bed and its Planting")
    fun dragNested() {
        startMulti()
        mapNode("map:object:bed:North").performClick()
        mapNode("map:object:planting:0").performClick()
        gesture(0.5, 0.5, 0.9, 0.5)
    }

    @Then("the Planting moved once and can be undone")
    fun draggedOnce() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,9")
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        ScreenScenario.completed = true
    }

    @Then("the snapped nested selection moves once and can be undone")
    fun snappedNestedSelection() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.assertNumericField("field:inspector:x", 1.0)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        ScreenScenario.completed = true
    }

    @When("the gardener snaps two independent Plantings east")
    fun snapIndependentPlantings() {
        addTomatoAt("0,6")
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        mapNode("map:object:planting:1").performClick()
        gesture(0.5, 0.5, 0.9, 0.5)
    }

    @Then("the snapped Plantings keep their original separation and undo together")
    fun verifyIndependentSnappedPlantings() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.assertNumericField("field:inspector:x", 1.0)
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:1").performClick()
        compose.assertNumericField("field:inspector:x", 1.1)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.assertNumericField("field:inspector:x", 0.6)
        ScreenScenario.completed = true
    }

    @When("the gardener moves two Plantings where only one would leave the Bed")
    fun mixedInvalid() {
        addTomatoAt("1,2")
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        mapNode("map:object:planting:1").performClick()
        mapNode("multi:count").assertTextContains("2", substring = true)
        compose.ensureCommonProperties()
        mapNode("field:multi-dx").performTextClearance()
        compose.onNodeWithTag("field:multi-dx").performTextInput("0,2")
        mapNode("action:multi-move").performClick()
        compose.onNodeWithTag("message:map-geometry-error").assertIsDisplayed()
    }

    @Then("both Plantings retain their original coordinates")
    fun mixedUnchanged() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:1").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("1,2")
        ScreenScenario.completed = true
    }

    @When("the gardener starts and cancels placement from multiple selection")
    fun switchToPlacement() {
        startMulti()
        mapNode("map:object:planting:0").performClick()
        mapNode("action:placement-planting").performClick()
        mapNode("action:placement-cancel").performClick()
    }

    @Then("the original Planting is still available and the temporary selection is cleared")
    fun selectionClearedAfterPlacement() {
        mapNode("action:multi-mode").performClick()
        mapNode("multi:count").assertTextContains("0", substring = true)
        mapNode("map:object:planting:0").performClick()
        mapNode("multi:count").assertTextContains("1", substring = true)
        ScreenScenario.completed = true
    }

    @When("the gardener moves the Bed and Planting one foot east")
    fun moveInFeet() {
        mapNode("map:unit:IMPERIAL").performClick()
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:bed:North").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.ensureCommonProperties()
        mapNode("field:multi-dx").performTextClearance()
        compose.onNodeWithTag("field:multi-dx").performTextInput("1")
        mapNode("action:multi-move").performClick()
        mapNode("map:unit:METRIC").performClick()
    }

    @Then("the Planting has moved 0.3048 metres")
    fun verifiesFeetConverted() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,8048")
        ScreenScenario.completed = true
    }

    @When("the gardener selects and moves a rotated Planting using a marquee")
    fun marqueeRotatedPlanting() {
        compose.ensureInspector()
        compose.propertyNode("field:inspector:width").performTextClearance()
        compose.propertyNode("field:inspector:width").performTextInput("0,6")
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").performTextClearance()
        compose.propertyNode("field:inspector:orientation").performTextInput("45")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.propertyNode("action:inspector:close").performClick()
        mapNode("action:multi-mode").performClick()
        gesture(0.15, 0.35, 0.85, 0.65)
        mapNode("multi:count").assertTextContains("0", substring = true)
        gesture(0.15, 0.15, 0.85, 0.85)
        mapNode("multi:count").assertTextContains("1", substring = true)
        compose.ensureCommonProperties()
        mapNode("field:multi-dx").performTextClearance()
        compose.onNodeWithTag("field:multi-dx").performTextInput("0,2")
        mapNode("action:multi-move").performClick()
    }

    @Then("its orientation and the movement remain reversible")
    fun rotatedMovementUndo() {
        mapNode("action:multi-mode").performClick()
        mapNode("map:object:planting:0").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,7")
        compose.scrollInspectorTo("field:inspector:orientation")
        compose.propertyNode("field:inspector:orientation").assertTextContains("45,0")
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        compose.propertyNode("field:inspector:orientation").assertTextContains("45,0")
        ScreenScenario.completed = true
    }
}

class PlantingOrientationSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private fun field(tag: String) = compose.onNodeWithTag(tag).also {
        compose.ensureInspector()
        compose.scrollInspectorTo(tag)
    }

    @When("the gardener sets the Planting orientation to 45 degrees")
    fun setGridCanopyOrientation() {
        field("field:inspector:orientation").performTextClearance()
        compose.propertyNode("field:inspector:orientation").performTextInput("45")
        field("action:inspector:apply").performClick()
    }

    @When("the gardener drags the rotated canopy width handle")
    fun dragRotatedGridCanopyWidth() {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val direction = Offset(0.70710677f, -0.70710677f * GardenMapCanvasViewport.GROUND_DEPTH_SCALE)
        val start = center + direction / direction.getDistance() * (48f * density)
        canvas.performTouchInput { down(start); moveTo(start + direction * (viewport.pixelsPerMeter(canvasSize) * 0.3f)); up() }
    }

    @Then("the rotated canopy snaps along its axis and can be undone")
    fun rotatedGridCanopyCanBeUndone() {
        field("field:inspector:width")
        compose.assertNumericField("field:inspector:width", 0.7071)
        field("action:map-undo").performClick()
        compose.assertNumericField("field:inspector:width", 0.2)
        compose.assertNumericField("field:inspector:orientation", 45.0)
        ScreenScenario.completed = true
    }

    @When("the gardener drags the canopy width handle by 0.3 metres")
    fun dragGridWidth() {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val start = center + Offset(48f * density, 0f)
        canvas.performTouchInput { down(start); moveTo(start + Offset(viewport.pixelsPerMeter(canvasSize) * 0.3f, 0f)); up() }
    }

    @When("the gardener drags the canopy height handle by 0.3 metres")
    fun dragGridHeight() {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val start = center - Offset(0f, 48f * density)
        canvas.performTouchInput {
            down(start)
            moveTo(start - Offset(0f, viewport.pixelsPerMeter(canvasSize) * 0.3f * GardenMapCanvasViewport.GROUND_DEPTH_SCALE))
            up()
        }
    }

    private fun dragWidth(cancel: Boolean) {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val start = center + Offset(48f * density, 0f)
        canvas.performTouchInput { down(start); moveTo(start + Offset(viewport.pixelsPerMeter(canvasSize) * 0.4f, 0f)) }
        compose.onNodeWithTag("workspace:rail:properties").assertIsNotEnabled()
        canvas.performTouchInput { if (cancel) cancel() else up() }
    }

    @When("the gardener drags the canopy width handle")
    fun dragWidth() = dragWidth(false)

    @When("the gardener interrupts a canopy resize")
    fun interruptWidth() = dragWidth(true)

    @When("the gardener interrupts a resize with a second pointer")
    fun interruptWithSecondPointer() {
        compose.navigateToWorkspaceTag("map:geometry-preview")
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val start = center + Offset(48f * density, 0f)
        canvas.performTouchInput {
            down(0, start)
            moveTo(0, start + Offset(viewport.pixelsPerMeter(canvasSize) * 0.4f, 0f))
            down(1, start + Offset(0f, -30f))
            up(1)
            up(0)
        }
    }

    @When("the gardener previews an invalid canopy width")
    fun previewInvalidWidth() {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val start = center + Offset(48f * density, 0f)
        canvas.performTouchInput { down(start); moveTo(start - Offset(30f * density, 0f)) }
    }

    @Then("the invalid canopy is rejected without a resize history entry")
    fun rejectInvalidWidth() {
        compose.onNodeWithTag("message:movement-preview-invalid").assertExists()
        compose.workspaceCanvas().performTouchInput { up() }
        field("field:inspector:width").assertTextContains("0,2")
        field("action:map-undo").performClick()
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @Then("the canopy size remains unchanged with no resize history entry")
    fun cancelledWidth() {
        field("field:inspector:width").assertTextContains("0,2")
        field("action:map-undo").performClick()
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener turns the rotation handle")
    fun turnHandle() {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        canvas.performTouchInput { down(center + Offset(0f, -96f * density)); moveTo(center + Offset(96f * density, 0f)) }
        compose.onNodeWithTag("workspace:rail:properties").assertIsNotEnabled()
        canvas.performTouchInput { up() }
    }

    @Then("the Planting angle changes and Undo restores it")
    fun angleUndo() {
        val text = field("field:inspector:orientation").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text
        assertEquals(-90.0, text.replace(',', '.').toDouble(), 0.01)
        field("action:map-undo").performClick()
        field("field:inspector:orientation").assertTextContains("0,0")
        ScreenScenario.completed = true
    }

    @Then("the canopy width changes and Undo restores it")
    fun widthUndo() {
        field("field:inspector:width").assertTextContains("1")
        field("action:map-undo").performClick()
        field("field:inspector:width").assertTextContains("0,2")
        ScreenScenario.completed = true
    }

    @When("the gardener drags the canopy height handle")
    fun dragHeight() {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val center = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), canvasSize)
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val start = center - Offset(0f, 48f * density)
        canvas.performTouchInput {
            down(start)
            moveTo(start - Offset(0f, viewport.pixelsPerMeter(canvasSize) * 0.4f * GardenMapCanvasViewport.GROUND_DEPTH_SCALE))
            up()
        }
    }

    @Then("the canopy height changes and Undo restores it")
    fun heightUndo() {
        field("field:inspector:height").assertTextContains("1")
        field("action:map-undo").performClick()
        field("field:inspector:height").assertTextContains("0,2")
        ScreenScenario.completed = true
    }

    @When("the gardener applies exact canopy dimensions and orientation")
    fun applyCanopy() {
        listOf("width" to "0,6", "height" to "0,8", "orientation" to "45").forEach { (key, value) ->
            field("field:inspector:$key").performTextClearance()
            compose.propertyNode("field:inspector:$key").performTextInput(value)
        }
        field("action:inspector:apply").performClick()
    }

    @Then("the dimensions and orientation can be undone and redone together")
    fun undoRedo() {
        field("field:inspector:orientation").assertTextContains("45,0")
        field("action:map-undo").performClick()
        field("field:inspector:width").assertTextContains("0,2")
        field("field:inspector:orientation").assertTextContains("0,0")
        field("action:map-redo").performClick()
        field("field:inspector:width").assertTextContains("0,6")
        field("field:inspector:height").assertTextContains("0,8")
        field("field:inspector:orientation").assertTextContains("45,0")
        ScreenScenario.completed = true
    }
}

class GardenBoundarySteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    private fun selectBed() {
        compose.navigateToWorkspaceTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").performClick()
        compose.ensureInspector()
    }

    private fun dragCorner(zoom: Boolean = false, cancelGesture: Boolean = false) {
        if (zoom) {
            compose.navigateToWorkspaceTag("action:zoom-in")
            compose.onNodeWithTag("action:zoom-in").performClick()
            compose.navigateToWorkspaceTag("map:object:bed:North")
            compose.onNodeWithTag("map:object:bed:North").performClick()
            compose.ensureInspector()
        } else selectBed()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        var viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        if (zoom) viewport = viewport.zoomBy(1.25f, Offset(canvasSize.width / 2, canvasSize.height / 2), canvasSize)
        val start = viewport.worldToCanvas(GardenPoint(1.25, 1.25), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(1.65, 1.65), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end) }
        compose.onNodeWithTag("workspace:rail:properties").assertIsNotEnabled()
        canvas.performTouchInput { if (cancelGesture) cancel() else up() }
    }

    @When("the gardener drags the Bed corner diagonally")
    fun dragBedCorner() = dragCorner()

    @When("the gardener zooms and drags the Bed corner diagonally")
    fun zoomAndDragBedCorner() = dragCorner(zoom = true)

    @When("the gardener cancels a Bed corner resize")
    fun cancelBedCorner() = dragCorner(cancelGesture = true)

    private fun assertCornerResize(expected: Double) {
        val coordinates = listOf(
            Triple(0, 0.25, 0.25), Triple(1, expected, 0.25),
            Triple(2, expected, expected), Triple(3, 0.25, expected),
        )
        fun check(points: List<Triple<Int, Double, Double>>) {
            for ((index, x, y) in points) {
                for ((axis, value) in listOf("x" to x, "y" to y)) {
                    val tag = "field:inspector:vertex-$index-$axis"
                    compose.scrollInspectorTo(tag)
                    compose.assertNumericField(tag, value, 1e-4)
                }
            }
        }
        check(coordinates)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        check(listOf(Triple(0, 0.25, 0.25), Triple(1, 1.25, 0.25),
            Triple(2, 1.25, 1.25), Triple(3, 0.25, 1.25)))
        ScreenScenario.completed = true
    }

    @Then("the Bed corner resize preserves its opposite corner and can be undone")
    fun cornerResize() = assertCornerResize(1.65)

    @Then("the snapped Bed corner resize preserves its opposite corner and can be undone")
    fun snappedCornerResize() = assertCornerResize(1.75)

    @When("the gardener drags the Bed edge by 0.4 metres")
    fun dragGridBedEdge() {
        selectBed()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(1.25, 0.75), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(1.65, 0.75), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @When("the gardener drags the Bed vertex east by 0.4 metres")
    fun dragGridBedVertex() {
        selectBed()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            .panBy(Offset(0f, -32f))
        val start = viewport.worldToCanvas(GardenPoint(1.25, 0.25), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(1.65, 0.25), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @When("the gardener adds a vertex after setting a high precision coordinate")
    fun addPreciseVertex() {
        selectBed()
        compose.scrollInspectorTo("field:inspector:vertex-0-x")
        compose.propertyNode("field:inspector:vertex-0-x").performTextClearance()
        compose.propertyNode("field:inspector:vertex-0-x").performTextInput("0,25001")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.scrollInspectorTo("action:boundary:add-0")
        compose.onNodeWithTag("action:boundary:add-0").performClick()
    }

    @Then("the new midpoint retains that precision")
    fun preciseMidpoint() {
        compose.scrollInspectorTo("field:inspector:vertex-1-x")
        compose.propertyNode("field:inspector:vertex-1-x").assertTextContains("0,750005")
        ScreenScenario.completed = true
    }

    @When("the gardener enters an edge offset without applying it")
    fun editEdgeOffsetDraft() {
        selectBed()
        compose.scrollInspectorTo("field:boundary:edge-1-dx")
        compose.onNodeWithTag("field:boundary:edge-1-dx").performTextClearance()
        compose.onNodeWithTag("field:boundary:edge-1-dx").performTextInput("0,25")
    }

    @Then("closing the inspector offers draft resolution")
    fun edgeDraftRequiresResolution() {
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.onNodeWithTag("dialog:draft:stay").assertExists()
        compose.onNodeWithTag("dialog:draft:discard").performClick()
        ScreenScenario.completed = true
    }

    @When("the gardener interrupts a Bed edge resize")
    fun cancelBedResize() {
        selectBed()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(1.25, 0.75), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(1.75, 0.75), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); cancel() }
    }

    @Then("the Bed resize is cancelled without an Undo entry")
    fun cancelledResizeHasNoHistory() {
        compose.propertyNode("field:inspector:width").assertTextContains("1")
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener zooms in before resizing the Bed")
    fun zoomBeforeBedResize() {
        compose.navigateToWorkspaceTag("action:zoom-in")
        compose.onNodeWithTag("action:zoom-in").performClick()
    }

    @When("the gardener pans up to keep the Bed visible")
    fun panUpForBedResize() {
        compose.navigateToWorkspaceTag("action:pan-up")
        compose.onNodeWithTag("action:pan-up").performClick()
    }

    @When("the gardener resizes the Bed by half a metre")
    fun zoomAndResizeBed() {
        compose.navigateToWorkspaceTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").performClick()
        compose.ensureInspector()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            .zoomBy(1.25f, Offset(canvasSize.width / 2, canvasSize.height / 2), canvasSize)
            .panBy(Offset(0f, -32f))
        val start = viewport.worldToCanvas(GardenPoint(1.25, 0.75), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(1.75, 0.75), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @Then("the Bed width is one and a half metres")
    fun zoomedBedWidth() {
        compose.propertyNode("field:inspector:width").assertTextContains("1,5")
        ScreenScenario.completed = true
    }

    @When("the gardener drags near the Bed edge handle")
    fun resizeFromEnlargedTarget() {
        compose.navigateToWorkspaceTag("action:pan-up")
        compose.onNodeWithTag("action:pan-up").performClick()
        selectBed()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0)).panBy(Offset(0f, -32f))
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density
        val offset = Offset(20f * density, 0f)
        val start = viewport.worldToCanvas(GardenPoint(1.25, 0.75), canvasSize) + offset
        val end = viewport.worldToCanvas(GardenPoint(1.75, 0.75), canvasSize) + offset
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    private fun dragPolygonHandle(start: GardenPoint, end: GardenPoint) {
        addVertex()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        canvas.performTouchInput {
            down(viewport.worldToCanvas(start, canvasSize))
            moveTo(viewport.worldToCanvas(end, canvasSize))
            up()
        }
    }

    @When("the gardener drags an added Bed vertex north")
    fun dragPolygonVertex() = dragPolygonHandle(GardenPoint(0.75, 0.25), GardenPoint(0.75, 0.6))

    @Then("the moved vertex has the new coordinate")
    fun polygonVertexMoved() {
        compose.scrollInspectorTo("field:inspector:vertex-1-y")
        compose.propertyNode("field:inspector:vertex-1-y").assertTextContains("0,6")
        ScreenScenario.completed = true
    }

    @Then("the polygon vertex snaps to half a metre")
    fun polygonVertexSnapped() {
        compose.scrollInspectorTo("field:inspector:vertex-1-y")
        compose.assertNumericField("field:inspector:vertex-1-y", 0.5)
        ScreenScenario.completed = true
    }

    @When("the gardener drags an added Bed edge north")
    fun dragPolygonEdge() = dragPolygonHandle(GardenPoint(1.0, 0.25), GardenPoint(1.0, 0.6))

    @Then("the two edge vertices have the new coordinate")
    fun polygonEdgeMoved() {
        compose.scrollInspectorTo("field:inspector:vertex-1-y")
        compose.propertyNode("field:inspector:vertex-1-y").assertTextContains("0,6")
        compose.scrollInspectorTo("field:inspector:vertex-2-y")
        compose.propertyNode("field:inspector:vertex-2-y").assertTextContains("0,6")
        ScreenScenario.completed = true
    }

    @Then("the polygon edge vertices snap to half a metre")
    fun polygonEdgeSnapped() {
        compose.scrollInspectorTo("field:inspector:vertex-1-y")
        compose.assertNumericField("field:inspector:vertex-1-y", 0.5)
        compose.scrollInspectorTo("field:inspector:vertex-2-y")
        compose.assertNumericField("field:inspector:vertex-2-y", 0.5)
        ScreenScenario.completed = true
    }

    @When("the gardener previews a Growing Area that excludes the Bed")
    fun previewInvalidContainment() {
        compose.navigateToWorkspaceTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.ensureInspector()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(4.0, 1.5), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(1.0, 1.5), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end) }
    }

    @Then("the containment preview is rejected on release")
    fun invalidContainmentRollsBack() {
        compose.onNodeWithTag("message:movement-preview-invalid").assertExists()
        compose.workspaceCanvas().performTouchInput { up() }
        compose.onNodeWithTag("message:map-geometry-error").assertExists()
        compose.propertyNode("field:inspector:width").assertTextContains("4")
        ScreenScenario.completed = true
    }

    @When("the gardener moves the Bed east edge by 0.25 metres numerically")
    fun moveEdgeNumerically() {
        selectBed()
        compose.scrollInspectorTo("field:boundary:edge-1-dx")
        compose.onNodeWithTag("field:boundary:edge-1-dx").performTextClearance()
        compose.onNodeWithTag("field:boundary:edge-1-dx").performTextInput("0,25")
        compose.scrollInspectorTo("action:boundary:move-1")
        compose.onNodeWithTag("action:boundary:move-1").performClick()
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
    }

    @Then("both edge vertices move by that distance")
    fun exactEdgeMoved() {
        compose.scrollInspectorTo("field:inspector:vertex-1-x")
        compose.propertyNode("field:inspector:vertex-1-x").assertTextContains("1,5")
        compose.scrollInspectorTo("field:inspector:vertex-2-x")
        compose.propertyNode("field:inspector:vertex-2-x").assertTextContains("1,5")
        ScreenScenario.completed = true
    }

    @When("the gardener resizes the selected Bed using its east edge handle")
    fun resizeBed() {
        selectBed()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(1.25, 0.75), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(1.75, 0.75), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @When("the gardener changes the second Bed vertex to 1.5 metres east")
    fun editVertex() {
        selectBed()
        compose.scrollInspectorTo("field:inspector:vertex-1-x")
        compose.propertyNode("field:inspector:vertex-1-x").performTextClearance()
        compose.propertyNode("field:inspector:vertex-1-x").performTextInput("1,5")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
    }

    @Then("the exact Bed vertex is saved without moving its Planting")
    fun exactVertexSaved() {
        compose.scrollInspectorTo("field:inspector:vertex-1-x")
        compose.propertyNode("field:inspector:vertex-1-x").assertTextContains("1,5")
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,5")
        ScreenScenario.completed = true
    }

    @When("the gardener adds a vertex on the first Bed edge and applies it")
    fun addVertex() {
        selectBed()
        compose.scrollInspectorTo("action:boundary:add-0")
        compose.onNodeWithTag("action:boundary:add-0").performClick()
        compose.scrollInspectorTo("field:inspector:vertex-4-x")
        compose.propertyNode("field:inspector:vertex-4-x").assertExists()
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
    }

    @Then("the added vertex can be removed and undone")
    fun removeVertex() {
        compose.scrollInspectorTo("action:boundary:remove-1")
        compose.onNodeWithTag("action:boundary:remove-1").performClick()
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.onNodeWithTag("field:inspector:vertex-4-x").assertDoesNotExist()
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.scrollInspectorTo("field:inspector:vertex-4-x")
        compose.propertyNode("field:inspector:vertex-4-x").assertExists()
        ScreenScenario.completed = true
    }

    @When("the gardener collapses the selected Bed edge in a preview")
    fun previewCollapsedEdge() {
        selectBed()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(1.25, 0.75), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(0.25, 0.75), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end) }
    }

    @Then("releasing restores the previous Bed without an Undo entry")
    fun invalidResizeRollsBack() {
        compose.onNodeWithTag("message:movement-preview-invalid").assertExists()
        compose.workspaceCanvas().performTouchInput { up() }
        compose.propertyNode("field:inspector:width").assertTextContains("1")
        compose.onNodeWithTag("message:map-geometry-error").assertExists()
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener previews an intersecting Bed vertex")
    fun previewIntersectingVertex() {
        addVertex()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(0.75, 0.25), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(2.0, 1.5), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end) }
    }

    @Then("the intersecting preview is rejected on release")
    fun intersectingPreviewRollsBack() {
        compose.onNodeWithTag("message:movement-preview-invalid").assertExists()
        compose.workspaceCanvas().performTouchInput { up() }
        compose.onNodeWithTag("message:map-geometry-error").assertExists()
        compose.propertyNode("field:inspector:vertex-1-x").assertTextContains("0,75")
        ScreenScenario.completed = true
    }

    @Then("the Bed resize is reversible and its Planting stays fixed")
    fun resizeIsReversible() {
        compose.scrollInspectorTo("field:inspector:width")
        compose.propertyNode("field:inspector:width").assertTextContains("1,5")
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:width").assertTextContains("1")
        compose.propertyNode("action:map-redo").performClick()
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,5")
        ScreenScenario.completed = true
    }
}

class GroupVacancySteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @Then("the Group inspector shows capacity and active membership")
    fun showsCapacityAndActiveMembers() {
        compose.ensureInspector()
        compose.scrollInspectorTo("group:capacity")
        compose.onNodeWithTag("group:capacity").assertTextContains("2", substring = true)
        compose.onNodeWithTag("group:active").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("field:inspector:count")
        compose.propertyNode("field:inspector:count").assertTextContains("Capacité de disposition", substring = true)
    }

    @When("the gardener deletes the second Group member")
    fun deletesMember() {
        compose.ensureInspector()
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:1").performClick()
        compose.scrollInspectorTo("action:group-member:delete")
        compose.onNodeWithTag("action:group-member:delete").performClick()
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
    }

    @Then("the Group has one active member and the original capacity")
    fun hasVacancy() {
        compose.scrollInspectorTo("group:capacity")
        compose.onNodeWithTag("group:capacity").assertTextContains("2", substring = true)
        compose.onNodeWithTag("group:active").assertTextContains("1", substring = true)
    }

    @When("the gardener cancels then confirms a layout reset")
    fun confirmsReset() {
        compose.scrollInspectorTo("action:group:reset")
        compose.onNodeWithTag("action:group:reset").performClick()
        compose.onNodeWithTag("dialog:group-reset:cancel").performClick()
        compose.onNodeWithTag("group:active").assertTextContains("1", substring = true)
        compose.onNodeWithTag("action:group:reset").performClick()
        compose.onNodeWithTag("dialog:group-reset:confirm").performClick()
    }

    @Then("reset fills the vacancy and Undo restores it")
    fun resetAndUndo() {
        compose.onNodeWithTag("group:active").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("group:active").assertTextContains("1", substring = true)
    }

    @When("the gardener reduces occupied capacity")
    fun reducesCapacity() {
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.scrollInspectorTo("field:inspector:count")
        compose.propertyNode("field:inspector:count").performTextClearance()
        compose.propertyNode("field:inspector:count").performTextInput("1")
        compose.propertyNode("field:inspector:columns").performTextClearance()
        compose.propertyNode("field:inspector:columns").performTextInput("1")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.onNodeWithTag("dialog:capacity:message").assertTextContains("2", substring = true)
        compose.onNodeWithTag("dialog:capacity:cancel").performClick()
        compose.scrollInspectorTo("group:capacity")
        compose.onNodeWithTag("group:capacity").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.onNodeWithTag("dialog:capacity:confirm").performClick()
    }

    @Then("removal is confirmed and the capacity change can be undone")
    fun capacityUndo() {
        compose.scrollInspectorTo("group:capacity")
        compose.onNodeWithTag("group:capacity").assertTextContains("1", substring = true)
        compose.onNodeWithTag("group:active").assertTextContains("1", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("group:capacity").assertTextContains("2", substring = true)
        compose.onNodeWithTag("group:active").assertTextContains("2", substring = true)
    }

    @When("the gardener detaches the second Group member")
    fun detachesMember() {
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:1").performClick()
        compose.scrollInspectorTo("action:group-member:detach")
        compose.onNodeWithTag("action:group-member:detach").performClick()
    }

    @Then("it remains a Planting and Undo restores its membership")
    fun detachAndUndo() {
        compose.onNodeWithTag("group:active").assertTextContains("1", substring = true)
        compose.onNodeWithTag("group:vacancies").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:1").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,7", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("action:group-member:detach").assertIsDisplayed()
    }

    @When("the gardener deletes every Group member")
    fun deleteEveryMember() {
        compose.onNodeWithTag("action:group-member:delete").performClick()
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:0").performClick()
        compose.onNodeWithTag("action:group-member:delete").performClick()
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
    }

    @Then("the empty Group can be reset and undone")
    fun emptyGroupReset() {
        compose.onNodeWithTag("group:active").assertTextContains("0", substring = true)
        compose.scrollInspectorTo("action:group:reset")
        compose.onNodeWithTag("action:group:reset").performClick()
        compose.onNodeWithTag("dialog:group-reset:confirm").performClick()
        compose.onNodeWithTag("group:active").assertTextContains("2", substring = true)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("group:active").assertTextContains("0", substring = true)
    }

    @When("the gardener removes the first member and changes Group spacing")
    fun removeFirstAndChangeSpacing() {
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:0").performClick()
        compose.onNodeWithTag("action:group-member:delete").performClick()
        compose.onNodeWithTag("dialog:delete:confirm").performClick()
        compose.onNodeWithTag("group:vacancies").assertTextContains("1", substring = true)
        compose.scrollInspectorTo("field:inspector:in-row")
        compose.propertyNode("field:inspector:in-row").performTextClearance()
        compose.propertyNode("field:inspector:in-row").performTextInput("0,6")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
    }

    @Then("the remaining member retains its layout position")
    fun remainingMemberRetainsPosition() {
        compose.scrollInspectorTo("action:inspector:choose-object")
        compose.propertyNode("action:inspector:choose-object").performClick()
        compose.onNodeWithTag("inspector:object:planting:0").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("1")
    }

    @When("the gardener reduces capacity using the Group form")
    fun reduceCapacityInForm() {
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("field:group-0:count")
        compose.onNodeWithTag("field:group-0:count").performTextClearance()
        compose.onNodeWithTag("field:group-0:count").performTextInput("1")
        compose.navigateToWorkspaceTag("action:group-0:apply")
        compose.onNodeWithTag("action:group-0:apply").performClick()
    }

    @Then("the form confirms the affected occupied position")
    fun formConfirmsRemoval() {
        compose.onNodeWithTag("dialog:capacity:message").assertTextContains("2", substring = true)
        compose.onNodeWithTag("dialog:capacity:confirm").performClick()
        compose.navigateToWorkspaceTag("map:object:group:0")
        compose.onNodeWithTag("map:object:group:0").performClick()
        compose.ensureInspector()
        compose.onNodeWithTag("group:capacity").assertTextContains("1", substring = true)
        compose.onNodeWithTag("group:active").assertTextContains("0", substring = true)
        ScreenScenario.completed = true
    }
}

class GardenCanvasMovementSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @When("the gardener drags the Growing Area east by 0.4 metres")
    fun dragGridGrowingArea() {
        compose.navigateToWorkspaceTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(3.0, 1.5), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(3.4, 1.5), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @Then("the snapped Growing Area carries its contents and can be undone")
    fun snappedAreaCarriesContents() {
        compose.ensureInspector()
        compose.assertNumericField("field:inspector:x", 0.5)
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.openProperties()
        compose.assertNumericField("field:inspector:x", 1.0)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.assertNumericField("field:inspector:x", 0.5)
        ScreenScenario.completed = true
    }

    @When("the gardener adjusts a Group member before snapping")
    fun adjustGroupMember() {
        compose.navigateToWorkspaceTag("map:object:planting:1")
        compose.onNodeWithTag("map:object:planting:1").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").performTextClearance()
        compose.propertyNode("field:inspector:x").performTextInput("0,73")
        compose.propertyNode("field:inspector:y").performTextClearance()
        compose.propertyNode("field:inspector:y").performTextInput("0,48")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("map:object:group:0")
        compose.onNodeWithTag("map:object:group:0").performClick()
    }

    @Then("the snapped Group retains the adjusted member offset")
    fun snappedGroupPreservesAdjustment() {
        compose.navigateToWorkspaceTag("field:planting-edit:1-x")
        compose.assertNumericField("field:planting-edit:1-x", 1.08)
        compose.assertNumericField("field:planting-edit:1-y", 0.58)
        ScreenScenario.completed = true
    }

    @When("the gardener enables a quarter metre measurement grid")
    fun enableMeasurementGrid() {
        compose.navigateToWorkspaceTag("field:grid-spacing")
        compose.onNodeWithTag("field:grid-spacing").performTextClearance()
        compose.onNodeWithTag("field:grid-spacing").performTextInput("0,25")
        compose.onNodeWithTag("action:grid-enable").performClick()
        compose.navigateToWorkspaceTag("map:geometry-preview")
    }

    @Given("the Planting is positioned at one metre north")
    fun positionPlantingForZoom() {
        compose.openProperties()
        compose.propertyNode("field:inspector:y").performTextClearance()
        compose.propertyNode("field:inspector:y").performTextInput("1")
        compose.propertyNode("action:inspector:apply").performClick()
        compose.propertyNode("action:inspector:close").performClick()
    }

    @When("the gardener switches the grid display to feet")
    fun displayGridInFeet() {
        compose.navigateToWorkspaceTag("map:unit:IMPERIAL")
        compose.onNodeWithTag("map:unit:IMPERIAL").performClick()
        compose.navigateToWorkspaceTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
    }

    @When("the gardener pans and drags the Planting by 0.4 metres")
    fun dragGridAfterPan() {
        compose.navigateToWorkspaceTag("action:pan-right")
        compose.onNodeWithTag("action:pan-right").performClick()
        compose.navigateToWorkspaceTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.navigateToWorkspaceTag("map:geometry-preview")
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0)).panBy(Offset(32f, 0f))
        val start = viewport.worldToCanvas(GardenPoint(0.5, 0.5), canvasSize)
        val end = viewport.worldToCanvas(GardenPoint(0.9, 0.5), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @Then("switching back to metres keeps the snapped coordinate")
    fun returnGridToMeters() {
        compose.ensureInspector()
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("map:unit:METRIC")
        compose.onNodeWithTag("map:unit:METRIC").performClick()
        compose.navigateToWorkspaceTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.openProperties()
        compose.assertNumericField("field:inspector:x", 1.0)
        ScreenScenario.completed = true
    }

    @Then("the snapped Planting is at one metre and can be undone")
    fun snappedPlantingCanBeUndone() {
        compose.ensureInspector()
        compose.assertNumericField("field:inspector:x", 1.0)
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        ScreenScenario.completed = true
    }

    @Then("the Planting remains at one metre north")
    fun zoomedPlantingKeepsNorthing() {
        compose.assertNumericField("field:inspector:y", 1.0)
    }

    @Then("the snapped Planting survives reopening")
    fun snappedPlantingSurvivesReopening() {
        compose.ensureInspector()
        compose.assertNumericField("field:inspector:x", 1.0)
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
        compose.navigateToWorkspaceTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.ensureInspector()
        compose.assertNumericField("field:inspector:x", 1.0)
        ScreenScenario.completed = true
    }

    @Then("the snapped Group keeps its member offsets and can be undone")
    fun snappedGroupPreservesOffsets() {
        compose.ensureInspector()
        compose.propertyNode("field:inspector:x").assertTextContains("0,75")
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,75")
        compose.navigateToWorkspaceTag("field:planting-edit:1-x")
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("1,05")
        compose.navigateToWorkspaceTag("workspace:undo")
        compose.onNodeWithTag("workspace:undo").performClick()
        compose.navigateToWorkspaceTag("field:planting-edit:1-x")
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("0,7")
        ScreenScenario.completed = true
    }

    private fun drag(cancel: Boolean) {
        compose.navigateToWorkspaceTag("map:geometry-preview")
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val start = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), canvasSize)
        val end = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.9, 0.5), canvasSize)
        canvas.performTouchInput {
            down(start)
            moveTo(end)
            if (cancel) cancel() else up()
        }
    }

    @When("the gardener drags the selected Planting from 0.5 to 0.9 metres")
    fun dragSelectedPlanting() = drag(false)

    @When("the gardener interrupts a Planting drag")
    fun interruptDrag() = drag(true)

    @Then("the Planting remains at its original location without a movement history entry")
    fun interruptedMovementIsNotSaved() {
        compose.ensureInspector()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener moves the Bed east using its exact coordinate")
    fun moveBedPrecisely() {
        compose.navigateToWorkspaceTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").performClick()
        compose.openProperties()
        compose.propertyNode("field:inspector:x").performTextClearance()
        compose.propertyNode("field:inspector:x").performTextInput("0,5")
        compose.scrollInspectorTo("action:inspector:apply")
        compose.propertyNode("action:inspector:apply").performClick()
    }

    @Then("the Planting follows and Undo restores both")
    fun bedContentsMoveAndUndo() {
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.propertyNode("field:inspector:x").assertTextContains("0,25")
        compose.scrollInspectorTo("action:map-redo")
        compose.onNodeWithTag("action:map-redo").performClick()
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,75")
        ScreenScenario.completed = true
    }

    @When("the gardener drags the unselected Planting and then taps it")
    fun dragUnselectedThenTap() {
        compose.navigateToWorkspaceTag("map:item:Tap first garden")
        compose.onNodeWithTag("map:item:Tap first garden").performClick()
        compose.navigateToWorkspaceTag("map:geometry-preview")
        drag(false)
        compose.onNodeWithTag("map:selection").assertDoesNotExist()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val point = viewport.worldToCanvas(GardenPoint(0.5, 0.5), canvasSize)
        val delta = viewport.worldToCanvas(GardenPoint(0.9, 0.5), canvasSize) - point
        canvas.performTouchInput {
            val start = Offset(width * 0.5f, height * 0.25f)
            down(start); moveTo(start - delta); up()
        }
        canvas.performTouchInput { down(point); up() }
    }

    @Then("the Planting has not moved and can be dragged after selection")
    fun tappedPlantingCanMove() {
        compose.openProperties()
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        drag(false)
        compose.propertyNode("field:inspector:x").assertTextContains("0,9")
        ScreenScenario.completed = true
    }

    @When("the gardener previews a Planting outside its Bed")
    fun previewInvalidMovement() {
        compose.ensureInspector()
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val start = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5), canvasSize)
        val end = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(1.5, 0.5), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end) }
    }

    @Then("the preview is invalid and releasing restores the saved Planting")
    fun invalidPreviewIsRejected() {
        compose.onNodeWithTag("message:movement-preview-invalid").assertExists()
        compose.workspaceCanvas().performTouchInput { up() }
        compose.propertyNode("field:inspector:x").assertTextContains("0,5")
        compose.onNodeWithTag("message:map-geometry-error").assertExists()
        compose.scrollInspectorTo("action:map-undo")
        compose.onNodeWithTag("action:map-undo").performClick()
        compose.openWorkspaceMenu("objects")
        compose.onNodeWithTag("map:object:planting:0").assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @When("the gardener zooms in and drags the Planting by 0.4 metres")
    fun dragAtZoom() {
        compose.navigateToWorkspaceTag("action:zoom-in")
        compose.onNodeWithTag("action:zoom-in").performClick()
        compose.navigateToWorkspaceTag("action:pan-up")
        compose.onNodeWithTag("action:pan-up").performClick()
        compose.onNodeWithTag("action:pan-up").performClick()
        compose.navigateToWorkspaceTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.navigateToWorkspaceTag("map:geometry-preview")
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            .zoomBy(1.25f, Offset(canvasSize.width / 2, canvasSize.height / 2), canvasSize)
            .panBy(Offset(0f, -64f))
        val start = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.5, 1.0), canvasSize)
        val end = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.9, 1.0), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @Then("the Planting coordinate is 0.9 metres")
    fun zoomedMovementUsesMeters() {
        compose.ensureInspector()
        compose.propertyNode("field:inspector:x").assertTextContains("0,9")
        ScreenScenario.completed = true
    }

    @When("the gardener drags the selected Group east")
    fun dragSelectedGroup() {
        val canvas = compose.workspaceCanvas()
        val size = canvas.fetchSemanticsNode().size
        val canvasSize = androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.4, 0.4), canvasSize)
        val end = viewport.worldToCanvas(io.github.wetwicky.gardeno.core.GardenPoint(0.8, 0.4), canvasSize)
        canvas.performTouchInput { down(start); moveTo(end); up() }
    }

    @Then("both Group members move by the same distance")
    fun groupMembersMoveTogether() {
        compose.ensureInspector()
        compose.propertyNode("field:inspector:x").assertTextContains("0,8")
        compose.scrollInspectorTo("action:inspector:close")
        compose.propertyNode("action:inspector:close").performClick()
        compose.navigateToWorkspaceTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,8")
        compose.navigateToWorkspaceTag("field:planting-edit:1-x")
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("1,1")
        ScreenScenario.completed = true
    }

    @Then("the moved Planting can be undone and redone")
    fun movementIsReversible() {
        fun inspector(tag: String) = compose.onNodeWithTag(tag).also {
            compose.ensureInspector()
            compose.scrollInspectorTo(tag)
        }
        inspector("field:inspector:x").assertTextContains("0,9")
        inspector("action:map-undo").performClick()
        inspector("field:inspector:x").assertTextContains("0,5")
        inspector("action:map-redo").performClick()
        inspector("field:inspector:x").assertTextContains("0,9")
        ScreenScenario.completed = true
    }
}

class GardenCanvasPlacementSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private val mapName = "Placement story ${System.nanoTime()}"
    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.navigateToWorkspaceTag(tag)
    }

    @Given("the gardener creates a Garden Map for placement")
    fun createMap() {
        compose.enterGardenMaps()
        node("field:map-name").performTextInput(mapName)
        node("action:create-map").performClick()
    }

    @When("the gardener cancels a Growing Area rectangle preview")
    fun cancelPreview() {
        node("action:placement-area-rectangle").performClick()
        node("placement:canvas").assertIsDisplayed()
        node("action:placement-cancel").performClick()
    }

    @Then("no Growing Area has been created")
    fun noArea() {
        compose.workspaceCanvas().assertIsDisplayed()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
    }

    @When("the gardener finishes the Growing Area rectangle")
    fun finishArea() {
        node("action:placement-area-rectangle").performClick()
        node("action:placement-finish").assertIsEnabled().performClick()
        node("map:geometry-preview").assertIsDisplayed()
    }

    @Then("the creation can be undone and redone")
    fun undoRedo() {
        node("workspace:undo").assertIsEnabled().performClick()
        compose.workspaceCanvas().assertIsDisplayed()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
        node("workspace:redo").assertIsEnabled().performClick()
        node("map:geometry-preview").assertIsDisplayed()
    }

    @When("the gardener reopens the Garden Map")
    fun reopen() {
        requireNotNull(ScreenScenario.recreate).invoke()
        compose.enterGardenMaps()
    }

    @Then("the finished Growing Area is still visible")
    fun savedArea() {
        node("map:geometry-preview").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @When("the gardener taps three Growing Area polygon vertices")
    fun polygonVertices() {
        node("action:placement-area-polygon").performClick()
        node("placement:canvas").performTouchInput {
            click(Offset(width * 0.2f, height * 0.2f))
            click(Offset(width * 0.8f, height * 0.2f))
            click(Offset(width * 0.5f, height * 0.8f))
        }
    }

    @Then("the polygon can be finished as a Growing Area")
    fun finishPolygon() {
        node("action:placement-finish").assertIsEnabled().performClick()
        node("map:geometry-preview").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @When("the gardener enters three polygon coordinates")
    fun numericPolygon() {
        node("action:placement-area-polygon").performClick()
        listOf("0" to "0", "2" to "0", "1" to "1").forEach { (x, y) ->
            node("field:placement-x").performTextClearance()
            compose.onNodeWithTag("field:placement-x").performTextInput(x)
            node("field:placement-y").performTextClearance()
            compose.onNodeWithTag("field:placement-y").performTextInput(y)
            node("action:placement-add-vertex").performClick()
        }
        node("action:placement-finish").assertIsEnabled().performClick()
    }

    @Then("the polygon has the entered first edge length")
    fun polygonEdgeLength() {
        node("field:area:0:length").assertTextContains("2,00")
        ScreenScenario.completed = true
    }

    @When("the gardener switches maps during a rectangle preview")
    fun switchDuringPreview() {
        node("action:placement-area-rectangle").performClick()
        node("field:map-name").performTextInput("Other placement ${System.nanoTime()}")
        node("action:create-map").performClick()
        node("map:item:$mapName").performClick()
    }

    @Then("returning to the first map shows no unfinished preview")
    fun previewWasCancelled() {
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        compose.workspaceCanvas().assertIsDisplayed()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
        node("action:placement-area-rectangle").assertIsDisplayed()
        ScreenScenario.completed = true
    }

    @When("the gardener previews a Bed outside the Growing Area")
    fun invalidBed() {
        node("action:placement-bed-rectangle").performClick()
        node("field:placement-name").performTextInput("Story bed")
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("10")
        node("action:placement-finish").performClick()
    }

    @Then("the invalid Bed is not saved")
    fun bedRejected() {
        node("message:placement-invalid").assertIsDisplayed()
        compose.onNodeWithTag("map:bed:Story bed").assertDoesNotExist()
    }

    @When("the gardener places that Bed inside the Growing Area")
    fun validBed() {
        node("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("0,5")
        node("action:placement-finish").performClick()
        node("map:bed:Story bed").assertIsDisplayed()
    }

    @When("the gardener finishes a grid Group in the Bed")
    fun gridGroup() {
        node("action:placement-group").performClick()
        node("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:Story bed").performClick()
        node("action:placement-crop").performClick()
        compose.onNodeWithTag("placement:crop-menu").performScrollToNode(hasTestTag("placement:crop:tomatoes"))
        compose.onNodeWithTag("placement:crop:tomatoes").performClick()
        node("action:placement-grid").performClick()
        listOf("x" to "0,7", "y" to "0,3", "width" to "0,2", "height" to "0,2",
            "count" to "3", "columns" to "2", "in-row" to "0,3", "between-rows" to "0,4").forEach { (field, value) ->
            node("field:placement-$field").performTextClearance()
            compose.onNodeWithTag("field:placement-$field").performTextInput(value)
        }
        tapPlacement(0.9, 0.3)
        node("field:placement-x").assertTextContains("0,9")
        node("action:placement-finish").assertIsEnabled().performClick()
    }

    @Then("the grid and its Plantings undo and redo together")
    fun groupHistory() {
        node("field:planting-edit:2-y").assertTextContains("0,7")
        node("workspace:undo").performClick()
        compose.onNodeWithTag("field:planting-edit:0-y").assertDoesNotExist()
        node("workspace:redo").performClick()
        node("field:planting-edit:2-y").assertTextContains("0,7")
        ScreenScenario.completed = true
    }

    @When("the gardener positions a Planting preview inside that Bed")
    fun plantingPreview() {
        node("action:placement-planting").performClick()
        node("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:Story bed").performClick()
        node("action:placement-crop").performClick()
        compose.onNodeWithTag("placement:crop-menu").performScrollToNode(hasTestTag("placement:crop:tomatoes"))
        compose.onNodeWithTag("placement:crop:tomatoes").performClick()
        listOf("width" to "0,2", "height" to "0,2").forEach { (field, value) ->
            node("field:placement-$field").performTextInput(value)
        }
        node("field:placement-x").performTextInput("10")
        node("field:placement-y").performTextInput("0,5")
        node("message:placement-invalid").assertIsDisplayed()
        node("action:placement-finish").performClick()
        node("placement:canvas").assertIsDisplayed()
        tapPlacement(1.0, 0.5)
        node("field:placement-x").assertTextContains("1")
        node("action:placement-finish").assertIsEnabled().performClick()
    }

    @Then("the Planting finishes at that position")
    fun planted() {
        node("field:planting-edit:0-x").assertTextContains("1")
        node("field:planting-edit:0-y").assertTextContains("0,5")
        ScreenScenario.completed = true
    }

    private fun tapPlacement(x: Double, y: Double) {
        node("placement:canvas").performTouchInput {
            val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            click(viewport.worldToCanvas(GardenPoint(x, y), Size(width.toFloat(), height.toFloat())))
        }
    }
}

class StationReliabilitySteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
    }

    @Given("the gardener opens the frost dates screen")
    fun opensFrostDates() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
    }

    @When("the gardener chooses the place {string}")
    fun choosesPlace(name: String) {
        node("field:place-search").performTextInput(name)
        node("place:F8").performClick()
    }

    @Then("the screen shows the grid estimate, station alternative, distance, dates, statistics and period")
    fun showsGridDetails() {
        node("frost:suggestion-grid").assertTextContains("Estimation AAFC : grille d’environ 10 km", substring = true)
        node("frost:suggestion-distance").assertTextContains("Distance à vol d’oiseau : environ 222,4 km")
        node("frost:suggestion-last").assertTextContains("17 mai — moyenne, normale 1991–2020", substring = true)
        node("frost:suggestion-first").assertTextContains("2 octobre — moyenne, normale 1991–2020", substring = true)
        node("action:accept-station-alternative").assertIsDisplayed()
    }

    @Then("the screen says AAFC publishes no numerical error margin for the grid")
    fun explainsGridUncertainty() {
        node("frost:uncertainty-unavailable").assertTextContains("AAFC ne publie pas de marge d’erreur", substring = true)
    }

    @When("the gardener enters 29 April and 14 October instead")
    fun entersDates() {
        node("field:last-frost").performTextInput("29/04")
        node("field:first-frost").performTextInput("14/10")
        node("action:use-typed-dates").performClick()
    }

    @Then("the screen uses those typed dates")
    fun showsTypedDates() {
        node("frost:used-last").assertTextContains("Dernier gel : 29 avril — date entrée")
        node("frost:used-first").assertTextContains("Premier gel : 14 octobre — date entrée")
        ScreenScenario.completed = true
    }
}

class EmptyCalendarSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
    }

    @Given("no crop is selected and the gardener has entered frost dates")
    fun noCropsWithFrostDates() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        node("field:last-frost").performTextInput("29/04")
        node("field:first-frost").performTextInput("14/10")
        node("action:use-typed-dates").performClick()
    }

    @When("the gardener opens the in-app calendar")
    fun opensCalendar() {
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("the calendar shows its season and asks the gardener to select a crop")
    fun showsEmptyCalendarHint() {
        compose.onNodeWithTag("calendar:season").assertIsDisplayed()
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("calendar:no-crop"))
        compose.onNodeWithTag("calendar:no-crop").assertTextEquals("Choisissez au moins une culture dans le Catalogue.")
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true).assertDoesNotExist()
        ScreenScenario.completed = true
    }
}

class ExportHelpSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    @Given("the gardener opens the calendar without selecting crops")
    fun opensEmptyCalendar() {
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("the screen explains how Google Calendar imports ICS files")
    fun showsGoogleCalendarHelp() {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("calendar:export-help"))
        compose.onNodeWithTag("calendar:export-help").assertTextEquals(
            "Google Agenda importe les fichiers .ics dans sa version Web, pas dans son application Android.",
        )
    }

    @Then("exporting an empty garden is disabled")
    fun emptyExportIsDisabled() {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("action:export-calendar"))
        compose.onNodeWithTag("action:export-calendar").assertIsNotEnabled()
        ScreenScenario.completed = true
    }
}

class DateExplanationSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)
    private var lineOnCalendar = ""

    private fun line(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).also {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag(tag.replace("bar:", "line:")))
    }

    @Given("the gardener has selected Tomates, with last frost = 29 April")
    fun selectedTomatoes() {
        compose.onNodeWithTag("tab:catalog").performClick()
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        compose.onNodeWithTag("tab:frost-dates").performClick()
        listOf("field:last-frost" to "29/04", "field:first-frost" to "14/10").forEach { (tag, text) ->
            compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTextClearance()
            compose.onNodeWithTag(tag).performTextInput(text)
        }
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:use-typed-dates"))
        compose.onNodeWithTag("action:use-typed-dates").performClick()
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @When("they tap the tomato transplant line in the calendar")
    fun tapsTransplantLine() {
        line("line:tomatoes:transplant")
        lineOnCalendar = compose.onNodeWithTag("line:tomatoes:transplant").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].single().substringAfterLast(" — ")
        line("line:tomatoes:transplant").performClick()
    }

    @Then("they see the dates in words, the rule that produced them and the source of that rule")
    fun seesExplanation() {
        compose.onNodeWithTag("explain:dates").assertTextEquals("Repiquage : le 3 juin")
        compose.onNodeWithTag("explain:rule").assertTextEquals("Dernier gel 29 avril + 5 semaines")
        compose.onNodeWithTag("explain:source").assertTextEquals(
            "Rapport de recherche agronomique, 22 novembre 2026, section 3, ligne « Tomatoes ».",
        )
        compose.onNodeWithTag("explain:source-note").assertTextEquals(
            "Repères généraux pour le Québec (confiance moyenne) : ajustez selon votre microclimat.",
        )
    }

    @Then("the dates shown are the same as on the calendar line")
    fun datesMatchTheLine() {
        assertEquals("Repiquage : le 3 juin", lineOnCalendar)
        compose.onNodeWithTag("explain:dates").assertTextEquals(lineOnCalendar)
    }

    @Then("they can close it and return to the calendar where they were")
    fun closesAndReturns() {
        compose.onNodeWithTag("action:close-explanation").performClick()
        compose.onNodeWithTag("explain:dates").assertDoesNotExist()
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        line("line:tomatoes:transplant").assertIsDisplayed()
        ScreenScenario.completed = true
    }
}

class GardenCanvasSelectionSteps {
        private val compose get() = requireNotNull(ScreenScenario.compose)

        private fun mapNode(tag: String) = compose.onNodeWithTag(tag).also {
            compose.navigateToWorkspaceTag(tag)
        }

        class GardenCanvasInspectorSteps {
            private val compose get() = requireNotNull(ScreenScenario.compose)

            private fun mapNode(tag: String) = compose.onNodeWithTag(tag).also {
                compose.navigateToWorkspaceTag(tag)
            }

            private fun inspectorNode(tag: String) = compose.onNodeWithTag(tag).also {
                compose.scrollInspectorTo(tag)
            }

            @Given("the gardener has a Garden Map named {string} with a Growing Area, Bed, and Planting")
            fun createsMapWithPlanting(name: String) {
                compose.enterGardenMaps()
                mapNode("field:map-name").performTextInput(name)
                mapNode("action:create-map").performClick()
                mapNode("action:area-rectangle").performClick()
                mapNode("field:bed-name").performTextInput("North")
                mapNode("action:add-bed").performClick()
                compose.navigateToWorkspaceTag("action:choose-crop")
                compose.onNodeWithTag("action:choose-crop").performClick()
                compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
                compose.onNodeWithTag("crop:tomatoes").performClick()
                listOf("x" to "0,5", "y" to "0,5", "width" to "0,2", "height" to "0,2").forEach { (field, value) ->
                    mapNode("field:planting-$field").performTextInput(value)
                }
                mapNode("action:add-planting").performClick()
                mapNode("map:object:planting:0").performClick()
            }

            @When("the gardener inspects the selected Planting")
            fun opensPlantingInspector() {
                compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
                compose.openProperties()
                compose.onNodeWithTag("inspector:panel").assertIsDisplayed()
            }

            @Then("the inspector shows precise fields while the canvas remains visible")
            fun showsPlantingFieldsAndCanvas() {
                compose.workspaceCanvas().assertIsDisplayed()
                compose.propertyNode("field:inspector:x").assertIsDisplayed()
                compose.propertyNode("field:inspector:width").assertIsDisplayed()
            }

            @When("the gardener enters an incomplete coordinate draft")
            fun entersIncompleteCoordinate() {
                compose.propertyNode("field:inspector:x").performTextClearance()
            }

            @Then("the saved coordinate remains unchanged and Apply is disabled")
            fun incompleteDraftDoesNotSave() {
                compose.onNodeWithTag("workspace:rail:add")
                    .performSemanticsAction(SemanticsActions.OnClick) { it() }
                compose.onNodeWithTag("dialog:inspector-draft").assertIsDisplayed()
                compose.onNodeWithTag("workspace:rail:add").assertIsNotSelected()
                compose.onNodeWithTag("dialog:draft:stay").performClick()
                compose.propertyNode("action:inspector:apply").assertIsNotEnabled()
            }

            @When("the gardener discards the inspector draft")
            fun discardsDraft() {
                compose.propertyNode("action:inspector:discard").performClick()
            }

            @Then("the saved coordinate returns with no unapplied draft")
            fun draftWasNotSaved() {
                inspectorNode("field:inspector:x").assertTextContains("0,5")
                compose.propertyNode("action:inspector:apply").assertIsNotEnabled()
                mapNode("field:planting-edit:0-x").assertTextContains("0,5")
            }

            @When("the gardener applies an inspector coordinate edit")
            fun appliesInspectorEdit() {
                inspectorNode("field:inspector:x").performTextClearance()
                compose.propertyNode("field:inspector:x").performTextInput("0,7")
                inspectorNode("action:inspector:apply").performClick()
            }

            @Then("the edit is committed as one Undo action")
            fun editCanBeUndone() {
                inspectorNode("field:inspector:x").assertTextContains("0,7")
                inspectorNode("action:map-undo").assertIsDisplayed()
                inspectorNode("action:map-undo").assertIsEnabled()
            }

            @When("the gardener undoes and redoes the inspector edit")
            fun undoesAndRedoesEdit() {
                inspectorNode("action:map-undo").performClick()
                inspectorNode("field:inspector:x").assertTextContains("0,5")
                inspectorNode("action:map-redo").performClick()
            }

            @Then("the inspector shows the redone coordinate")
            fun redoneCoordinateIsVisible() {
                inspectorNode("field:inspector:x").assertTextContains("0,7")
                ScreenScenario.completed = true
            }

            @Given("the gardener has a Garden Map named {string} with a Planting and a second map")
            fun createsSecondMap(name: String) {
                createsMapWithPlanting(name)
                mapNode("field:map-name").performTextInput("Other map")
                mapNode("action:create-map").performClick()
                mapNode("map:item:$name").performClick()
                mapNode("map:object:planting:0").performClick()
            }

            @When("the gardener edits the Planting without applying")
            fun editsWithoutApplying() {
                compose.openProperties()
                inspectorNode("field:inspector:x").performTextClearance()
                compose.propertyNode("field:inspector:x").performTextInput("0,8")
            }

            @Then("switching maps offers Apply, Discard, or Stay")
            fun switchingOffersChoices() {
                inspectorNode("action:inspector:switch-map").performClick()
                compose.onNodeWithTag("inspector:map:Other map").performClick()
                compose.onNodeWithTag("dialog:draft:apply").assertIsDisplayed()
                compose.onNodeWithTag("dialog:draft:discard").assertIsDisplayed()
                compose.onNodeWithTag("dialog:draft:stay").assertIsDisplayed()
            }

            @When("the gardener stays on the current map")
            fun staysOnCurrentMap() {
                compose.onNodeWithTag("dialog:draft:stay").performClick()
            }

            @Then("the Planting draft remains visible on the original map")
            fun draftRemainsVisible() {
                inspectorNode("field:inspector:x").assertTextContains("0,8")
                inspectorNode("action:inspector:switch-map").performClick()
                compose.onNodeWithTag("inspector:map:Other map").assertIsDisplayed()
                compose.onNodeWithTag("inspector:map:Other map").performClick()
                compose.onNodeWithTag("dialog:draft:stay").performClick()
            }

            @When("the gardener switches maps and applies the draft")
            fun switchesAfterApply() {
                inspectorNode("action:inspector:switch-map").performClick()
                compose.onNodeWithTag("inspector:map:Other map").performClick()
                compose.onNodeWithTag("dialog:draft:apply").performClick()
            }

            @Then("the second map is selected")
            fun seesSecondMapSelected() {
                mapNode("map:selected").assertTextContains("Other map", substring = true)
            }

            @When("the gardener returns to the original map and discards another draft")
            fun returnsAndDiscards() {
                mapNode("map:item:Map switch garden").performClick()
                mapNode("map:object:planting:0").performClick()
                compose.openProperties()
                inspectorNode("field:inspector:x").performTextClearance()
                compose.propertyNode("field:inspector:x").performTextInput("0,9")
                inspectorNode("action:inspector:switch-map").performClick()
                compose.onNodeWithTag("inspector:map:Other map").performClick()
                compose.onNodeWithTag("dialog:draft:discard").performClick()
                mapNode("map:item:Map switch garden").performClick()
                mapNode("map:object:planting:0").performClick()
                compose.openProperties()
            }

            @Then("the first applied value is still saved")
            fun appliedValueRemains() {
                inspectorNode("field:inspector:x").assertTextContains("0,8")
                ScreenScenario.completed = true
            }

            @Given("the gardener has a Garden Map with a two-member Planting Group")
            fun createsMapWithGroup() {
                compose.enterGardenMaps()
                mapNode("field:map-name").performTextInput("Group inspector")
                mapNode("action:create-map").performClick()
                mapNode("action:area-rectangle").performClick()
                mapNode("field:bed-name").performTextInput("North")
                mapNode("action:add-bed").performClick()
                compose.navigateToWorkspaceTag("action:choose-crop")
                compose.onNodeWithTag("action:choose-crop").performClick()
                compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
                compose.onNodeWithTag("crop:tomatoes").performClick()
                listOf(
                    "x" to "0,4",
                    "y" to "0,4",
                    "count" to "2",
                    "in-row" to "0,3",
                    "orientation" to "0",
                    "width" to "0,2",
                    "height" to "0,2",
                ).forEach { (field, value) -> mapNode("field:group-new:$field").performTextInput(value) }
                mapNode("action:group-new:apply").performClick()
                mapNode("map:object:group:0").performClick()
            }

            @When("the gardener inspects the Planting Group")
            fun inspectsPlantingGroup() {
                compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
                compose.openProperties()
                compose.onNodeWithTag("inspector:panel").assertIsDisplayed()
            }

            @Then("the inspector shows its count, columns, spacing, and orientation")
            fun groupLayoutFieldsAreAvailable() {
                inspectorNode("field:inspector:count").assertIsDisplayed()
                inspectorNode("field:inspector:columns").fetchSemanticsNode()
                inspectorNode("field:inspector:in-row").fetchSemanticsNode()
                inspectorNode("field:inspector:orientation").fetchSemanticsNode()
            }

            @When("the gardener applies a Group orientation edit")
            fun appliesGroupOrientation() {
                inspectorNode("field:inspector:orientation").performTextClearance()
                compose.propertyNode("field:inspector:orientation").performTextInput("45")
                inspectorNode("action:inspector:apply").performClick()
            }

            @Then("the Group edit is available to Undo")
            fun groupEditHasHistory() {
                inspectorNode("field:inspector:orientation").assertTextContains("45", substring = true)
                inspectorNode("action:map-undo").assertIsEnabled()
            }

            @When("the gardener undoes the Group edit")
            fun undoesGroupEdit() {
                inspectorNode("action:map-undo").performClick()
                inspectorNode("action:map-redo").assertIsEnabled()
            }

            @Then("the original Group orientation is restored")
            fun groupOrientationIsRestored() {
                mapNode("field:group-0:orientation").assertTextContains("0.0")
                compose.openWorkspaceMenu("properties")
                inspectorNode("field:inspector:orientation").assertTextContains("0", substring = true)
                ScreenScenario.completed = true
            }
        }

        @Given("the gardener has a Garden Map named {string} with a Growing Area and Bed")
        fun createsMapWithAreaAndBed(name: String) {
            createMapWithAreaAndBed(name)
        }

        private fun createMapWithAreaAndBed(name: String) {
            compose.enterGardenMaps()
            mapNode("field:map-name").performTextInput(name)
            mapNode("action:create-map").performClick()
            mapNode("action:area-rectangle").performClick()
            mapNode("field:bed-name").performTextInput("North")
            mapNode("action:add-bed").performClick()
        }

        @When("the gardener opens the object list")
        fun opensObjectList() {
            mapNode("map:objects")
        }

        @Then("the Growing Area and Bed are available as labeled choices")
        fun seesLabeledObjects() {
            mapNode("map:viewport-zoom").assertTextContains("100", substring = true)
            mapNode("map:object:area").assertIsDisplayed()
            mapNode("map:object:bed:North").assertIsDisplayed()
        }

        @When("the gardener taps the Bed on the canvas")
        fun tapsBedOnCanvas() = tapCanvas(0.75, 0.75)

        @Then("the Bed is selected directly")
        fun seesDirectBedSelection() {
            mapNode("map:selection").assertTextContains("Planche 1 : North", substring = true)
            compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        }

        @When("the gardener taps the Growing Area outside the Bed")
        fun tapsGrowingAreaOutsideBed() = tapCanvas(3.0, 2.0)

        @Then("the Growing Area is selected directly")
        fun seesDirectAreaSelection() {
            mapNode("map:selection").assertTextContains("Surface de culture", substring = true)
            compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        }

        @When("the gardener selects the Bed from the object list")
        fun selectsBedFromObjectList() {
            mapNode("map:object:bed:North").performClick()
        }

        @Then("the Bed selection is visible and its geometry is unchanged")
        fun seesSelectedBedAndItsGeometry() {
            mapNode("map:selection").assertTextContains("Planche 1 : North", substring = true)
            compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
            mapNode("field:bed:North:0:length").assertTextContains("1,00", substring = true)
        }

        @Given("the gardener has a Garden Map named {string} with an overlapping planting")
        fun createsMapWithOverlappingPlanting(name: String) {
            createMapWithAreaAndBed(name)
            mapNode("action:choose-crop").performClick()
            compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
            compose.onNodeWithTag("crop:tomatoes").performClick()
            listOf(
                "x" to "0,5",
                "y" to "0,5",
                "count" to "2",
                "in-row" to "1",
                "orientation" to "0",
                "width" to "0,1",
                "height" to "0,1",
            ).forEach { (field, value) ->
                mapNode("field:group-new:$field").performTextInput(value)
            }
            mapNode("action:group-new:apply").performClick()
            mapNode("field:guidance:group-0:in-row").performTextInput("0,4")
            mapNode("action:guidance:group-0:apply").performClick()
        }

        @When("the gardener taps the visible planting")
        fun tapsPlanting() {
            val canvas = mapNode("map:geometry-preview")
            val canvasSize = canvas.fetchSemanticsNode().size
            val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            val point = viewport.worldToCanvas(
                io.github.wetwicky.gardeno.core.GardenPoint(0.5, 0.5),
                androidx.compose.ui.geometry.Size(canvasSize.width.toFloat(), canvasSize.height.toFloat()),
            )
            canvas.performTouchInput {
                down(position = point)
                up()
            }
        }

        @Then("the Planting is selected ahead of its Group and containers")
        fun seesSpecificSelectionAndAlternatives() {
            mapNode("map:selection").assertTextContains("Plantation 1 : Tomates", substring = true)
            compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
            mapNode("action:select-object").performClick()
            listOf("planting:0", "group:0", "bed:North", "area").forEach { choice ->
                compose.onNodeWithTag("map:choose-object:$choice").assertIsDisplayed()
            }
        }

        @When("the gardener chooses its Group, Bed, and Growing Area")
        fun choosesParentsFromOverlapMenu() {
            listOf(
                "group:0" to "Groupe de plantations 1",
                "bed:North" to "Planche 1 : North",
                "area" to "Surface de culture",
            ).forEach { (tag, label) ->
                mapNode("action:select-object").performClick()
                compose.onNodeWithTag("map:choose-object:$tag").performClick()
                mapNode("map:selection").assertTextContains(label, substring = true)
            }
        }

        @Then("each chosen object is visibly selected")
        fun confirmsParentSelections() {
            mapNode("map:object:area").assertIsDisplayed()
        }

        @When("the gardener taps between the Group members")
        fun tapsBetweenGroupMembers() {
            val canvas = mapNode("map:geometry-preview")
            val canvasSize = canvas.fetchSemanticsNode().size
            val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            val point = viewport.worldToCanvas(
                io.github.wetwicky.gardeno.core.GardenPoint(1.0, 0.5),
                androidx.compose.ui.geometry.Size(canvasSize.width.toFloat(), canvasSize.height.toFloat()),
            )
            canvas.performTouchInput {
                down(position = point)
                up()
            }
        }

        @Then("the whole Planting Group is selected directly")
        fun seesDirectGroupSelection() {
            mapNode("map:selection").assertTextContains("Groupe de plantations 1", substring = true)
            compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        }

        @When("the gardener zooms and pans the map")
        fun zoomsAndPansMap() {
            repeat(2) { mapNode("action:zoom-in").performClick() }
            mapNode("action:pan-right").performClick()
        }

        @Then("the fitted view and selection focus controls are available")
        fun seesViewportControls() {
            mapNode("action:fit-map").assertIsDisplayed()
            mapNode("map:object:bed:North").performClick()
            mapNode("action:focus-selection").assertIsDisplayed()
        }

        @When("the gardener opens another map and returns")
        fun opensAndReturnsFromOtherMap() {
            mapNode("field:map-name").performTextInput("Second session map")
            mapNode("action:create-map").performClick()
            mapNode("action:area-rectangle").performClick()
            mapNode("action:zoom-in").performClick()
            mapNode("map:item:Session garden").performClick()
            compose.onNodeWithTag("workspace:return").performClick()
            compose.enterGardenMaps()
        }

        @Then("the first map retains its viewport and stored dimensions")
        fun seesViewportAndDimensionsPersistInSession() {
            mapNode("map:viewport-zoom").assertTextContains("156", substring = true)
            mapNode("field:bed:North:0:length").assertTextContains("1,00", substring = true)
            mapNode("action:fit-map").performClick()
            assertTrue("Fit retains a usable positive zoom", zoomPercent() > 0)
            mapNode("map:object:bed:North").performClick()
            mapNode("action:focus-selection").performClick()
            mapNode("map:viewport-zoom").assertTextContains("400", substring = true)
            val length = mapNode("field:bed:North:0:length")
            length.performTextClearance()
            length.performTextInput("1,5")
            mapNode("action:bed:North:0:apply").performClick()
            mapNode("map:viewport-zoom").assertTextContains("400", substring = true)
            mapNode("field:bed:North:0:length").assertTextContains("1,5", substring = true)
        }

        @When("the gardener pinches the map to zoom")
        fun pinchesMapToZoom() {
            val canvas = mapNode("map:geometry-preview")
            canvas.performTouchInput {
                val first = Offset(width * 0.4f, height * 0.5f)
                val second = Offset(width * 0.6f, height * 0.5f)
                down(pointerId = 1, position = first)
                down(pointerId = 2, position = second)
                moveTo(pointerId = 1, position = Offset(width * 0.25f, height * 0.5f))
                moveTo(pointerId = 2, position = Offset(width * 0.75f, height * 0.5f))
                up(pointerId = 2)
                up(pointerId = 1)
            }
        }

        @Then("the viewport changes without changing the Bed dimensions")
        fun verifiesNavigationDoesNotEditGeometry() {
            assertTrue("Pinch should zoom in", zoomPercent() > 100)
            mapNode("field:bed:North:0:length").assertTextContains("1,00", substring = true)
        }

        @When("the gardener drags empty canvas to pan")
        fun dragsEmptyCanvasToPan() {
            mapNode("map:object:bed:North").performClick()
            val canvas = mapNode("map:geometry-preview")
            val canvasSize = canvas.fetchSemanticsNode().size
            val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            val bedCenter = viewport.worldToCanvas(
                io.github.wetwicky.gardeno.core.GardenPoint(0.75, 0.75),
                androidx.compose.ui.geometry.Size(canvasSize.width.toFloat(), canvasSize.height.toFloat()),
            )
            val blankPoint = Offset(canvasSize.width * 0.8f, canvasSize.height * 0.3f)
            canvas.performTouchInput {
                down(position = blankPoint)
                moveTo(position = blankPoint + Offset(50f, 25f))
                moveTo(position = blankPoint + Offset(55f, 30f))
                up()
            }
            mapNode("map:selection").assertTextContains("Planche 1 : North", substring = true)
        }

        @Then("the canvas pans without moving or deselecting the Bed")
        fun verifiesPanKeepsGardenGeometry() {
            mapNode("map:selection").assertTextContains("Planche 1 : North", substring = true)
            val canvas = mapNode("map:geometry-preview")
            val canvasSize = canvas.fetchSemanticsNode().size
            val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            val bedCenter = viewport.worldToCanvas(
                io.github.wetwicky.gardeno.core.GardenPoint(0.75, 0.75),
                androidx.compose.ui.geometry.Size(canvasSize.width.toFloat(), canvasSize.height.toFloat()),
            )
            mapNode("map:selection").assertTextContains("Planche 1 : North", substring = true)
            mapNode("field:bed:North:0:length").assertTextContains("1,00", substring = true)
            ScreenScenario.completed = true
        }

        private fun zoomPercent(): Int {
            val text = mapNode("map:viewport-zoom").fetchSemanticsNode().config[
                androidx.compose.ui.semantics.SemanticsProperties.Text,
            ].single().text
            return Regex("""\d+""").find(text)?.value?.toInt() ?: 0
        }

        private fun tapCanvas(xMeters: Double, yMeters: Double) {
            val canvas = mapNode("map:geometry-preview")
            val canvasSize = canvas.fetchSemanticsNode().size
            val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            val point = viewport.worldToCanvas(
                io.github.wetwicky.gardeno.core.GardenPoint(xMeters, yMeters),
                androidx.compose.ui.geometry.Size(canvasSize.width.toFloat(), canvasSize.height.toFloat()),
            )
            canvas.performTouchInput {
                down(position = point)
                up()
            }
        }
    }

class CalendarScreenSteps {
    private val compose get() = requireNotNull(ScreenScenario.compose)

    private fun selectCrop(id: String) {
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:$id"))
        compose.onNodeWithTag("crop:$id").performClick()
    }

    private fun enterFrostDates(last: String, first: String) {
        compose.onNodeWithTag("tab:frost-dates").performClick()
        listOf("field:last-frost" to last, "field:first-frost" to first).forEach { (tag, date) ->
            compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTextClearance()
            compose.onNodeWithTag(tag).performTextInput(date)
        }
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag("action:use-typed-dates"))
        compose.onNodeWithTag("action:use-typed-dates").performClick()
    }

    private fun bar(tag: String, description: String) {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag(tag.replace("bar:", "line:")))
        compose.onNodeWithTag(tag, useUnmergedTree = true).assertContentDescriptionEquals(description)
    }

    @Given("the gardener selects Tomates and Ail, and enters last frost = 29 April and first frost = 14 October")
    fun selectsStoryCrops() {
        compose.onNodeWithTag("tab:catalog").performClick()
        selectCrop("tomatoes")
        selectCrop("garlic")
        enterFrostDates("29/04", "14/10")
    }

    @When("they open the in-app calendar")
    fun opensCalendar() {
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("Tomates and Ail appear with the story dates, without Pois")
    fun showsStoryCropBars() {
        bar(
            "bar:tomatoes:indoor-start",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 22 avril",
        )
        bar(
            "bar:tomatoes:transplant",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin",
        )
        bar("bar:garlic:plant", "Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")
        compose.onNodeWithTag("row:peas").assertDoesNotExist()
    }

    @When("they select Pois and return to the calendar")
    fun selectsPeas() {
        compose.onNodeWithTag("tab:catalog").performClick()
        selectCrop("peas")
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("Pois appears as one bar from 1 April to 29 April")
    fun showsPeaWindowAsOneBar() {
        bar("bar:peas:sow", "Pois — Semis direct — Semis : du 1 avril au 29 avril")
        compose.onAllNodes(hasTestTag("bar:peas:sow"), useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithTag("bar:peas:sow", useUnmergedTree = true).assertWidthIsEqualTo(DayWidth * 29)
    }

    @When("they change last frost to 11 May, first frost to 5 October and remove Ail")
    fun changesDatesAndSelection() {
        enterFrostDates("11/05", "05/10")
        compose.onNodeWithTag("tab:catalog").performClick()
        selectCrop("garlic")
        compose.onNodeWithTag("tab:calendar").performClick()
    }

    @Then("the calendar updates the tomato dates and removes Ail without a refresh")
    fun showsRecalculatedCalendar() {
        bar(
            "bar:tomatoes:indoor-start",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Semis à l'intérieur : le 4 mai",
        )
        bar(
            "bar:tomatoes:transplant",
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 15 juin",
        )
        bar("bar:peas:sow", "Pois — Semis direct — Semis : du 13 avril au 11 mai")
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true).assertDoesNotExist()
        ScreenScenario.completed = true
    }

    @Then("the calendar shows February 2026 and cannot navigate to the previous month")
    fun showsFirstCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("février 2026")
        compose.onNodeWithTag("action:previous-month")
            .assertContentDescriptionEquals("Mois précédent")
            .assertIsNotEnabled()
        compose.onNodeWithTag("action:next-month").assertContentDescriptionEquals("Mois suivant")
    }

    @When("they navigate to the next calendar month")
    fun navigatesToNextCalendarMonth() {
        compose.onNodeWithTag("action:next-month").performClick()
    }

    @Then("the calendar shows March 2026")
    fun showsNextCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("mars 2026")
    }

    @When("they navigate to the previous calendar month")
    fun navigatesToPreviousCalendarMonth() {
        compose.onNodeWithTag("action:previous-month").performClick()
    }

    @Then("the calendar shows February 2026")
    fun returnsToFirstCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("février 2026")
    }

    @When("they navigate to the last calendar month")
    fun navigatesToLastCalendarMonth() {
        repeat(9) { compose.onNodeWithTag("action:next-month").performClick() }
    }

    @Then("the calendar shows November 2026 and cannot navigate further")
    fun showsLastCalendarMonth() {
        compose.onNodeWithTag("calendar:month").assertTextEquals("novembre 2026")
        compose.onNodeWithTag("action:next-month").assertIsNotEnabled()
        ScreenScenario.completed = true
    }
}
