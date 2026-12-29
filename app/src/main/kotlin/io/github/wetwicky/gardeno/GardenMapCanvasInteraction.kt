package io.github.wetwicky.gardeno

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenMapMoveTarget
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.GardenPolygon
import io.github.wetwicky.gardeno.core.canopyCorners
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

internal fun snapTranslation(anchor: GardenPoint, dx: Double, dy: Double, spacing: Double): Pair<Double, Double> {
    require(spacing.isFinite() && spacing > 0.0)
    fun snap(value: Double): Double {
        val ratio = value / spacing
        if (!ratio.isFinite()) return value
        return (round(ratio) * spacing).takeIf(Double::isFinite) ?: value
    }
    return (snap(anchor.xMeters + dx) - anchor.xMeters) to (snap(anchor.yMeters + dy) - anchor.yMeters)
}

internal enum class GardenMapObjectKind { GROWING_AREA, BED, PLANTING_GROUP, PLANTING }

internal data class GardenMapObjectReference(
    val kind: GardenMapObjectKind,
    val id: UUID,
) {
    val key: String get() = "${kind.name}:$id"
}

internal fun GardenMapObjectReference.moveTarget(): GardenMapMoveTarget = when (kind) {
    GardenMapObjectKind.GROWING_AREA -> GardenMapMoveTarget.GrowingArea
    GardenMapObjectKind.BED -> GardenMapMoveTarget.Bed(id)
    GardenMapObjectKind.PLANTING_GROUP -> GardenMapMoveTarget.Group(id)
    GardenMapObjectKind.PLANTING -> GardenMapMoveTarget.Planting(id)
}

internal fun GardenMap.boundary(selection: GardenMapObjectReference): GardenPolygon? = when (selection.kind) {
    GardenMapObjectKind.GROWING_AREA -> growingArea
    GardenMapObjectKind.BED -> beds.firstOrNull { it.id == selection.id }?.polygon
    else -> null
}

internal fun GardenMap.withBoundary(selection: GardenMapObjectReference, polygon: GardenPolygon): GardenMap =
    when (selection.kind) {
        GardenMapObjectKind.GROWING_AREA -> copy(growingArea = polygon)
        GardenMapObjectKind.BED -> copy(beds = beds.map { if (it.id == selection.id) it.copy(polygon = polygon) else it })
        else -> error("Not a boundary")
    }

internal data class BoundaryHandle(val index: Int, val vertex: Boolean)

internal fun GardenPolygon.handles(): List<Pair<BoundaryHandle, GardenPoint>> = buildList {
    vertices.forEachIndexed { index, point -> add(BoundaryHandle(index, true) to point) }
    edges.forEachIndexed { index, edge ->
        add(BoundaryHandle(index, false) to GardenPoint(
            (edge.start.xMeters + edge.end.xMeters) / 2,
            (edge.start.yMeters + edge.end.yMeters) / 2,
        ))
    }
}

internal fun GardenPolygon.reshapeVertices(handle: BoundaryHandle, dx: Double, dy: Double): List<GardenPoint> {
    val bounds = GardenMapWorldBounds.of(this)
    val rectangle = vertices.size == 4 && vertices.all {
        it.xMeters in listOf(bounds.minX, bounds.maxX) && it.yMeters in listOf(bounds.minY, bounds.maxY)
    }
    val indices = if (handle.vertex) setOf(handle.index) else setOf(handle.index, (handle.index + 1) % vertices.size)
    return if (rectangle) {
        val selected = indices.map(vertices::get)
        vertices.map { point ->
            val x = if (selected.all { it.xMeters == selected.first().xMeters } &&
                point.xMeters == selected.first().xMeters) point.xMeters + dx else point.xMeters
            val y = if (selected.all { it.yMeters == selected.first().yMeters } &&
                point.yMeters == selected.first().yMeters) point.yMeters + dy else point.yMeters
            GardenPoint(x, y)
        }
    } else vertices.mapIndexed { index, point ->
        if (index in indices) GardenPoint(point.xMeters + dx, point.yMeters + dy) else point
    }
}

