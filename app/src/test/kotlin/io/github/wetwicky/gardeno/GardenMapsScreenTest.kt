package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertContentDescriptionContains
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
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import io.github.wetwicky.gardeno.core.GardenPoint

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class GardenMapsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun growingAreaShowsGrassTextureOnTheMap() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Textured garden")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        val canvas = compose.onNodeWithTag("workspace:canvas")
        val pixels = canvas.captureToImage().toPixelMap()
        var grassMarks = 0
        for (x in (pixels.width * 86 / 100) until (pixels.width * 91 / 100)) {
            for (y in (pixels.height * 73 / 100) until (pixels.height * 90 / 100)) {
                val color = pixels[x, y]
                if (color.red in 0.58f..0.68f && color.green in 0.72f..0.80f && color.blue in 0.49f..0.60f) {
                    grassMarks++
                }
            }
        }
        assertTrue("Growing Area should show grass marks, not a flat fill: $grassMarks", grassMarks > 10)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w1000dp-h700dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun bedsShowCultivatedSoilOnTheMap() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Soil garden")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        addBed("South")
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        val pixels = compose.onNodeWithTag("workspace:canvas").captureToImage().toPixelMap()
        var soilPixels = 0
        var soilMarks = 0
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) {
            val color = pixels[x, y]
            if (color.red in 0.68f..0.80f && color.green in 0.47f..0.62f && color.blue in 0.31f..0.47f) {
                soilPixels++
            }
            if (color.red in 0.60f..0.67f && color.green in 0.42f..0.50f && color.blue in 0.30f..0.39f) {
                soilMarks++
            }
        }
        assertTrue("Beds should show cultivated soil: $soilPixels", soilPixels > 200)
        assertTrue("Beds should show soil marks: $soilMarks", soilMarks > 30)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w1000dp-h700dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun grassStaysInsideIrregularGrowingArea() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Triangle garden")
        scrollToScreenTag("action:area-triangle")
        compose.onNodeWithTag("action:area-triangle").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        val pixels = compose.onNodeWithTag("workspace:canvas").captureToImage().toPixelMap()
        val size = Size(pixels.width.toFloat(), pixels.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val topLeft = viewport.worldToCanvas(GardenPoint(3.0, 2.4), size)
        val bottomRight = viewport.worldToCanvas(GardenPoint(3.8, 1.4), size)
        var grassOutside = 0
        for (x in topLeft.x.toInt() until bottomRight.x.toInt()) {
            for (y in topLeft.y.toInt() until bottomRight.y.toInt()) {
                val color = pixels[x, y]
                if (color.red in 0.58f..0.75f && color.green in 0.72f..0.86f && color.blue in 0.49f..0.66f) {
                    grassOutside++
                }
            }
        }
        assertEquals("Grass must not spill beyond the triangle", 0, grassOutside)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w1000dp-h700dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun tiltedIrregularBedKeepsSoilInsideItsProjectedBoundary() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Tilted soil")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:placement-bed-polygon")
        compose.onNodeWithTag("action:placement-bed-polygon").performClick()
        scrollToScreenTag("field:placement-name")
        compose.onNodeWithTag("field:placement-name").performTextInput("Triangle")
        scrollToScreenTag("placement:canvas")
        val canvas = compose.onNodeWithTag("placement:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        fun ground(x: Float, y: Float) = Offset(18f + x * scale, size.height - 18f - y * scale * 0.72f)
        listOf(ground(0.5f, 1f), ground(1.5f, 1f), ground(1f, 2f)).forEach { point ->
            canvas.performTouchInput { click(point) }
        }
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        val pixels = compose.onNodeWithTag("workspace:canvas").captureToImage().toPixelMap()
        fun soilPixelsAt(point: Offset): Int {
            var count = 0
            for (x in point.x.toInt() - 4..point.x.toInt() + 4) {
                for (y in point.y.toInt() - 4..point.y.toInt() + 4) {
                    val color = pixels[x, y]
                    if (color.red in 0.68f..0.80f && color.green in 0.47f..0.62f && color.blue in 0.31f..0.47f) count++
                }
            }
            return count
        }
        assertTrue("The projected triangle must contain soil", soilPixelsAt(ground(0.9f, 1.3f)) > 40)
        assertEquals("Soil must not spill beyond the projected triangle", 0, soilPixelsAt(ground(1.4f, 1.7f)))
    }

    @Test
    fun immersiveWorkspaceKeepsCanvasAndRecoveryControlsOutsideDeliberateMenus() {
        compose.onNodeWithTag("tab:garden-maps").performClick()

        compose.onNodeWithTag("workspace:canvas").assertIsDisplayed()
        compose.onNodeWithTag("workspace:return").assertIsDisplayed()
        compose.onNodeWithTag("workspace:undo").assertIsDisplayed()
        compose.onNodeWithTag("workspace:redo").assertIsDisplayed()
        compose.onNodeWithTag("workspace:rail:add").assertIsDisplayed()
        listOf("properties", "objects", "plans", "display").forEach {
            compose.onNodeWithTag("workspace:rail:$it").fetchSemanticsNode()
        }
        compose.onAllNodesWithTag("tab:calendar").assertCountEquals(0)

        openWorkspaceMenu("plans")
        compose.onNodeWithTag("field:map-name").assertIsDisplayed()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
    }

    @Test
    fun backClosesPlansBeforeLeavingAnEmptyWorkspace() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        openWorkspaceMenu("plans")
        compose.onNodeWithTag("workspace:menu:plans").assertIsDisplayed()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("workspace:screen").assertIsDisplayed()
        compose.onNodeWithTag("workspace:menu:plans").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h480dp")
    fun curvedRailKeepsFadedCommandsAccessibleWithoutAcceptingTheirTouches() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        val entries = listOf(
            "add" to "Ajouter : créer des surfaces, des planches et des plantations",
            "properties" to "Propriétés : consulter ou modifier l’objet sélectionné",
            "objects" to "Objets : choisir un objet du plan de jardin",
            "plans" to "Plans : choisir ou créer un plan de jardin",
            "display" to "Affichage : régler la grille et le cadrage du plan",
        )
        val rail = compose.onNodeWithTag("workspace:rail")
        entries.forEachIndexed { index, (menu, description) ->
            if (index == 3) {
                compose.onNodeWithTag("workspace:rail:add").performTouchInput { swipeUp() }
                val scrollRange = rail.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
                assertTrue(
                    "Rail did not scroll: ${scrollRange.value()} of ${scrollRange.maxValue()}, " +
                        "viewport ${rail.fetchSemanticsNode().boundsInRoot}, " +
                        "Add ${compose.onNodeWithTag("workspace:rail:add").fetchSemanticsNode().boundsInRoot}",
                    scrollRange.value() > 0f,
                )
                rail.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 240f) }
                val endRange = rail.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
                assertEquals(240f, endRange.value(), 0.01f)
            }
            val entry = compose.onNodeWithTag("workspace:rail:$menu")
            assertEquals(
                description,
                entry.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single(),
            )
            val entryNode = entry.fetchSemanticsNode()
            assertTrue(
                "Rail command $menu is only ${entryNode.size.height}px tall at ${entryNode.boundsInRoot}",
                entryNode.size.height >= 48f *
                    androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
                        .resources.displayMetrics.density,
            )
            assertTrue(
                "Rail command $menu is only ${entryNode.size.width}px wide at ${entryNode.boundsInRoot}",
                entryNode.size.width >= 48f *
                    androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
                        .resources.displayMetrics.density,
            )
        }

        assertTrue(rail.fetchSemanticsNode().config.contains(SemanticsActions.ScrollBy))
        rail.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -240f) }
        compose.onNodeWithTag("workspace:rail:add").performTouchInput { click() }
        compose.onNodeWithTag("workspace:menu:add").assertIsDisplayed()
        val fadedEntry = compose.onNodeWithTag("workspace:rail:objects")
        fadedEntry.performTouchInput { click() }
        compose.onNodeWithTag("workspace:menu:objects").assertDoesNotExist()

        fadedEntry.performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("workspace:menu:objects").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun recoveryControlsStayCenteredWithinTheWorkspaceAndClearOfTheRail() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        val workspace = compose.onNodeWithTag("workspace:screen").fetchSemanticsNode().boundsInRoot
        val recovery = compose.onNodeWithTag("workspace:recovery").fetchSemanticsNode().boundsInRoot
        val rail = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("workspace:undo").assertIsDisplayed()
        compose.onNodeWithTag("workspace:redo").assertIsDisplayed()
        assertEquals(workspace.center.x, recovery.center.x, 1f)
        assertTrue(recovery.left >= workspace.left && recovery.right <= workspace.right)
        assertTrue(recovery.top >= workspace.top && recovery.bottom <= workspace.bottom)
        assertTrue(recovery.top >= rail.bottom || recovery.right <= rail.left)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun emptyPlanInvitationStaysClearOfTheRail() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        assertInvitationIsClear()
        createMap("Empty invitation")
        assertInvitationIsClear()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w200dp-h800dp")
    fun emptyPlanInvitationStaysClearOfTheRailOnNarrowScreens() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        assertInvitationIsClear()
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h800dp")
    fun englishEmptyPlanInvitationStaysClearOfTheRail() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        assertInvitationIsClear()
    }

    private fun assertInvitationIsClear() {
        val invitation = compose.onNodeWithTag("workspace:empty-invitation")
        invitation.assertIsDisplayed()
        val invitationBounds = invitation.fetchSemanticsNode().boundsInRoot
        val railBounds = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().boundsInRoot
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .resources.displayMetrics.density
        assertTrue("The invitation remains clear of the rail", invitationBounds.right + 8f * density <= railBounds.left)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w900dp")
    fun openingAWorkspaceMenuDoesNotResizeTheCanvas() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        val canvasWidth = compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().size.width

        openWorkspaceMenu("display")

        assertEquals(canvasWidth, compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().size.width)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h640dp")
    fun fitKeepsGrowingAreaPropertiesClearOfPhoneOverlays() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Phone fit")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        scrollToScreenTag("action:fit-map")
        compose.onNodeWithTag("action:fit-map").performClick()

        val properties = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
        listOf("screen:garden-maps", "workspace:rail", "workspace:return", "workspace:recovery").forEach { tag ->
            val obstacle = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("Fit places properties $properties over $tag $obstacle", !properties.overlaps(obstacle))
        }
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:menu-close"))
        compose.onNodeWithTag("action:menu-close").performClick()
        assertEquals(properties, compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h640dp")
    fun zoomOutAfterOverlayAwareFitDoesNotZoomIn() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Phone zoom")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:fit-map")
        compose.onNodeWithTag("action:fit-map").performClick()
        fun zoom(): Int {
            val text = compose.onNodeWithTag("map:viewport-zoom").fetchSemanticsNode()
                .config[SemanticsProperties.Text].single().text
            return requireNotNull(Regex("""\d+""").find(text)).value.toInt()
        }
        val fittedZoom = zoom()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:zoom-out"))
        compose.onNodeWithTag("action:zoom-out").performClick()
        assertTrue("Zoom out must not increase $fittedZoom% to ${zoom()}%", zoom() <= fittedZoom)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h360dp")
    fun fitKeepsTheGardenUsableOnAShortPhone() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Short fit")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        scrollToScreenTag("action:fit-map")
        compose.onNodeWithTag("action:fit-map").performClick()
        val text = compose.onNodeWithTag("map:viewport-zoom").fetchSemanticsNode()
            .config[SemanticsProperties.Text].single().text
        val percent = requireNotNull(Regex("""\d+""").find(text)).value.toInt()
        val size = compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().size
        val scale = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
            .pixelsPerMeter(Size(size.width.toFloat(), size.height.toFloat()))
        val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .resources.displayMetrics.density
        assertTrue("The fitted Growing Area must remain at least one usable touch target wide ($percent%)",
            4f * scale * percent / 100f >= 48f * density)
        val properties = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
        listOf("screen:garden-maps", "workspace:rail", "workspace:return", "workspace:recovery").forEach { tag ->
            val obstacle = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("Fit places properties $properties over $tag $obstacle", !properties.overlaps(obstacle))
        }
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h640dp")
    fun railAvoidsSystemGestureInsets() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        val initialCanvas = compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().boundsInRoot
        compose.runOnUiThread {
            val insets = androidx.core.view.WindowInsetsCompat.Builder()
                .setInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemGestures(),
                    androidx.core.graphics.Insets.of(40, 24, 40, 32),
                ).build()
            androidx.core.view.ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets)
        }
        compose.waitForIdle()
        val workspace = compose.onNodeWithTag("workspace:screen").fetchSemanticsNode().boundsInRoot
        assertEquals(initialCanvas, compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().boundsInRoot)
        val rail = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().boundsInRoot
        assertTrue("Rail $rail must avoid the system gesture strip at ${workspace.right}",
            rail.right <= workspace.right - 40f)
        val invitation = compose.onNodeWithTag("workspace:empty-invitation").fetchSemanticsNode().boundsInRoot
        assertTrue("Invitation $invitation must remain clear of rail $rail", invitation.right <= rail.left)
        listOf("add", "properties", "objects", "plans", "display").forEach { menu ->
            val bounds = compose.onNodeWithTag("workspace:rail:$menu").fetchSemanticsNode().boundsInRoot
            assertTrue("Rail command $menu at $bounds must avoid the system gesture strip", bounds.right <= workspace.right - 40f)
        }
        val back = compose.onNodeWithTag("workspace:return").fetchSemanticsNode().boundsInRoot
        assertTrue("Return $back must avoid the system gesture strip", back.left >= workspace.left + 40f)
        assertTrue("Return $back must avoid the top system interaction area", back.top >= workspace.top + 24f)
        val recovery = compose.onNodeWithTag("workspace:recovery").fetchSemanticsNode().boundsInRoot
        assertTrue("Recovery $recovery must avoid the bottom system interaction area", recovery.bottom <= workspace.bottom - 32f)
        assertTrue("Rail $rail must avoid vertical system interaction areas",
            rail.top >= workspace.top + 24f && rail.bottom <= workspace.bottom - 32f)
        createMap("Inset fit")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        openWorkspaceMenu("display")
        val panel = compose.onNodeWithTag("screen:garden-maps").fetchSemanticsNode().boundsInRoot
        assertTrue("Panel $panel must avoid the system gesture strip", panel.left >= workspace.left + 40f)
        assertTrue("Panel $panel must avoid the bottom system interaction area", panel.bottom <= workspace.bottom - 32f)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:fit-map"))
        compose.onNodeWithTag("action:fit-map").performClick()
        val fittedProperties = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
        assertTrue("Fit must keep properties $fittedProperties inside safe interaction areas",
            fittedProperties.left >= workspace.left + 40f && fittedProperties.right <= workspace.right - 40f &&
                fittedProperties.top >= workspace.top + 24f && fittedProperties.bottom <= workspace.bottom - 32f)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:pan-right"))
        repeat(30) { compose.onNodeWithTag("action:pan-right").performClick() }
        val properties = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
        assertTrue("Properties $properties must avoid the system gesture strip", properties.right <= workspace.right - 40f)
    }

    @Test
    fun selectingBedWaitsForExplicitPropertiesAndKeepsSelectionWhenClosed() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Passive selection")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        openWorkspaceMenu("objects")
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").performClick()

        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        openWorkspaceMenu("add")
        scrollToScreenTag("action:selection-properties")
        compose.onNodeWithTag("action:selection-properties").assertIsDisplayed().performClick()
        openWorkspaceMenu("properties")
        compose.onNodeWithTag("workspace:rail:properties").assertIsSelected()
        compose.onNodeWithTag("inspector:sheet").assertIsDisplayed()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("action:inspector:close"))
        compose.onNodeWithTag("action:inspector:close").performClick()
        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
        compose.onNodeWithTag("action:selection-properties").assertIsDisplayed()
    }

    @Test
    fun backClosesPlacementFieldsBeforeCancelingThePreview() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement back")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:placement-bed-rectangle")
        compose.onNodeWithTag("action:placement-bed-rectangle").performClick()
        scrollToScreenTag("field:placement-name")
        compose.onNodeWithTag("field:placement-name").performTextInput("North")

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("placement:canvas").assertIsDisplayed()
        openWorkspaceMenu("add")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-name"))
        compose.onNodeWithTag("field:placement-name").assertTextContains("North")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("placement:canvas").assertIsDisplayed()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
    }

    @Test
    fun switchingMenusHidesButKeepsThePlacementDraft() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement menu")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:placement-bed-rectangle")
        compose.onNodeWithTag("action:placement-bed-rectangle").performClick()
        scrollToScreenTag("field:placement-name")
        compose.onNodeWithTag("field:placement-name").performTextInput("North")
        openWorkspaceMenu("display")
        compose.onNodeWithTag("field:placement-name").assertIsNotDisplayed()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:fit-map"))
        compose.onNodeWithTag("action:fit-map").assertIsDisplayed()
        openWorkspaceMenu("add")
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("field:placement-name"))
        compose.onNodeWithTag("field:placement-name").assertTextContains("North")
    }

    @Test
    fun placementBlocksObjectSelectionUntilItIsCanceled() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement selection")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        fun bedWidth() = compose.onNodeWithTag("field:inspector:width")
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").performClick()
        openWorkspaceMenu("properties")
        val committedWidth = bedWidth()
        compose.onNodeWithTag("action:menu-close").performClick()
        scrollToScreenTag("action:placement-bed-rectangle")
        compose.onNodeWithTag("action:placement-bed-rectangle").performClick()

        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").assertIsNotEnabled()
        openWorkspaceMenu("properties")
        compose.onNodeWithTag("screen:garden-maps")
            .performScrollToNode(hasTestTag("workspace:placement-selection-blocked"))
        compose.onNodeWithTag("workspace:placement-selection-blocked").assertIsDisplayed()
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()

        scrollToScreenTag("action:placement-cancel")
        compose.onNodeWithTag("action:placement-cancel").performClick()
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").assertIsEnabled().performClick()
        openWorkspaceMenu("properties")
        compose.onNodeWithTag("action:inspector:apply").assertIsDisplayed()
        assertEquals(committedWidth, bedWidth())

        compose.onNodeWithTag("workspace:undo").performSemanticsAction(SemanticsActions.OnClick) { it() }
        openWorkspaceMenu("objects")
        compose.onNodeWithTag("map:object:bed:North").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun phonePropertiesUseOneBottomOverlay() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Phone panel")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").performClick()
        openWorkspaceMenu("properties")

        val content = compose.onNodeWithTag("screen:garden-maps").fetchSemanticsNode().boundsInRoot
        val sheet = compose.onNodeWithTag("inspector:sheet").fetchSemanticsNode().boundsInRoot
        assertTrue(sheet.left <= content.left && sheet.right >= content.right)
        assertTrue(sheet.top <= content.top && sheet.bottom >= content.bottom)
        compose.onNodeWithTag("action:inspector:apply").assertIsDisplayed()
        compose.onNodeWithTag("action:inspector:discard").assertIsDisplayed()
    }

    @Test
    fun contextualPropertiesRejectsSecondPointerAndSupportsImmediateSemanticsActivation() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Pointer recovery")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        openWorkspaceMenu("objects")
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North").performClick()

        val canvas = compose.onNodeWithTag("workspace:canvas")
        val canvasSize = canvas.fetchSemanticsNode().size
        val canvasBounds = canvas.fetchSemanticsNode().boundsInRoot
        val propertiesCenter = compose.onNodeWithTag("action:selection-properties")
            .fetchSemanticsNode().boundsInRoot.center - canvasBounds.topLeft
        canvas.performTouchInput {
            down(0, Offset(24f, canvasSize.height - 24f))
            down(1, propertiesCenter)
            up(1)
            cancel()
        }
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()

        compose.onNodeWithTag("action:selection-properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("workspace:rail:properties").assertIsSelected()
        compose.onNodeWithTag("inspector:panel").assertIsDisplayed()
    }

    @Test
    fun mapPanTemporarilyDisablesRailAndRestoresItImmediatelyOnRelease() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Gesture ownership")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        canvas.performTouchInput {
            down(Offset(size.width * 0.3f, size.height * 0.3f))
            moveTo(Offset(size.width * 0.4f, size.height * 0.3f))
        }
        compose.onNodeWithTag("workspace:rail:plans").assertIsNotEnabled()
        canvas.performTouchInput { up() }
        compose.onNodeWithTag("workspace:rail:plans").assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("field:map-name").assertIsDisplayed()
    }

    @Test
    fun railAcceptsInputDuringRecoveryAfterRelease() = assertRailAcceptsInputDuringRecovery(cancel = false)

    @Test
    fun railAcceptsInputDuringRecoveryAfterCancellation() = assertRailAcceptsInputDuringRecovery(cancel = true)

    private fun assertRailAcceptsInputDuringRecovery(cancel: Boolean) {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Recovery clock")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        canvas.performTouchInput {
            down(Offset(width * 0.3f, height * 0.2f))
            moveTo(Offset(width * 0.45f, height * 0.2f))
        }
        compose.onNodeWithTag("workspace:rail:add").assertIsNotEnabled()
        compose.mainClock.autoAdvance = false
        try {
            canvas.performTouchInput { if (cancel) cancel() else up() }
            // Deliver Android input without advancing the paused Compose animation clock.
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            compose.runOnIdle {}
            compose.mainClock.advanceTimeBy(48)
            compose.onNodeWithTag("workspace:rail:add").assertIsEnabled()
                .performTouchInput { click() }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            compose.mainClock.advanceTimeBy(48)
            compose.onNodeWithTag("workspace:menu:add").assertIsDisplayed()
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test
    fun railRemainsOperableWithPlatformAnimationsDisabled() {
        val resolver = compose.activity.contentResolver
        val setting = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
        val original = android.provider.Settings.Global.getFloat(resolver, setting, 1f)
        try {
            android.provider.Settings.Global.putFloat(resolver, setting, 0f)
            assertEquals(0f, android.provider.Settings.Global.getFloat(resolver, setting, 1f), 0f)
            compose.activityRule.scenario.recreate()
            compose.onNodeWithTag("tab:garden-maps").performClick()
            createMap("Reduced motion")
            compose.onNodeWithTag("action:menu-close").performClick()
            val canvas = compose.onNodeWithTag("workspace:canvas")
            canvas.performTouchInput {
                down(Offset(width * 0.3f, height * 0.2f))
                moveTo(Offset(width * 0.45f, height * 0.2f))
            }
            compose.onNodeWithTag("workspace:rail:add").assertIsNotEnabled()
            canvas.performTouchInput { cancel() }
            compose.onNodeWithTag("workspace:rail:add").assertIsEnabled().performTouchInput { click() }
            compose.onNodeWithTag("workspace:menu:add").assertIsDisplayed()
        } finally {
            android.provider.Settings.Global.putFloat(resolver, setting, original)
        }
    }

    @Test
    fun railSemanticsCannotInterruptMapManipulation() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Semantics during gesture")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        canvas.performTouchInput {
            down(Offset(width * 0.3f, height * 0.2f))
            moveTo(Offset(width * 0.45f, height * 0.2f))
        }
        compose.onNodeWithTag("workspace:rail:plans").assertIsNotEnabled()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("field:map-name").assertDoesNotExist()
        canvas.performTouchInput { cancel() }
        compose.onNodeWithTag("workspace:rail:plans").assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("field:map-name").assertIsDisplayed()
    }

    @Test
    fun railGestureRejectsAdditionalMapPointer() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Rail ownership")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val rail = compose.onNodeWithTag("workspace:rail:add").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        val start = Offset(bounds.width * 0.3f, bounds.height * 0.25f)
        canvas.performTouchInput {
            down(0, rail)
            down(1, start)
            moveTo(1, start + Offset(70f, 0f))
        }
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled()
        canvas.performTouchInput { cancel() }
    }

    @Test
    fun railDragAcrossMapKeepsSelectionAndViewport() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Rail drag")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        openWorkspaceMenu("objects")
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }
        val before = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val start = compose.onNodeWithTag("workspace:rail:add").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        canvas.performTouchInput { down(start); moveTo(start - Offset(100f, 100f)) }
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled()
        canvas.performTouchInput { up() }
        assertEquals(before, compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h480dp")
    fun scrollingVisibleRailChangesReachabilityWithoutMovingMap() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Rail scrolling")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        openWorkspaceMenu("objects")
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }

        val selectedBefore = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
        val rail = compose.onNodeWithTag("workspace:rail")
        val before = rail.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        val add = compose.onNodeWithTag("workspace:rail:add")
        add.assertIsDisplayed().performTouchInput {
            val start = Offset(width / 2f, height / 2f)
            down(start)
            moveTo(start - Offset(0f, 90f))
        }
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled()
        add.performTouchInput { up() }
        val after = rail.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        assertTrue("A drag on the visible rail scrolls its commands", after > before)
        assertEquals(selectedBefore, compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h480dp")
    fun mapPinchCanStartSecondPointerInFadedRailRegion() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Faded rail pinch")
        openWorkspaceMenu("display")
        val before = compose.onNodeWithTag("map:viewport-zoom")
            .fetchSemanticsNode().config[SemanticsProperties.Text]
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val faded = compose.onNodeWithTag("workspace:rail:objects").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        canvas.performTouchInput {
            val first = Offset(width * 0.4f, faded.y)
            down(0, first)
            down(1, faded)
            moveTo(0, first - Offset(width * 0.2f, 0f))
            up(1)
            up(0)
        }
        openWorkspaceMenu("display")
        val after = compose.onNodeWithTag("map:viewport-zoom")
            .fetchSemanticsNode().config[SemanticsProperties.Text]
        assertTrue("The faded rail region passes a second pointer to the map pinch", before != after)
    }

    @Test
    fun mapStartRejectsAnAdditionalRailTapUntilAllPointersAreReleased() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Map ownership")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val rail = compose.onNodeWithTag("workspace:rail:add").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        canvas.performTouchInput {
            down(0, Offset(bounds.width * 0.3f, bounds.height * 0.2f))
            down(1, rail)
            up(1)
            up(0)
        }
        compose.onNodeWithTag("workspace:menu:add").assertDoesNotExist()
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled().performTouchInput { click() }
        compose.onNodeWithTag("workspace:menu:add").assertIsDisplayed()
    }

    @Test
    fun mapStartRejectsAnAdditionalReturnTap() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Return ownership")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val returnPoint = compose.onNodeWithTag("workspace:return").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        canvas.performTouchInput {
            down(0, Offset(bounds.width * 0.3f, bounds.height * 0.2f))
            down(1, returnPoint)
            up(1)
            up(0)
        }
        compose.onNodeWithTag("workspace:canvas").assertIsDisplayed()
    }

    @Test
    fun pinchAndStopRestoreRailAvailability() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Pinch interruption")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        canvas.performTouchInput {
            down(0, Offset(width * 0.3f, height * 0.25f))
            down(1, Offset(width * 0.5f, height * 0.25f))
            moveTo(1, Offset(width * 0.7f, height * 0.25f))
        }
        compose.onNodeWithTag("workspace:rail:plans").assertIsNotEnabled()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithTag("workspace:rail:plans").assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("field:map-name").assertIsDisplayed()
        canvas.performTouchInput { cancel() }
    }

    @Test
    fun backCancelsActiveMapGestureWithoutLeavingWorkspace() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Back while panning")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        canvas.performTouchInput {
            down(Offset(width * 0.3f, height * 0.3f))
            moveTo(Offset(width * 0.4f, height * 0.3f))
        }
        compose.onNodeWithTag("workspace:rail:plans").assertIsNotEnabled()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("workspace:canvas").assertIsDisplayed()
        compose.onNodeWithTag("workspace:rail:plans").assertIsEnabled()
        canvas.performTouchInput { up() }
    }

    @Test
    fun placementPanCancellationRestoresCommandsAndRetainsDraft() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement gesture")
        scrollToScreenTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("placement:canvas")
        canvas.performTouchInput {
            down(Offset(width * 0.3f, height * 0.2f))
            moveTo(Offset(width * 0.45f, height * 0.2f))
        }
        compose.onNodeWithTag("workspace:rail:add").assertIsNotEnabled()
        canvas.performTouchInput { cancel() }
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled().performClick()
        scrollToScreenTag("action:placement-cancel")
        compose.onNodeWithTag("action:placement-cancel").assertIsDisplayed().performClick()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
    }

    @Test
    fun mapDragAcrossRailDoesNotOpenMenuAndCommandsRecover() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Crossing")
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val target = compose.onNodeWithTag("workspace:rail:add").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        canvas.performTouchInput {
            down(Offset(bounds.width * 0.25f, target.y))
            moveTo(target)
        }
        compose.onNodeWithTag("workspace:rail:add").assertIsNotEnabled()
        canvas.performTouchInput { up() }
        compose.onNodeWithTag("workspace:menu:add").assertDoesNotExist()
        compose.onNodeWithTag("workspace:rail:add").assertIsEnabled().performTouchInput { click() }
        compose.onNodeWithTag("workspace:menu:add").assertIsDisplayed()
    }

    @Test
    fun selectedObjectManipulationHidesPropertiesAndCancelRestoresImmediateActivation() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Selected drag")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        openWorkspaceMenu("objects")
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("action:selection-properties").assertIsDisplayed()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val pixels = canvas.fetchSemanticsNode().size
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(0.5, 0.5), Size(pixels.width.toFloat(), pixels.height.toFloat()))
        canvas.performTouchInput { down(start); moveTo(start + Offset(40f, 0f)) }
        compose.onNodeWithTag("workspace:rail:properties").assertIsNotEnabled()
        compose.onNodeWithTag("action:selection-properties").assertDoesNotExist()
        canvas.performTouchInput { cancel() }
        compose.onNodeWithTag("action:selection-properties").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").assertIsDisplayed()
    }

    @Test
    fun secondPointerOnPropertiesInterruptsAnActiveDragWithoutSaving() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Interrupted drag")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        openWorkspaceMenu("objects")
        scrollToScreenTag("map:object:bed:North")
        compose.onNodeWithTag("map:object:bed:North")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("action:selection-properties").performClick()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        val before = compose.onNodeWithTag("field:inspector:x").fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("action:inspector:close"))
        compose.onNodeWithTag("action:inspector:close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        val properties = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot.center - bounds.topLeft
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        val start = viewport.worldToCanvas(GardenPoint(0.5, 0.5), Size(bounds.width, bounds.height))
        canvas.performTouchInput {
            down(0, start)
            moveTo(0, start + Offset(40f, 0f))
            down(1, properties)
            up(1)
            up(0)
        }
        compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
        compose.onNodeWithTag("action:selection-properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        assertEquals(before, compose.onNodeWithTag("field:inspector:x").fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }

    @Test
    fun measurementGridIsOptionalAndRejectsInvalidSpacing() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Measurement grid")
        openWorkspaceMenu("display")
        scrollToScreenTag("action:grid-enable")
        compose.onNodeWithTag("field:grid-spacing").performTextClearance()
        compose.onNodeWithTag("field:grid-spacing").performTextInput("0")
        compose.onNodeWithTag("action:grid-enable").assertIsNotEnabled()
        compose.onNodeWithTag("field:grid-spacing").performTextClearance()
        compose.onNodeWithTag("field:grid-spacing").performTextInput("0,25")
        compose.onNodeWithTag("action:grid-enable").assertIsEnabled().performClick()
        scrollToScreenTag("action:grid-disable")
        compose.onNodeWithTag("action:grid-disable").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun rectanglePlacementUsesTheFullWorkspaceCanvas() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Workspace placement")
        scrollToScreenTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        scrollToScreenTag("field:placement-x")
        val field = compose.onNodeWithTag("field:placement-x")
        val originalX = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text

        val workspace = compose.onNodeWithTag("workspace:canvas")
        workspace.performTouchInput { click(Offset(width * 0.5f, height * 0.2f)) }

        assertNotEquals(originalX, field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        assertEquals(
            workspace.fetchSemanticsNode().boundsInRoot,
            compose.onNodeWithTag("placement:canvas").fetchSemanticsNode().boundsInRoot,
        )
        compose.onAllNodesWithTag("placement:canvas").assertCountEquals(1)
        compose.onNodeWithTag("map:geometry-preview").assertDoesNotExist()
        val firstX = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.onNodeWithTag("placement:canvas").performTouchInput { click(Offset(width * 0.3f, height * 0.3f)) }
        openWorkspaceMenu("add")
        scrollToScreenTag("field:placement-x")
        assertNotEquals(firstX, field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }

    @Test
    fun areaPlacementRemainsDraftUntilFinishAndCanBeUndone() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement draft")
        scrollToScreenTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        scrollToScreenTag("placement:canvas")
        compose.onNodeWithTag("placement:canvas").assertIsDisplayed()
        scrollToScreenTag("action:placement-cancel")
        compose.onNodeWithTag("action:placement-cancel").performClick()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
        scrollToScreenTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").performClick()
        scrollToScreenTag("map:geometry-preview")
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
        compose.onNodeWithTag("workspace:undo").performTouchInput { click() }
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
        compose.onNodeWithTag("workspace:redo").performTouchInput { click() }
        scrollToScreenTag("map:geometry-preview")
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
        compose.onNodeWithTag("workspace:empty-invitation").assertDoesNotExist()
    }

    @Test
    fun polygonGrowingAreaIsTracedWithSuccessiveCanvasTaps() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Polygon placement")
        scrollToScreenTag("action:placement-area-polygon")
        compose.onNodeWithTag("action:placement-area-polygon").performClick()
        scrollToScreenTag("placement:canvas")
        compose.onNodeWithTag("placement:canvas").performTouchInput {
            click(Offset(width * 0.2f, height * 0.2f))
            click(Offset(width * 0.8f, height * 0.2f))
            click(Offset(width * 0.5f, height * 0.8f))
        }
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        scrollToScreenTag("map:geometry-preview")
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
    }

    @Test
    fun bedPlacementRejectsOutsideAreaAndFinishesInside() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Bed placement")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:placement-bed-rectangle")
        compose.onNodeWithTag("action:placement-bed-rectangle").performClick()
        positionPlacementOnWorkspace()
        compose.onNodeWithTag("field:placement-y").performTextInput("0")
        scrollToScreenTag("field:placement-name")
        compose.onNodeWithTag("field:placement-name").performTextInput("North")
        compose.onNodeWithTag("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("10")
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").performClick()
        scrollToScreenTag("message:placement-invalid")
        compose.onNodeWithTag("message:placement-invalid").assertIsDisplayed()
        scrollToScreenTag("field:placement-x")
        compose.onNodeWithTag("field:placement-x").performTextClearance()
        compose.onNodeWithTag("field:placement-x").performTextInput("0,5")
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").performClick()
        scrollToScreenTag("map:bed:North")
        compose.onNodeWithTag("map:bed:North").assertIsDisplayed()
    }

    @Test
    fun polygonBedCanBeCreatedWithExactVertices() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Polygon bed")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:placement-bed-polygon")
        compose.onNodeWithTag("action:placement-bed-polygon").performClick()
        scrollToScreenTag("field:placement-name")
        compose.onNodeWithTag("field:placement-name").performTextInput("Polygon bed")
        listOf("0,5" to "0,5", "2" to "0,5", "1" to "1,5").forEach { (x, y) ->
            scrollToScreenTag("field:placement-x")
            compose.onNodeWithTag("field:placement-x").performTextClearance()
            compose.onNodeWithTag("field:placement-x").performTextInput(x)
            compose.onNodeWithTag("field:placement-y").performTextClearance()
            compose.onNodeWithTag("field:placement-y").performTextInput(y)
            scrollToScreenTag("action:placement-add-vertex")
            compose.onNodeWithTag("action:placement-add-vertex").performClick()
        }
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        scrollToScreenTag("field:bed:Polygon bed:0:length")
        compose.onNodeWithTag("field:bed:Polygon bed:0:length").assertTextContains("1,50")
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun polygonBedPlacementUsesTheWorkspaceCanvas() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Polygon workspace")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:placement-bed-polygon")
        compose.onNodeWithTag("action:placement-bed-polygon").performClick()
        scrollToScreenTag("field:placement-name")
        compose.onNodeWithTag("field:placement-name").performTextInput("Workspace polygon")
        scrollToScreenTag("placement:canvas")
        val canvas = compose.onNodeWithTag("placement:canvas")
        assertEquals(compose.onNodeWithTag("workspace:canvas").fetchSemanticsNode().boundsInRoot,
            canvas.fetchSemanticsNode().boundsInRoot)
        val pixels = canvas.fetchSemanticsNode().size
        val size = Size(pixels.width.toFloat(), pixels.height.toFloat())
        val viewport = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
        listOf(GardenPoint(0.5, 1.0), GardenPoint(1.5, 1.0), GardenPoint(1.0, 2.0)).forEach { point ->
            canvas.performTouchInput { click(viewport.worldToCanvas(point, size)) }
        }
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        scrollToScreenTag("field:bed:Workspace polygon:0:length")
        compose.onNodeWithTag("field:bed:Workspace polygon:0:length").assertTextContains("1,00")
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun tiltedGroundPlacementKeepsRealWorldMeasurementsAfterRecreation() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Tilted placement")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        scrollToScreenTag("action:placement-bed-polygon")
        compose.onNodeWithTag("action:placement-bed-polygon").performClick()
        scrollToScreenTag("field:placement-name")
        compose.onNodeWithTag("field:placement-name").performTextInput("Tilted bed")
        scrollToScreenTag("placement:canvas")
        val canvas = compose.onNodeWithTag("placement:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        fun ground(x: Float, y: Float) = Offset(18f + x * scale, size.height - 18f - y * scale * 0.72f)
        listOf(ground(0.5f, 1f), ground(1.5f, 1f), ground(1.5f, 2f)).forEach { point ->
            canvas.performTouchInput { click(point) }
        }
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        scrollToScreenTag("field:bed:Tilted bed:1:length")
        compose.onNodeWithTag("field:bed:Tilted bed:1:length").assertTextContains("1,00")
        compose.activityRule.scenario.recreate()
        scrollToScreenTag("field:bed:Tilted bed:1:length")
        compose.onNodeWithTag("field:bed:Tilted bed:1:length").assertTextContains("1,00")
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun tappingTheVisibleTomatoAboveItsPhysicalFootprintSelectsIt() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Illustrated selection")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-width").performTextInput("0,8")
        compose.onNodeWithTag("field:planting-height").performTextInput("0,8")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        canvas.performTouchInput { click(center - Offset(0f, 0.65f * scale)) }
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun tappingOverlappingArtworkSelectsTheNearerPlantingEvenWhenItWasCreatedFirst() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Depth order")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "0,8", "height" to "0,8").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,5")
        scrollToScreenTag("field:planting-y")
        compose.onNodeWithTag("field:planting-y").performTextClearance()
        compose.onNodeWithTag("field:planting-y").performTextInput("0,7")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("field:planting-edit:1-y")
        compose.onNodeWithTag("field:planting-edit:1-y").assertTextContains("0,7")
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val near = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        canvas.performTouchInput { click(near - Offset(0f, 0.4f * scale)) }
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun distantMarkersRemainIndividuallySelectable() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Separate markers")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:lettuce"))
        compose.onNodeWithTag("crop:lettuce").performClick()
        listOf("x" to "0,35", "y" to "0,5", "width" to "0,1", "height" to "0,1").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,35")
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextClearance()
        compose.onNodeWithTag("field:planting-x").performTextInput("0,95")
        scrollToScreenTag("field:planting-y")
        compose.onNodeWithTag("field:planting-y").performTextClearance()
        compose.onNodeWithTag("field:planting-y").performTextInput("0,9")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("field:planting-edit:1-x")
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("0,95")
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        compose.onNodeWithTag("map:geometry-preview")
            .assertContentDescriptionContains("Repères de plantation : Laitue, Laitue", substring = true)
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        fun marker(x: Float, y: Float) = Offset(18f + x * scale, size.height - 18f - y * scale * 0.72f)
        val center = marker(0.35f, 0.5f)
        val pixels = canvas.captureToImage().toPixelMap()
        val density = compose.density.density
        var cuePixels = 0
        for (x in (center.x - 12 * density).toInt()..(center.x + 12 * density).toInt()) {
            for (y in (center.y + 13 * density).toInt()..(center.y + 19 * density).toInt()) {
                val color = pixels[x, y]
                if (color.red < 0.35f && color.green < 0.40f && color.blue < 0.35f) cuePixels++
            }
        }
        assertTrue("A marker has a readable non-color crop cue: $cuePixels pixels", cuePixels >= 6)
        canvas.performTouchInput { click(marker(0.35f, 0.5f) - Offset(0f, 20f * compose.density.density)) }
        scrollToScreenTag("map:selection")
        compose.onNodeWithTag("map:selection").assertTextContains("Plantation 1", substring = true)
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertIsSelected()
        compose.onNodeWithTag("action:menu-close").performClick()
        canvas.performTouchInput { click(marker(0.95f, 0.9f) - Offset(0f, 20f * compose.density.density)) }
        scrollToScreenTag("map:object:planting:1")
        compose.onNodeWithTag("map:object:planting:1").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun zoomingChangesBetweenIllustrationAndMarkerWithoutChangingMeasurements() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Zoom marker")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:lettuce"))
        compose.onNodeWithTag("crop:lettuce").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "0,8", "height" to "0,8").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        openWorkspaceMenu("display")
        scrollToScreenTag("action:zoom-out")
        repeat(2) { compose.onNodeWithTag("action:zoom-out").performClick() }
        compose.onNodeWithTag("map:geometry-preview")
            .assertContentDescriptionContains("Repères de plantation : Laitue", substring = true)
        scrollToScreenTag("action:zoom-in")
        repeat(2) { compose.onNodeWithTag("action:zoom-in").performClick() }
        val description = compose.onNodeWithTag("map:geometry-preview").fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue("Zooming back in restores the illustration: $description", !description.contains("Repères de plantation"))
        openWorkspaceMenu("objects")
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertTextContains("Laitue", substring = true).performClick()
        compose.onNodeWithTag("workspace:rail:properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        compose.onNodeWithTag("field:inspector:x").assertTextContains("0,5")
        compose.onNodeWithTag("field:inspector:y").assertTextContains("0,5")
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:width"))
        compose.onNodeWithTag("field:inspector:width").assertTextContains("0,8")
        compose.onNodeWithTag("field:inspector:height").assertTextContains("0,8")
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun overlappingDistantMarkersSelectTheTopmostAndObjectsReachTheOther() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Crowded markers")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:lettuce"))
        compose.onNodeWithTag("crop:lettuce").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "0,1", "height" to "0,1").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("field:planting-y")
        compose.onNodeWithTag("field:planting-y").performTextClearance()
        compose.onNodeWithTag("field:planting-y").performTextInput("0,55")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        canvas.performTouchInput { click(center - Offset(0f, 20f * compose.density.density)) }
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertIsSelected()
        scrollToScreenTag("map:object:planting:1")
        compose.onNodeWithTag("map:object:planting:1").assertTextContains("Laitue", substring = true).performClick()
        compose.onNodeWithTag("map:object:planting:1").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w1000dp-h700dp")
    fun overlappingDistantMarkersRemainSelectableInWideLayout() {
        overlappingDistantMarkersSelectTheTopmostAndObjectsReachTheOther()
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h800dp")
    fun distantCropNamesAreAccessibleInEnglish() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("English markers")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:lettuce"))
        compose.onNodeWithTag("crop:lettuce").performClick()
        listOf("x" to "0.5", "y" to "0.5", "width" to "0.1", "height" to "0.1").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        compose.onNodeWithTag("map:geometry-preview")
            .assertContentDescriptionContains("Planting markers: Lettuce", substring = true)
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertTextContains("Lettuce", substring = true)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun draggingArtworkMovesThePhysicalPlantingByThePointerDisplacement() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Artwork drag")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "1,5", "height" to "1,5").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        val leaf = center + Offset(0.19f * 1.5f * scale, -0.67f * 1.5f * scale)
        canvas.performTouchInput { click(leaf) }
        canvas.performTouchInput {
            down(leaf)
            moveTo(leaf + Offset(0.2f * scale, 0f))
            up()
        }
        compose.onNodeWithTag("action:selection-properties").performClick()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        compose.onNodeWithTag("field:inspector:x").assertTextContains("0,7")
        compose.onNodeWithTag("field:inspector:y").assertTextContains("0,5")
        compose.onNodeWithTag("action:inspector:close").performClick()
        compose.onNodeWithTag("workspace:undo").performClick()
        compose.onNodeWithTag("workspace:rail:properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        compose.onNodeWithTag("field:inspector:x").assertTextContains("0,5")
        compose.onNodeWithTag("action:inspector:close").performClick()
        compose.onNodeWithTag("workspace:redo").performClick()
        compose.onNodeWithTag("workspace:rail:properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        compose.onNodeWithTag("field:inspector:x").assertTextContains("0,7")
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun snappingAnArtworkDragUsesThePhysicalPlantingPositionNotTheFinger() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Artwork snapping")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "1,5", "height" to "1,5").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("action:grid-enable")
        compose.onNodeWithTag("field:grid-spacing").performTextClearance()
        compose.onNodeWithTag("field:grid-spacing").performTextInput("0,25")
        compose.onNodeWithTag("action:grid-enable").performClick()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        val leaf = center + Offset(0.19f * 1.5f * scale, -0.67f * 1.5f * scale)
        canvas.performTouchInput {
            down(leaf)
            moveTo(leaf + Offset(0.2f * scale, 0f))
            up()
        }
        compose.onNodeWithTag("workspace:rail:properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:x"))
        compose.onNodeWithTag("field:inspector:x").assertTextContains("0,75")
        compose.onNodeWithTag("field:inspector:y").assertTextContains("0,5")
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun fitKeepsTallPlantArtworkClearOfTheDisplayPanelAndWorkspaceEdges() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Artwork fit")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "4", "height" to "4").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("action:fit-map")
        compose.onNodeWithTag("action:fit-map").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()

        val canvas = compose.onNodeWithTag("workspace:canvas")
        val origin = canvas.fetchSemanticsNode().boundsInRoot.topLeft
        val panel = compose.onNodeWithTag("screen:garden-maps").fetchSemanticsNode().boundsInRoot
        val rail = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().boundsInRoot
        val pixels = canvas.captureToImage().toPixelMap()
        var artworkPixels = 0
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) {
            val c = pixels[x, y]
            val fruit = c.red > 0.7f && c.green in 0.25f..0.53f && c.blue < 0.40f
            val stem = c.red in 0.25f..0.26f && c.green in 0.42f..0.43f && c.blue in 0.22f..0.23f
            if (fruit || stem) {
                artworkPixels++
                val point = origin + Offset(x.toFloat(), y.toFloat())
                assertTrue("Fit leaves artwork away from the screen edge: $x,$y color=$c of ${pixels.width}x${pixels.height}, panel=$panel, rail=$rail", x >= 8 && y >= 8 &&
                    x < pixels.width - 8 && y < pixels.height - 8)
                assertTrue("Fit leaves artwork outside the display panel: $point in $panel", !panel.contains(point))
                assertTrue("Fit leaves artwork outside the rail: $point in $rail", !rail.contains(point))
            }
        }
        assertTrue("Fitted tomato remains visible: $artworkPixels pixels", artworkPixels > 20)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w1000dp-h700dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun fitKeepsTallPlantArtworkClearOfWideLayoutControls() {
        fitKeepsTallPlantArtworkClearOfTheDisplayPanelAndWorkspaceEdges()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w600dp-h350dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun fitKeepsTallPlantArtworkClearOfShortLayoutControls() {
        fitKeepsTallPlantArtworkClearOfTheDisplayPanelAndWorkspaceEdges()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun rotatingThePhysicalFootprintLeavesTheIllustrationUpright() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Upright artwork")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "1,5", "height" to "0,8").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("action:fit-map")
        compose.onNodeWithTag("action:fit-map").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        fun tomatoPixels(): Set<Pair<Int, Int>> {
            compose.mainClock.advanceTimeBy(500)
            val pixels = compose.onNodeWithTag("workspace:canvas").captureToImage().toPixelMap()
            return buildSet {
                for (x in 0 until pixels.width) for (y in 0 until pixels.height) {
                    val c = pixels[x, y]
                    if (c.red > 0.7f && c.green in 0.25f..0.53f && c.blue < 0.40f) add(x to y)
                }
            }
        }
        val before = tomatoPixels()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.onNodeWithTag("workspace:rail:properties")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:orientation"))
        compose.onNodeWithTag("field:inspector:orientation").performTextClearance()
        compose.onNodeWithTag("field:inspector:orientation").performTextInput("90")
        compose.onNodeWithTag("action:inspector:apply").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val after = tomatoPixels()
        assertTrue("The tomato should be visible before rotation", before.size > 20)
        assertEquals("Rotating the footprint must not rotate or move its artwork", before, after)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun pumpkinPlantingShowsItsOrangeFruit() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Pumpkin artwork")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:pumpkins"))
        compose.onNodeWithTag("crop:pumpkins").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "1,5", "height" to "1,5").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        compose.onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.mainClock.advanceTimeBy(500)
        val pixels = compose.onNodeWithTag("workspace:canvas").captureToImage().toPixelMap()
        var orange = 0
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) {
            val c = pixels[x, y]
            if (c.red > 0.85f && c.green in 0.38f..0.56f && c.blue < 0.25f) orange++
        }
        assertTrue("Pumpkin should have a visible orange fruit: $orange pixels", orange > 30)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun eggplantPlantingShowsItsPurpleFruit() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Eggplant artwork")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:eggplants"))
        compose.onNodeWithTag("crop:eggplants").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "1,5", "height" to "1,5").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.mainClock.advanceTimeBy(500)
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val pixels = canvas.captureToImage().toPixelMap()
        var purple = 0
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) {
            val c = pixels[x, y]
            if (c.red in 0.30f..0.55f && c.green < 0.30f && c.blue in 0.35f..0.65f) purple++
        }
        assertTrue("Eggplant should have a visible purple fruit: $purple pixels", purple > 30)
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        canvas.performTouchInput { click(center - Offset(0f, 0.55f * 1.5f * scale)) }
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun carrotPlantingShowsItsOwnIllustration() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Carrot artwork")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:carrots"))
        compose.onNodeWithTag("crop:carrots").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "1,5", "height" to "1,5").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,5")
        compose.onNodeWithTag("action:menu-close").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onAllNodesWithTag("screen:garden-maps").assertCountEquals(0)
        compose.mainClock.advanceTimeBy(500)
        val pixels = compose.onNodeWithTag("workspace:canvas").captureToImage().toPixelMap()
        var orange = 0
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) {
            val c = pixels[x, y]
            if (c.red > 0.85f && c.green in 0.50f..0.65f && c.blue in 0.25f..0.40f) orange++
        }
        assertTrue("Carrot artwork should have a visible orange root: $orange pixels", orange > 30)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun tiltedPlantingHeightHandleEditsPhysicalHeight() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Tilted handle")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-width").performTextInput("0,2")
        compose.onNodeWithTag("field:planting-height").performTextInput("0,2")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        val handle = center - Offset(0f, 48f * compose.density.density)
        canvas.performTouchInput {
            down(handle)
            moveTo(handle - Offset(0f, 0.4f * scale * 0.72f))
            up()
        }
        compose.onNodeWithTag("action:selection-properties").performClick()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:height"))
        val height = compose.onNodeWithTag("field:inspector:height")
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text.replace(',', '.').toDouble()
        assertEquals(1.0, height, 0.001)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun tiltedPlantingRotationHandleUsesGroundAngles() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Tilted rotation")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-width").performTextInput("0,2")
        compose.onNodeWithTag("field:planting-height").performTextInput("0,2")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        val radius = 96f * compose.density.density
        canvas.performTouchInput {
            down(center - Offset(0f, radius))
            moveTo(center + Offset(radius, -radius * 0.72f))
            up()
        }
        compose.onNodeWithTag("action:selection-properties").performClick()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:orientation"))
        val angle = compose.onNodeWithTag("field:inspector:orientation")
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text.replace(',', '.').toDouble()
        assertEquals(-45.0, angle, 0.1)
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun smallPlantingRetainsItsVerticalTouchTargetOnTiltedGround() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Tilted touch target")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-width").performTextInput("0,1")
        compose.onNodeWithTag("field:planting-height").performTextInput("0,1")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:area")
        compose.onNodeWithTag("map:object:area").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        canvas.performTouchInput { click(center - Offset(0f, 20f * compose.density.density)) }
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "fr-rCA-w360dp-h800dp")
    fun rotatedPlantingWidthHandleFollowsTiltedFootprint() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Tilted rotated handle")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,5")
        compose.onNodeWithTag("field:planting-width").performTextInput("3")
        compose.onNodeWithTag("field:planting-height").performTextInput("0,2")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.onNodeWithTag("action:selection-properties").performClick()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:orientation"))
        compose.onNodeWithTag("field:inspector:orientation").performTextClearance()
        compose.onNodeWithTag("field:inspector:orientation").performTextInput("45")
        compose.onNodeWithTag("action:inspector:apply").performClick()
        compose.onNodeWithTag("action:inspector:close").performClick()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.onNodeWithTag("action:menu-close").performClick()
        compose.onNodeWithTag("action:selection-properties").assertIsDisplayed()
        val canvas = compose.onNodeWithTag("workspace:canvas")
        val size = canvas.fetchSemanticsNode().size
        val scale = (size.width - 36f) / 4f
        val center = Offset(18f + 0.5f * scale, size.height - 18f - 0.5f * scale * 0.72f)
        val diagonal = 0.70710678f
        val direction = Offset(diagonal, -diagonal * 0.72f)
        val handle = center + direction * (1.5f * scale)
        canvas.performTouchInput {
            down(handle)
            moveTo(handle + direction * (0.4f * scale))
            up()
        }
        compose.onNodeWithTag("action:selection-properties").performClick()
        compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:width"))
        val width = compose.onNodeWithTag("field:inspector:width")
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text.replace(',', '.').toDouble()
        assertEquals(3.8, width, 0.01)
    }

    @Test
    fun plantingPlacementRequiresBedAndCropAndFinishesAtExactCoordinates() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Planting placement")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:placement-planting")
        compose.onNodeWithTag("action:placement-planting").performClick()
        positionPlacementOnWorkspace()
        scrollToScreenTag("action:placement-bed")
        compose.onNodeWithTag("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:North").performClick()
        compose.onNodeWithTag("action:placement-crop").performClick()
        compose.onNodeWithTag("placement:crop-menu").performScrollToNode(hasTestTag("placement:crop:tomatoes"))
        compose.onNodeWithTag("placement:crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "0,2", "height" to "0,3").forEach { (field, value) ->
            scrollToScreenTag("field:placement-$field")
            compose.onNodeWithTag("field:placement-$field").performTextClearance()
            compose.onNodeWithTag("field:placement-$field").performTextInput(value)
        }
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        compose.onNodeWithTag("message:placement-invalid").assertDoesNotExist()
        compose.onNodeWithTag("action:placement-finish").assertDoesNotExist()
        scrollToScreenTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,5")
    }

    @Test
    fun rowGroupPlacementCreatesMembersTogether() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Group placement")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:placement-group")
        compose.onNodeWithTag("action:placement-group").performClick()
        positionPlacementOnWorkspace()
        scrollToScreenTag("action:placement-bed")
        compose.onNodeWithTag("action:placement-bed").performClick()
        compose.onNodeWithTag("placement:bed:North").performClick()
        compose.onNodeWithTag("action:placement-crop").performClick()
        compose.onNodeWithTag("placement:crop-menu").performScrollToNode(hasTestTag("placement:crop:tomatoes"))
        compose.onNodeWithTag("placement:crop:tomatoes").performClick()
        listOf("x" to "0,5", "y" to "0,5", "width" to "0,2", "height" to "0,2",
            "count" to "2", "in-row" to "0,3").forEach { (field, value) ->
            scrollToScreenTag("field:placement-$field")
            compose.onNodeWithTag("field:placement-$field").performTextClearance()
            compose.onNodeWithTag("field:placement-$field").performTextInput(value)
        }
        scrollToScreenTag("action:placement-finish")
        compose.onNodeWithTag("action:placement-finish").assertIsEnabled().performClick()
        scrollToScreenTag("field:planting-edit:1-x")
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("0,8")
        compose.onNodeWithTag("workspace:undo").performClick()
        compose.onNodeWithTag("field:planting-edit:0-x").assertDoesNotExist()
        compose.onNodeWithTag("field:planting-edit:1-x").assertDoesNotExist()
        compose.onNodeWithTag("workspace:redo").performClick()
        scrollToScreenTag("field:planting-edit:1-x")
        compose.onNodeWithTag("field:planting-edit:1-x").assertTextContains("0,8")
    }

    @Test
    fun switchingMapsDiscardsUnfinishedPlacement() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Placement original")
        scrollToScreenTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        scrollToScreenTag("field:map-name")
        createMap("Placement other")
        scrollToScreenTag("map:item:Placement original")
        compose.onNodeWithTag("map:item:Placement original").performClick()
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        scrollToScreenTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").assertIsDisplayed()
    }

    @Test
    fun backgroundingCancelsUnfinishedPlacement() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Interrupted placement")
        scrollToScreenTag("action:placement-area-rectangle")
        compose.onNodeWithTag("action:placement-area-rectangle").performClick()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithTag("placement:canvas").assertDoesNotExist()
        compose.onNodeWithTag("workspace:empty-invitation").assertIsDisplayed()
    }

    @Test
    fun gardenerRenamesSelectedMapAndKeepsItsVisibleContents() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Kitchen")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("Main")

        scrollToScreenTag("field:map-rename")
        compose.onNodeWithTag("field:map-rename").performTextClearance()
        compose.onNodeWithTag("field:map-rename").performTextInput("Kitchen garden")
        compose.onNodeWithTag("field:map-rename").assertTextContains("Kitchen garden")
        scrollToScreenTag("action:rename-map")
        compose.onNodeWithTag("action:rename-map").assertIsEnabled()
        compose.onNodeWithTag("action:rename-map").performClick()

        compose.onNodeWithTag("map:selected").assertTextContains("Kitchen garden", substring = true)
        compose.onAllNodesWithTag("map:item:Kitchen").assertCountEquals(0)
        scrollToScreenTag("map:item:Kitchen garden")
        compose.onNodeWithTag("map:item:Kitchen garden").assertIsDisplayed()
        scrollToScreenTag("map:selected")
        compose.onNodeWithTag("map:selected").assertTextContains("Kitchen garden", substring = true)
        scrollToScreenTag("map:bed:Main")
        compose.onNodeWithTag("map:bed:Main").assertIsDisplayed()
    }

    @RunWith(AndroidJUnit4::class)
    @Config(qualifiers = "fr-rCA-w700dp-h800dp")
    class GardenMapWideInspectorTest {
        @get:Rule
        val compose = createAndroidComposeRule<MainActivity>()

        @Test
        fun fitKeepsSelectedBedAccessibleBesideTheOpenDisplayPanel() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:fit-map"))
            compose.onNodeWithTag("action:fit-map").performClick()

            val panel = compose.onNodeWithTag("screen:garden-maps").fetchSemanticsNode().boundsInRoot
            val rail = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().boundsInRoot
            val properties = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            assertTrue("Fit must keep selected Bed properties clear of the display panel: $properties vs $panel",
                properties.left >= panel.right)
            assertTrue("Fit must keep selected Bed properties clear of the rail: $properties vs $rail",
                properties.right <= rail.left || properties.bottom <= rail.top || properties.top >= rail.bottom)
            compose.onNodeWithTag("workspace:rail:properties")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("field:inspector:width").assertTextContains("1")
        }

        @Test
        @Config(qualifiers = "fr-rCA-w700dp-h300dp")
        fun fitKeepsGrowingAreaPropertiesClearOfControlsOnAShortDisplay() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:objects")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:object:area"))
            compose.onNodeWithTag("map:object:area").performClick()
            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:fit-map"))
            compose.onNodeWithTag("action:fit-map").performClick()
            val properties = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            listOf("screen:garden-maps", "workspace:rail", "workspace:return", "workspace:recovery").forEach { tag ->
                val obstacle = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                assertTrue("Fit places properties $properties over $tag $obstacle", !properties.overlaps(obstacle))
            }
        }

        @Test
        fun backAndReturnProtectDirtyProperties() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            compose.onNodeWithTag("field:inspector:width").performTextClearance()
            compose.onNodeWithTag("field:inspector:width").performTextInput("2")
            compose.onNodeWithTag("field:inspector:width").assertTextContains("2")
            compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            compose.onNodeWithTag("dialog:draft:stay").performClick()
            compose.onNodeWithTag("field:inspector:width").assertTextContains("2")
            compose.onNodeWithTag("workspace:return").performClick()
            compose.onNodeWithTag("dialog:draft:discard").performClick()
            compose.onNodeWithTag("tab:calendar").assertIsDisplayed()
        }

        @Test
        fun propertyApplyAndCancelRemainReachableWhileFieldsScroll() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            compose.onNodeWithTag("action:inspector:apply").assertIsDisplayed()
            compose.onNodeWithTag("action:inspector:discard").assertIsDisplayed()
            compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("field:inspector:vertex-3-y"))
            compose.onNodeWithTag("action:inspector:apply").assertIsDisplayed()
            compose.onNodeWithTag("action:inspector:discard").assertIsDisplayed()
        }

        @Test
        fun dirtyPropertiesSurviveActivityRecreation() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            compose.onNodeWithTag("field:inspector:width").performTextClearance()
            compose.onNodeWithTag("field:inspector:width").performTextInput("2")

            compose.activityRule.scenario.recreate()

            compose.onNodeWithTag("field:inspector:width").assertTextContains("2")
            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("dialog:inspector-draft").assertIsDisplayed()
        }

        @Test
        fun addedBoundaryVertexSurvivesActivityRecreationAsADraft() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            compose.onNodeWithTag("inspector:panel").performScrollToNode(hasTestTag("action:boundary:add-0"))
            compose.onNodeWithTag("action:boundary:add-0").performClick()
            compose.onNodeWithTag("field:inspector:vertex-4-x").assertExists()
            compose.activityRule.scenario.recreate()
            compose.onNodeWithTag("field:inspector:vertex-4-x").assertExists()
            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("dialog:inspector-draft").assertIsDisplayed()
        }

        @Test
        fun openPropertiesPreventDraggingTheSelectedBed() {
            selectBed()
            val originalAnchor = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            val field = compose.onNodeWithTag("field:inspector:x")
            val original = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
            val canvas = compose.onNodeWithTag("map:geometry-preview")
            val pixels = canvas.fetchSemanticsNode().size
            val size = Size(pixels.width.toFloat(), pixels.height.toFloat())
            val start = GardenMapCanvasViewport(GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0))
                .worldToCanvas(GardenPoint(0.75, 0.75), size)
            canvas.performTouchInput {
                down(start)
                moveBy(Offset(40f, 0f))
                up()
            }
            assertEquals(original, field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
            compose.onNodeWithTag("action:menu-close").performClick()
            val pannedAnchor = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            assertNotEquals(originalAnchor.left, pannedAnchor.left)
        }

        @Test
        fun pinchBehindPropertiesChangesTheViewportWithoutChangingTheBed() {
            selectBed()
            val originalAnchor = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            val field = compose.onNodeWithTag("field:inspector:width")
            val originalWidth = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
            val canvas = compose.onNodeWithTag("map:geometry-preview")
            val size = canvas.fetchSemanticsNode().size
            val center = Offset(size.width * 0.6f, size.height * 0.3f)
            canvas.performTouchInput {
                down(0, center - Offset(30f, 0f))
                down(1, center + Offset(30f, 0f))
                moveTo(0, center - Offset(60f, 0f))
                moveTo(1, center + Offset(60f, 0f))
                up(1)
                up(0)
            }
            assertEquals(originalWidth, field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
            compose.onNodeWithTag("action:menu-close").performClick()
            val zoomedAnchor = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            assertNotEquals(originalAnchor.left, zoomedAnchor.left)
        }

        @Test
        fun switchingMenusProtectsDirtyPropertiesAndDiscardReloadsCommittedValues() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            compose.onNodeWithTag("field:inspector:width").performTextClearance()
            compose.onNodeWithTag("field:inspector:width").performTextInput("2")

            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("dialog:inspector-draft").assertIsDisplayed()
            compose.onNodeWithTag("dialog:draft:stay").performClick()
            compose.onNodeWithTag("field:inspector:width").assertTextContains("2")

            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("dialog:draft:discard").performClick()
            compose.onNodeWithTag("workspace:rail:properties").performClick()
            compose.onNodeWithTag("field:inspector:width").assertTextContains("1")
        }

        @Test
        fun selectedBedUsesOppositeOverlayWithoutResizingTheVisibleCanvas() {
            selectBed()
            compose.onNodeWithTag("inspector:panel").assertDoesNotExist()
            val canvas = compose.onNodeWithTag("map:geometry-preview")
            val originalCanvasBounds = canvas.fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("workspace:rail:properties")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }

            val panel = compose.onNodeWithTag("inspector:panel")
            canvas.assertIsDisplayed()
            panel.assertIsDisplayed()
            compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
            compose.onNodeWithTag("field:inspector:width").assertTextContains("1")
            val canvasBounds = canvas.fetchSemanticsNode().boundsInRoot
            val overlayBounds = compose.onNodeWithTag("screen:garden-maps").fetchSemanticsNode().boundsInRoot
            val railBounds = compose.onNodeWithTag("workspace:rail").fetchSemanticsNode().boundsInRoot
            val returnBounds = compose.onNodeWithTag("workspace:return").fetchSemanticsNode().boundsInRoot
            val density = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
                .resources.displayMetrics.density
            assertEquals(originalCanvasBounds, canvasBounds)
            assertTrue(
                "The menu overlays the left side of the canvas",
                overlayBounds.left >= canvasBounds.left && overlayBounds.left <= canvasBounds.left + 16f * density,
            )
            assertTrue("The menu remains opposite the rail", overlayBounds.right < railBounds.left)
            assertTrue("At least 200dp of canvas remains unobscured", canvasBounds.right - overlayBounds.right >= 200f * density)
            assertTrue("Return remains clear of the panel contents", returnBounds.bottom <= overlayBounds.top)
        }

        @Test
        fun railPropertiesOpensOffscreenBedWithoutRecentering() {
            selectBed()
            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:fit-map"))
            compose.onNodeWithTag("action:fit-map").performClick()
            val canvasBounds = compose.onNodeWithTag("map:geometry-preview").fetchSemanticsNode().boundsInRoot
            val originalButtonBounds = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            assertTrue("The selected Bed starts on screen", originalButtonBounds.left > canvasBounds.left &&
                originalButtonBounds.right < canvasBounds.right)
            val zoom = compose.onNodeWithTag("map:viewport-zoom").fetchSemanticsNode().config[SemanticsProperties.Text]
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:pan-right"))
            val panSteps = (canvasBounds.width / 32f).toInt() + 2
            repeat(panSteps) { compose.onNodeWithTag("action:pan-right").performClick() }
            val offscreenButtonBounds = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            assertEquals(canvasBounds.right, offscreenButtonBounds.right, 1f)

            compose.onNodeWithTag("workspace:rail:properties")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("inspector:panel").assertIsDisplayed()
            compose.onNodeWithText("North", substring = true).assertIsDisplayed()
            compose.onNodeWithTag("field:inspector:width").assertTextContains("1")

            compose.onNodeWithTag("workspace:rail:display")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:pan-left"))
            assertEquals(zoom, compose.onNodeWithTag("map:viewport-zoom").fetchSemanticsNode().config[SemanticsProperties.Text])
            repeat(panSteps) { compose.onNodeWithTag("action:pan-left").performClick() }
            val restoredButtonBounds = compose.onNodeWithTag("action:selection-properties").fetchSemanticsNode().boundsInRoot
            assertEquals(originalButtonBounds.left, restoredButtonBounds.left, 1f)
            assertEquals(originalButtonBounds.top, restoredButtonBounds.top, 1f)
        }

        private fun selectBed() {
            compose.onNodeWithTag("tab:garden-maps").performClick()
            val mapName = "Wide garden ${System.nanoTime()}"
            compose.onNodeWithTag("workspace:rail:plans")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.onNodeWithTag("field:map-name").performTextInput(mapName)
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:create-map"))
            compose.onNodeWithTag("action:create-map").performClick()
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:$mapName"))
            compose.onNodeWithTag("map:item:$mapName").performClick()
            scrollToScreenTag("action:area-rectangle")
            compose.onNodeWithTag("action:area-rectangle").performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithTag("field:bed-name").fetchSemanticsNodes().isNotEmpty() ||
                    compose.onAllNodesWithTag("message:map-geometry-error").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onAllNodesWithTag("message:map-geometry-error").assertCountEquals(0)
            scrollToScreenTag("field:bed-name")
            compose.onNodeWithTag("field:bed-name").performTextInput("North")
            scrollToScreenTag("action:add-bed")
            compose.onNodeWithTag("action:add-bed").performClick()
            scrollToScreenTag("map:object:bed:North")
            compose.onNodeWithTag("map:object:bed:North").performClick()
        }

        private fun scrollToScreenTag(tag: String) {
            val menu = if (tag.startsWith("map:object:")) "objects" else "add"
            compose.onNodeWithTag("workspace:rail:$menu")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            if (tag != "map:geometry-preview" && tag != "action:selection-properties") {
                compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag(tag))
            }
        }
    }

    @Test
    fun gardenerCreatesAndMovesAPlantingGroup() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Group garden")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("Main")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:lettuce"))
        compose.onNodeWithTag("crop:lettuce").performClick()
        for ((field, value) in listOf("x" to "0,2", "y" to "0,2", "count" to "2", "in-row" to "0,2",
            "orientation" to "0", "width" to "0,1", "height" to "0,1")) {
            scrollToScreenTag("field:group-new:$field")
            compose.onNodeWithTag("field:group-new:$field").performTextInput(value)
        }
        scrollToScreenTag("action:group-new:apply")
        compose.onNodeWithTag("action:group-new:apply").performClick()
        scrollToScreenTag("field:group-0:x")
        compose.onNodeWithTag("field:group-0:x").performTextClearance()
        compose.onNodeWithTag("field:group-0:x").performTextInput("0,3")
        scrollToScreenTag("action:group-0:apply")
        compose.onNodeWithTag("action:group-0:apply").performClick()
        scrollToScreenTag("field:planting-edit:0-x")
        compose.onNodeWithTag("field:planting-edit:0-x").assertTextContains("0,3")
        scrollToScreenTag("map:object:group:0")
        compose.onNodeWithTag("map:object:group:0").performClick()
        val description = compose.onNodeWithTag("map:geometry-preview")
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        assertEquals(2, "Empreinte physique sélectionnée".toRegex().findAll(description).count())
        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
        scrollToScreenTag("action:multi-mode")
        compose.onNodeWithTag("action:multi-mode").performClick()
        scrollToScreenTag("map:object:group:0")
        compose.onNodeWithTag("map:object:group:0").performClick()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        val multiDescription = compose.onNodeWithTag("map:geometry-preview")
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        assertEquals(2, "Empreinte physique sélectionnée".toRegex().findAll(multiDescription).count())
    }

    @Test
    fun selectedPlantingAnnouncesItsFootprintWithoutInventingGuidance() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Selected footprint")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("Main")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        listOf("x" to "0,4", "y" to "0,4", "width" to "0,2", "height" to "0,2").forEach { (field, value) ->
            scrollToScreenTag("field:planting-$field")
            compose.onNodeWithTag("field:planting-$field").performTextInput(value)
        }
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()

        compose.onNodeWithTag("map:geometry-preview")
            .assertContentDescriptionContains("Empreinte physique sélectionnée", substring = true)
            .assertContentDescriptionContains("aucun conseil de distance", substring = true)
        compose.onNodeWithTag("inspector:sheet").assertDoesNotExist()
    }

    @Test
    fun gardenerEntersContextualGuidanceWithoutFootprintWarning() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Guidance garden")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("Main")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextInput("0,4")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,4")
        compose.onNodeWithTag("field:planting-width").performTextInput("0,2")
        compose.onNodeWithTag("field:planting-height").performTextInput("0,2")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("field:guidance:0:in-row")
        compose.onNodeWithTag("field:guidance:0:in-row").performTextInput("1")
        compose.onNodeWithTag("field:guidance:0:between-rows").performTextInput("1,5")
        compose.onNodeWithTag("field:guidance:0:method").performTextInput("Tuteur")
        compose.onNodeWithTag("field:guidance:0:source").performTextInput("Source exemple")
        scrollToScreenTag("action:guidance:0:apply")
        compose.onNodeWithTag("action:guidance:0:apply").performClick()
        compose.onNodeWithTag("message:planting-outside").assertDoesNotExist()
        scrollToScreenTag("guidance:0:status")
        compose.onNodeWithTag("guidance:0:status").assertTextContains("personnalis", substring = true)
        scrollToScreenTag("map:guidance-legend")
        compose.onNodeWithTag("map:guidance-legend").assertIsDisplayed()
        scrollToScreenTag("map:object:planting:0")
        compose.onNodeWithTag("map:object:planting:0").performClick()
        compose.onNodeWithTag("map:geometry-preview")
            .assertContentDescriptionContains("Sur le rang : 1 m", substring = true)
            .assertContentDescriptionContains("Entre les rangs : 1,5 m", substring = true)
    }

    @Test
    fun gardenerPlacesCropWithCustomFootprintAndCanSaveDespiteWarning() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Kitchen")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        addBed("North")
        scrollToScreenTag("action:choose-crop")
        compose.onNodeWithTag("action:choose-crop").performClick()
        compose.onNodeWithTag("menu:crops").performScrollToNode(hasTestTag("crop:tomatoes"))
        compose.onNodeWithTag("crop:tomatoes").performClick()
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").assertIsNotEnabled()
        scrollToScreenTag("field:planting-x")
        compose.onNodeWithTag("field:planting-x").performTextInput("0,3")
        compose.onNodeWithTag("field:planting-y").performTextInput("0,3")
        compose.onNodeWithTag("field:planting-width").performTextInput("1")
        compose.onNodeWithTag("field:planting-height").performTextInput("1")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        scrollToScreenTag("message:planting-outside")
        compose.onNodeWithTag("message:planting-outside").assertIsDisplayed()
        compose.onNodeWithTag("map:geometry-preview")
            .assertContentDescriptionContains("l’empreinte physique dépasse la planche", substring = true)
        compose.onAllNodesWithText("Personnalisé / sans source", substring = true).assertCountEquals(2)
        scrollToScreenTag("field:planting-edit:0-width")
        compose.onNodeWithTag("field:planting-edit:0-width").performTextClearance()
        compose.onNodeWithTag("field:planting-edit:0-width").performTextInput("0,05")
        compose.onNodeWithTag("field:planting-edit:0-height").performTextClearance()
        compose.onNodeWithTag("field:planting-edit:0-height").performTextInput("0,05")
        scrollToScreenTag("action:planting-edit:0:apply")
        compose.onNodeWithTag("action:planting-edit:0:apply").performClick()
        compose.onNodeWithTag("message:planting-outside").assertDoesNotExist()
        scrollToScreenTag("field:planting-width")
        compose.onNodeWithTag("field:planting-width").performTextClearance()
        compose.onNodeWithTag("field:planting-width").performTextInput("0,05")
        compose.onNodeWithTag("field:planting-height").performTextClearance()
        compose.onNodeWithTag("field:planting-height").performTextInput("0,05")
        scrollToScreenTag("action:add-planting")
        compose.onNodeWithTag("action:add-planting").performClick()
        compose.onAllNodesWithTag("message:planting-overlap").assertCountEquals(2)
        compose.onNodeWithTag("map:geometry-preview")
            .assertContentDescriptionContains("les empreintes physiques se chevauchent", substring = true)
    }

    @Test
    fun gardenerCreatesSeveralMapsSwitchesBetweenThemAndSetsUnitsIndependently() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        compose.onNodeWithTag("workspace:screen").assertIsDisplayed()

        createMap("Back yard")
        createMap("Greenhouse")
        scrollToScreenTag("map:item:Greenhouse")
        scrollToScreenTag("map:selected")
        compose.onNodeWithText("Carte sélectionnée : Greenhouse").assertIsDisplayed()

        scrollToScreenTag("map:item:Back yard")
        compose.onNodeWithTag("map:item:Back yard").performClick()
        scrollToScreenTag("map:selected")
        compose.onNodeWithText("Carte sélectionnée : Back yard").assertIsDisplayed()
        scrollToScreenTag("map:unit:IMPERIAL")
        compose.onNodeWithTag("map:unit:IMPERIAL").performClick()
        compose.onNodeWithTag("map:unit:IMPERIAL").assertIsNotEnabled()

        scrollToScreenTag("map:item:Greenhouse")
        compose.onNodeWithTag("map:item:Greenhouse").performClick()
        scrollToScreenTag("map:selected")
        compose.onNodeWithText("Carte sélectionnée : Greenhouse").assertIsDisplayed()
        scrollToScreenTag("map:unit:METRIC")
        compose.onNodeWithTag("map:unit:METRIC").assertIsNotEnabled()
        compose.onNodeWithTag("map:unit:IMPERIAL").assertIsEnabled()
    }

    @Test
    fun gardenerShapesGrowingAreaAddsBedsEditsConnectedSegmentAndDisplaysSelectedUnits() {
        compose.onNodeWithTag("tab:garden-maps").performClick()
        createMap("Kitchen plot")
        scrollToScreenTag("action:area-rectangle")
        compose.onNodeWithTag("action:area-rectangle").performClick()
        compose.onNodeWithTag("map:geometry-preview").assertIsDisplayed()
        scrollToScreenTag("field:area:0:length")
        compose.onNodeWithTag("field:area:0:length").assertTextContains("4,00")

        addBed("North")
        addBed("South")
        scrollToScreenTag("action:add-bed-segment:North")
        compose.onNodeWithTag("action:add-bed-segment:North").performClick()
        scrollToScreenTag("field:bed:North:4:length")
        compose.onNodeWithTag("field:bed:North:4:length").assertIsDisplayed()
        scrollToScreenTag("map:geometry-preview")

        compose.onNodeWithTag("screen:garden-maps")
            .performScrollToNode(hasTestTag("field:area:1:length"))
        compose.onNodeWithTag("field:area:1:length").performTextClearance()
        compose.onNodeWithTag("field:area:1:length").performTextInput("3,5")
        compose.onNodeWithTag("action:area:1:apply").performClick()
        scrollToScreenTag("label:area:1")
        compose.onNodeWithText("Segment 2 · 3,50 m", substring = true).assertIsDisplayed()
        scrollToScreenTag("field:area:1:direction")
        compose.onNodeWithTag("field:area:1:direction").performTextClearance()
        compose.onNodeWithTag("field:area:1:direction").performTextInput("85")
        compose.onNodeWithTag("action:area:1:apply").performClick()
        scrollToScreenTag("label:area:1")
        compose.onNodeWithText("Segment 2 · 3,50 m · 85", substring = true).assertIsDisplayed()
        scrollToScreenTag("map:unit:IMPERIAL")
        compose.onNodeWithTag("map:unit:IMPERIAL").performClick()
        scrollToScreenTag("label:area:1")
        compose.onNodeWithText("Segment 2 · 11,48 ft", substring = true).assertIsDisplayed()
        scrollToScreenTag("action:add-area-segment")
        compose.onNodeWithTag("action:add-area-segment").performClick()
        scrollToScreenTag("field:area:4:length")
        compose.onNodeWithTag("field:area:4:length").assertIsDisplayed()
    }

    private fun createMap(name: String) {
        openWorkspaceMenu("plans")
        compose.onNodeWithTag("field:map-name").performTextInput(name)
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("action:create-map"))
        compose.onNodeWithTag("action:create-map").performClick()
        compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag("map:item:$name"))
        compose.onNodeWithTag("map:item:$name").performClick()
        compose.onAllNodesWithTag("map:geometry-preview").assertCountEquals(1)
        openWorkspaceMenu("add")
    }

    private fun positionPlacementOnWorkspace() {
        scrollToScreenTag("field:placement-x")
        val field = compose.onNodeWithTag("field:placement-x")
        val originalX = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        val workspace = compose.onNodeWithTag("workspace:canvas")
        compose.onNodeWithTag("action:menu-close").performClick()
        workspace.performTouchInput { click(Offset(width * 0.5f, height * 0.2f)) }
        scrollToScreenTag("field:placement-x")
        assertNotEquals(originalX, field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        assertEquals(
            workspace.fetchSemanticsNode().boundsInRoot,
            compose.onNodeWithTag("placement:canvas").fetchSemanticsNode().boundsInRoot,
        )
        field.performTextClearance()
        compose.onNodeWithTag("field:placement-y").performTextClearance()
    }

    private fun addBed(name: String) {
        scrollToScreenTag("field:bed-name")
        compose.onNodeWithTag("field:bed-name").performTextInput(name)
        compose.onNodeWithTag("field:bed-name").assertTextContains(name)
        scrollToScreenTag("action:add-bed")
        compose.onNodeWithTag("action:add-bed").assertIsEnabled()
        compose.onNodeWithTag("action:add-bed").performClick()
        compose.onNodeWithTag("field:bed-name").assertTextContains("")
        scrollToScreenTag("map:bed-count")
        compose.onNodeWithTag("map:bed-count").assertIsDisplayed()
        scrollToScreenTag("map:bed:$name")
        compose.onNodeWithTag("map:bed:$name").assertIsDisplayed()
    }

    private fun openWorkspaceMenu(menu: String) {
        compose.onNodeWithTag("workspace:rail:$menu")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithTag("workspace:rail:$menu").assertIsSelected()
    }

    private fun scrollToScreenTag(tag: String) {
        if (tag == "placement:canvas") {
            compose.onNodeWithTag("action:menu-close").performClick()
            return
        }
        val menu = when {
            tag.startsWith("map:item:") || tag == "map:selected" || tag.startsWith("field:map-") ||
                tag == "action:rename-map" ||
                tag.startsWith("action:duplicate-map") || tag.startsWith("action:finish-duplicate-map") ||
                tag.startsWith("action:cancel-duplicate-map") || tag.startsWith("action:redo-duplicate-map") -> "plans"
            tag.startsWith("map:unit:") || tag.startsWith("field:grid-") || tag.startsWith("action:grid-") ||
                tag.startsWith("action:fit-map") || tag.startsWith("action:focus-selection") ||
                tag.startsWith("action:zoom-") || tag.startsWith("action:pan-") || tag == "map:viewport-zoom" -> "display"
            tag.startsWith("map:object:") || tag == "map:objects" || tag == "map:selection" ||
                tag == "action:select-object" || tag == "action:multi-mode" || tag == "multi:count" -> "objects"
            tag == "selection:common-properties" -> "properties"
            else -> "add"
        }
        openWorkspaceMenu(menu)
        if (tag !in setOf("map:geometry-preview", "action:selection-properties", "workspace:undo", "workspace:redo")) {
            compose.onNodeWithTag("screen:garden-maps").performScrollToNode(hasTestTag(tag))
        }
    }
}
