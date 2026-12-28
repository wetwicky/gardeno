package io.github.wetwicky.gardeno

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.GardenBed
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.GardenPolygon
import io.github.wetwicky.gardeno.core.Planting
import io.github.wetwicky.gardeno.core.PlantingGroup
import io.github.wetwicky.gardeno.core.PlantingGuidance
import io.github.wetwicky.gardeno.core.GardenMapUnits
import io.github.wetwicky.gardeno.core.toDisplay
import io.github.wetwicky.gardeno.core.toMeters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class GardenMapCanvasInteractionTest {
    private val size = Size(400f, 220f)
    private val bounds = GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0)

    @Test
    fun gridSnapsAnchorInsteadOfEachMovedObject() {
        val result = snapTranslation(GardenPoint(0.13, 0.27), 0.34, -0.06, 0.25)
        assertEquals(0.37, result.first, 1e-9)
        assertEquals(-0.02, result.second, 1e-9)
    }

    @Test
    fun gridUsesPhysicalCoordinatesRegardlessOfPanZoomAndDisplayUnits() {
        val anchor = GardenPoint(0.13, 0.27)
        val destination = GardenPoint(0.47, 0.21)
        val spacing = GardenMapUnits.IMPERIAL.toMeters(GardenMapUnits.IMPERIAL.toDisplay(0.25))
        for (viewport in listOf(
            GardenMapCanvasViewport(bounds),
            GardenMapCanvasViewport(bounds).zoomBy(3f, Offset(110f, 90f), size).panBy(Offset(19f, -23f)),
        )) {
            val start = viewport.canvasToWorld(viewport.worldToCanvas(anchor, size), size)
            val end = viewport.canvasToWorld(viewport.worldToCanvas(destination, size), size)
            val delta = snapTranslation(start, end.xMeters - start.xMeters, end.yMeters - start.yMeters, spacing)
            assertEquals(0.5, start.xMeters + delta.first, 1e-6)
            assertEquals(0.25, start.yMeters + delta.second, 1e-6)
        }
    }

    @Test
    fun polygonVertexAndEdgeEditsRejectCrossings() {
        val polygon = GardenPolygon(listOf(
            GardenPoint(0.0, 0.0), GardenPoint(4.0, 0.0), GardenPoint(4.0, 4.0),
            GardenPoint(2.0, 5.0), GardenPoint(0.0, 4.0),
        ))
        assertEquals(
            listOf(GardenPoint(0.0, 0.0), GardenPoint(5.0, 0.5), GardenPoint(5.0, 4.5),
                GardenPoint(2.0, 5.0), GardenPoint(0.0, 4.0)),
            polygon.reshape(BoundaryHandle(1, false), 1.0, 0.5).vertices,
        )
        assertEquals(GardenPoint(2.0, 1.0), polygon.reshape(BoundaryHandle(3, true), 0.0, -4.0).vertices[3])
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            polygon.reshape(BoundaryHandle(3, true), 0.0, -7.0)
        }
    }

    @Test
    fun rectangleHandleProducesSameWorldGeometryAtDifferentZooms() {
        val polygon = GardenPolygon.rectangle(2.0, 1.0, 0.5, 0.5)
        for (zoom in listOf(0.5f, 1f, 3f)) {
            val viewport = GardenMapCanvasViewport(bounds, zoom)
            val first = viewport.worldToCanvas(GardenPoint(2.5, 1.0), size)
            val last = viewport.worldToCanvas(GardenPoint(3.0, 1.0), size)
            val start = viewport.canvasToWorld(first, size)
            val end = viewport.canvasToWorld(last, size)
            val result = polygon.reshape(BoundaryHandle(1, false), end.xMeters - start.xMeters, end.yMeters - start.yMeters)
            assertEquals(3.0, result.vertices[1].xMeters, 1e-5)
            assertEquals(3.0, result.vertices[2].xMeters, 1e-5)
            assertEquals(0.5, result.vertices[0].xMeters, 1e-5)
        }
    }

    @Test
    fun rectangleCornerMovesAdjacentEdgesButKeepsOppositeCornerFixed() {
        val rectangle = GardenPolygon.rectangle(2.0, 1.0, 0.5, 0.5)
        val original = rectangle.vertices
        for (index in original.indices) {
            val changed = rectangle.reshape(BoundaryHandle(index, true), 0.25, 0.25).vertices
            val corner = original[index]
            assertEquals(GardenPoint(corner.xMeters + 0.25, corner.yMeters + 0.25), changed[index])
            assertEquals(original[(index + 2) % 4], changed[(index + 2) % 4])
            for (edge in changed.indices) {
                val a = changed[edge]
                val b = changed[(edge + 1) % 4]
                assertTrue(a.xMeters == b.xMeters || a.yMeters == b.yMeters)
            }
        }
    }

    @Test
    fun rotatedPlantingSelectionAndGuidanceBoundsFollowItsOrientation() {
        val planting = Planting(
            UUID.randomUUID(), UUID.randomUUID(), CropId("tomatoes"), GardenPoint(2.0, 1.5),
            2.0, 1.0, PlantingGuidance(4.0, null), orientationDegrees = 90.0,
        )
        val map = GardenMap(UUID.randomUUID(), "Rotated", plantings = listOf(planting))
        val selection = GardenMapObjectReference(GardenMapObjectKind.PLANTING, planting.id)
        val footprint = requireNotNull(map.boundsForSelection(selection))
        assertEquals(1.5, footprint.minX, 1e-9)
        assertEquals(2.5, footprint.maxX, 1e-9)
        assertEquals(0.5, footprint.minY, 1e-9)
        assertEquals(2.5, footprint.maxY, 1e-9)
        val guidance = requireNotNull(map.canvasBounds())
        assertEquals(-0.5, guidance.minY, 1e-9)
        assertEquals(3.5, guidance.maxY, 1e-9)
        val viewport = GardenMapCanvasViewport(bounds)
        val inside = viewport.worldToCanvas(GardenPoint(2.0, 2.4), size)
        val outside = viewport.worldToCanvas(GardenPoint(2.9, 1.5), size)
        assertTrue(selection in viewport.hitTest(map, inside, size))
        assertTrue(selection !in viewport.hitTest(map, outside, size))
    }

    @Test
    fun worldAndCanvasCoordinatesRoundTripAfterPanAndZoom() {
        val mapPoint = GardenPoint(1.25, 0.75)
        val viewport = GardenMapCanvasViewport(bounds)
            .zoomBy(2f, Offset(110f, 92f), size)
            .panBy(Offset(17f, -9f))

        val screenPoint = viewport.worldToCanvas(mapPoint, size)
        val recoveredPoint = viewport.canvasToWorld(screenPoint, size)

        assertEquals(mapPoint.xMeters, recoveredPoint.xMeters, 1e-9)
        assertEquals(mapPoint.yMeters, recoveredPoint.yMeters, 1e-9)
    }

    @Test
    fun zoomKeepsItsAnchorAndFitRestoresTheWholeMap() {
        val anchor = Offset(125f, 81f)
        val viewport = GardenMapCanvasViewport(bounds)
        val worldAtAnchor = viewport.canvasToWorld(anchor, size)

        val zoomed = viewport.zoomBy(2f, anchor, size)

        assertEquals(anchor.x, zoomed.worldToCanvas(worldAtAnchor, size).x, 1e-4f)
        assertEquals(anchor.y, zoomed.worldToCanvas(worldAtAnchor, size).y, 1e-4f)
        val fitted = zoomed.fit(bounds)
        assertEquals(1f, fitted.zoom)
        assertEquals(0f, fitted.panX)
        assertEquals(0f, fitted.panY)
    }

    @Test
    fun focusedSelectionIsCenteredWithoutChangingGardenGeometry() {
        val map = overlappingGarden()
        val selectionBounds = map.boundsForSelection(
            GardenMapObjectReference(GardenMapObjectKind.BED, requireNotNull(map.beds.firstOrNull()).id),
        )!!
        val focused = GardenMapCanvasViewport(bounds).focus(selectionBounds, size)

        val center = focused.worldToCanvas(selectionBounds.center, size)

        assertEquals(size.width / 2, center.x, 1e-4f)
        assertEquals(size.height / 2, center.y, 1e-4f)
        assertEquals(GardenPolygon.rectangle(4.0, 3.0), map.growingArea)
    }

    @Test
    fun overlappingTapPrefersPlantingAndOffersItsGroupAndContainers() {
        val map = overlappingGarden()
        val planting = requireNotNull(map.plantings.firstOrNull())
        val point = GardenMapCanvasViewport(bounds).worldToCanvas(planting.center, size)

        val hits = GardenMapCanvasViewport(bounds).hitTest(map, point, size)

        assertEquals(
            listOf(
                GardenMapObjectKind.PLANTING,
                GardenMapObjectKind.PLANTING_GROUP,
                GardenMapObjectKind.BED,
                GardenMapObjectKind.GROWING_AREA,
            ),
            hits.map { it.kind },
        )
    }

    private fun overlappingGarden(): GardenMap {
        val mapId = UUID.randomUUID()
        val bedId = UUID.randomUUID()
        val plantingId = UUID.randomUUID()
        val groupId = UUID.randomUUID()
        val planting = Planting(
            plantingId,
            bedId,
            CropId("tomatoes"),
            GardenPoint(0.5, 0.5),
            0.1,
            0.1,
            PlantingGuidance(inRowMeters = 0.5, betweenRowsMeters = null),
        )
        val group = PlantingGroup(
            groupId,
            bedId,
            planting.cropId,
            GardenPoint(0.5, 0.5),
            1,
            1,
            0.3,
            null,
            0.0,
            0.1,
            0.1,
            listOf(plantingId),
        )
        return GardenMap(
            id = mapId,
            name = "Overlap",
            growingArea = GardenPolygon.rectangle(4.0, 3.0),
            beds = listOf(GardenBed(bedId, "North", GardenPolygon.rectangle(1.0, 1.0, 0.25, 0.25))),
            plantings = listOf(planting),
            plantingGroups = listOf(group),
        ).also { map ->
            assertTrue(map.selectableObjects().map { it.kind }.containsAll(GardenMapObjectKind.entries))
        }
    }
}