internal fun GardenPolygon.reshape(handle: BoundaryHandle, dx: Double, dy: Double): GardenPolygon {
    val changed = reshapeVertices(handle, dx, dy)
    val rectangle = vertices.size == 4 && vertices.all {
            it.xMeters in listOf(vertices.minOf { p -> p.xMeters }, vertices.maxOf { p -> p.xMeters }) &&
                it.yMeters in listOf(vertices.minOf { p -> p.yMeters }, vertices.maxOf { p -> p.yMeters })
        }
    if (rectangle) {
        vertices.indices.forEach { index ->
            val next = (index + 1) % vertices.size
            val oldX = vertices[next].xMeters - vertices[index].xMeters
            val oldY = vertices[next].yMeters - vertices[index].yMeters
            val newX = changed[next].xMeters - changed[index].xMeters
            val newY = changed[next].yMeters - changed[index].yMeters
            require(oldX * newX + oldY * newY > 0.0)
        }
    } else if (!handle.vertex) return moveEdge(handle.index, dx, dy)
    return GardenPolygon(changed)
}

data class GardenMapWorldBounds(
    val minX: Double,
    val minY: Double,
    val maxX: Double,
    val maxY: Double,
) {
    val width: Double get() = (maxX - minX).coerceAtLeast(0.01)
    val height: Double get() = (maxY - minY).coerceAtLeast(0.01)
    val center: GardenPoint get() = GardenPoint((minX + maxX) / 2, (minY + maxY) / 2)

    fun contains(point: GardenPoint) =
        point.xMeters in minX..maxX && point.yMeters in minY..maxY

    companion object {
        fun of(points: List<GardenPoint>): GardenMapWorldBounds? {
            if (points.isEmpty()) return null
            return GardenMapWorldBounds(
                points.minOf { it.xMeters },
                points.minOf { it.yMeters },
                points.maxOf { it.xMeters },
                points.maxOf { it.yMeters },
            )
        }

        fun of(polygon: GardenPolygon) = requireNotNull(of(polygon.vertices))
    }
}

data class GardenMapCanvasViewport(
    val worldBounds: GardenMapWorldBounds,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
) {
    fun panBy(delta: Offset) = copy(panX = panX + delta.x, panY = panY + delta.y)

    fun zoomBy(factor: Float, anchor: Offset, size: Size): GardenMapCanvasViewport {
        val nextZoom = (zoom * factor).coerceIn(min(MIN_ZOOM, zoom), MAX_ZOOM)
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseAtAnchor = Offset(
            (anchor.x - center.x - panX) / zoom + center.x,
            (anchor.y - center.y - panY) / zoom + center.y,
        )
        return copy(
            zoom = nextZoom,
            panX = anchor.x - center.x - (baseAtAnchor.x - center.x) * nextZoom,
            panY = anchor.y - center.y - (baseAtAnchor.y - center.y) * nextZoom,
        )
    }

    fun fit(bounds: GardenMapWorldBounds) = GardenMapCanvasViewport(bounds)

    fun focus(bounds: GardenMapWorldBounds, size: Size): GardenMapCanvasViewport {
        val baseScale = fitScale(size)
        val margin = MAP_PADDING_PX * 2
        val focusWidth = (bounds.width * baseScale).toFloat().coerceAtLeast(1f)
        val focusHeight = (bounds.height * baseScale * GROUND_DEPTH_SCALE).toFloat().coerceAtLeast(1f)
        val nextZoom = min(
            (size.width - margin) / focusWidth,
            (size.height - margin) / focusHeight,
        ).coerceIn(1f, MAX_ZOOM)
        val baseCenter = worldToBase(bounds.center, size)
        val center = Offset(size.width / 2f, size.height / 2f)
        return copy(
            zoom = nextZoom,
            panX = (center.x - baseCenter.x) * nextZoom,
            panY = (center.y - baseCenter.y) * nextZoom,
        )
    }

    fun worldToCanvas(point: GardenPoint, size: Size): Offset {
        val base = worldToBase(point, size)
        val center = Offset(size.width / 2f, size.height / 2f)
        return Offset(
            center.x + (base.x - center.x) * zoom + panX,
            center.y + (base.y - center.y) * zoom + panY,
        )
    }

    fun canvasToWorld(point: Offset, size: Size): GardenPoint {
        val center = Offset(size.width / 2f, size.height / 2f)
        val base = Offset(
            (point.x - center.x - panX) / zoom + center.x,
            (point.y - center.y - panY) / zoom + center.y,
        )
        val scale = fitScale(size)
        return GardenPoint(
            worldBounds.minX + (base.x - MAP_PADDING_PX) / scale,
            worldBounds.minY + (size.height - MAP_PADDING_PX - base.y) / (scale * GROUND_DEPTH_SCALE),
        )
    }

    fun pixelsPerMeter(size: Size) = fitScale(size) * zoom

    private fun worldToBase(point: GardenPoint, size: Size): Offset {
        val scale = fitScale(size)
        return Offset(
            MAP_PADDING_PX + ((point.xMeters - worldBounds.minX) * scale).toFloat(),
            size.height - MAP_PADDING_PX - ((point.yMeters - worldBounds.minY) * scale * GROUND_DEPTH_SCALE).toFloat(),
        )
    }

    private fun fitScale(size: Size): Float = min(
        (size.width - MAP_PADDING_PX * 2) / worldBounds.width.toFloat(),
        (size.height - MAP_PADDING_PX * 2) / (worldBounds.height.toFloat() * GROUND_DEPTH_SCALE),
    )

    companion object {
        const val MIN_ZOOM = 0.01f
        const val MAX_ZOOM = 8f
        const val MAP_PADDING_PX = 18f
        const val GROUND_DEPTH_SCALE = 0.72f
        const val MINIMUM_PLANTING_HIT_TARGET_DP = 48f
    }
}

internal fun GardenMapCanvasViewport.hitTest(
    map: GardenMap,
    canvasPoint: Offset,
    size: Size,
    density: Float = 1f,
): List<GardenMapObjectReference> {
    val point = canvasToWorld(canvasPoint, size)
    val targetRadius = GardenMapCanvasViewport.MINIMUM_PLANTING_HIT_TARGET_DP * density / 2
    val tolerance = targetRadius / pixelsPerMeter(size)
    val depthOrder = map.plantings.inGroundDepthOrder().asReversed()
    val artHits = depthOrder.filter { it.artworkContains(canvasPoint, this, size, density) }
    val artHitIds = artHits.mapTo(mutableSetOf()) { it.id }
    val hitPlantings = artHits + depthOrder.filter { planting ->
        val angle = Math.toRadians(planting.orientationDegrees)
        val x = point.xMeters - planting.center.xMeters
        val y = point.yMeters - planting.center.yMeters
        val physicalHit = abs(x * cos(angle) + y * sin(angle)) <= max(planting.widthMeters / 2, tolerance.toDouble()) &&
            abs(-x * sin(angle) + y * cos(angle)) <= max(planting.heightMeters / 2, tolerance.toDouble())
        val screenDelta = canvasPoint - worldToCanvas(planting.center, size)
        planting.id !in artHitIds &&
            (physicalHit || (abs(screenDelta.x) <= targetRadius && abs(screenDelta.y) <= targetRadius))
    }
    val hits = buildList {
        hitPlantings.forEach { planting ->
            add(GardenMapObjectReference(GardenMapObjectKind.PLANTING, planting.id))
            map.plantingGroups.filter { planting.id in it.memberIds }.forEach { group ->
                add(GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, group.id))
            }
        }
        map.plantingGroups.filter { group ->
            map.boundsForSelection(GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, group.id))
                ?.contains(point) == true
        }.forEach {
            add(GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, it.id))
        }
        map.beds.asReversed().filter { it.polygon.contains(point) }.forEach {
            add(GardenMapObjectReference(GardenMapObjectKind.BED, it.id))
        }
        map.growingArea?.takeIf { it.contains(point) }?.let {
            add(GardenMapObjectReference(GardenMapObjectKind.GROWING_AREA, map.id))
        }
    }
    return hits.distinctBy { it.key }.sortedByDescending { it.kind.specificity }
}

internal fun GardenMap.selectableObjects(): List<GardenMapObjectReference> = buildList {
    growingArea?.let { add(GardenMapObjectReference(GardenMapObjectKind.GROWING_AREA, id)) }
    beds.forEach { add(GardenMapObjectReference(GardenMapObjectKind.BED, it.id)) }
    plantingGroups.forEach { add(GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, it.id)) }
    plantings.forEach { add(GardenMapObjectReference(GardenMapObjectKind.PLANTING, it.id)) }
}

internal fun GardenMap.boundsForSelection(selection: GardenMapObjectReference): GardenMapWorldBounds? =
    when (selection.kind) {
        GardenMapObjectKind.GROWING_AREA -> growingArea?.let(GardenMapWorldBounds::of)
        GardenMapObjectKind.BED -> beds.firstOrNull { it.id == selection.id }?.polygon?.let(GardenMapWorldBounds::of)
        GardenMapObjectKind.PLANTING -> plantings.firstOrNull { it.id == selection.id }?.let {
            GardenMapWorldBounds.of(it.canopyCorners())
        }
        GardenMapObjectKind.PLANTING_GROUP -> {
            val group = plantingGroups.firstOrNull { it.id == selection.id } ?: return null
            GardenMapWorldBounds.of(plantings.filter { it.id in group.memberIds }.flatMap { it.canopyCorners() })
        }
    }

internal fun GardenMap.canvasBounds(): GardenMapWorldBounds? {
    val guidanceCorners = plantings.flatMap { planting ->
        val guidance = planting.guidance
        val angle = Math.toRadians(planting.orientationDegrees + planting.guidanceOffsetDegrees)
        val inRow = (guidance?.inRowMeters ?: 0.0) / 2
        val betweenRows = (guidance?.betweenRowsMeters ?: 0.0) / 2
        val halfX = abs(inRow * cos(angle)) + abs(betweenRows * sin(angle))
        val halfY = abs(inRow * sin(angle)) + abs(betweenRows * cos(angle))
        listOf(
            GardenPoint(planting.center.xMeters - halfX, planting.center.yMeters - halfY),
            GardenPoint(planting.center.xMeters + halfX, planting.center.yMeters + halfY),
        )
    }
    val points = listOfNotNull(growingArea).flatMap { it.vertices } +
        beds.flatMap { it.polygon.vertices } +
        plantings.flatMap { it.canopyCorners() } + guidanceCorners
    return GardenMapWorldBounds.of(points)
}

internal fun GardenMap.illustratedFitBounds(): GardenMapWorldBounds? {
    val ground = canvasBounds() ?: return null
    val art = plantings.flatMap { planting ->
        val width = max(planting.widthMeters, planting.heightMeters)
        listOf(
            GardenPoint(planting.center.xMeters - width / 2, planting.center.yMeters - width * 0.15 / GardenMapCanvasViewport.GROUND_DEPTH_SCALE),
            GardenPoint(planting.center.xMeters + width / 2, planting.center.yMeters + width / GardenMapCanvasViewport.GROUND_DEPTH_SCALE),
        )
    }
    return GardenMapWorldBounds.of(
        art + GardenPoint(ground.minX, ground.minY) + GardenPoint(ground.maxX, ground.maxY),
    )
}

private val GardenMapObjectKind.specificity: Int
    get() = when (this) {
        GardenMapObjectKind.GROWING_AREA -> 1
        GardenMapObjectKind.BED -> 2
        GardenMapObjectKind.PLANTING_GROUP -> 3
        GardenMapObjectKind.PLANTING -> 4
    }
