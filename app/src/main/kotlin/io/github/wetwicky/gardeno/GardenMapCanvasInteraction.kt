package io.github.wetwicky.gardeno

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenMapMoveTarget
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.GardenPolygon
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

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
        val nextZoom = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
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
        val focusHeight = (bounds.height * baseScale).toFloat().coerceAtLeast(1f)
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
            worldBounds.minY + (size.height - MAP_PADDING_PX - base.y) / scale,
        )
    }

    fun pixelsPerMeter(size: Size) = fitScale(size) * zoom

    private fun worldToBase(point: GardenPoint, size: Size): Offset {
        val scale = fitScale(size)
        return Offset(
            MAP_PADDING_PX + ((point.xMeters - worldBounds.minX) * scale).toFloat(),
            size.height - MAP_PADDING_PX - ((point.yMeters - worldBounds.minY) * scale).toFloat(),
        )
    }

    private fun fitScale(size: Size): Float = min(
        (size.width - MAP_PADDING_PX * 2) / worldBounds.width.toFloat(),
        (size.height - MAP_PADDING_PX * 2) / worldBounds.height.toFloat(),
    )

    companion object {
        const val MIN_ZOOM = 0.5f
        const val MAX_ZOOM = 8f
        const val MAP_PADDING_PX = 18f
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
    val tolerance = GardenMapCanvasViewport.MINIMUM_PLANTING_HIT_TARGET_DP * density / 2 / pixelsPerMeter(size)
    val hitPlantings = map.plantings.asReversed().filter { planting ->
        abs(point.xMeters - planting.center.xMeters) <= max(planting.widthMeters / 2, tolerance.toDouble()) &&
            abs(point.yMeters - planting.center.yMeters) <= max(planting.heightMeters / 2, tolerance.toDouble())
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
            GardenMapWorldBounds(
                it.center.xMeters - it.widthMeters / 2,
                it.center.yMeters - it.heightMeters / 2,
                it.center.xMeters + it.widthMeters / 2,
                it.center.yMeters + it.heightMeters / 2,
            )
        }
        GardenMapObjectKind.PLANTING_GROUP -> {
            val group = plantingGroups.firstOrNull { it.id == selection.id } ?: return null
            GardenMapWorldBounds.of(plantings.filter { it.id in group.memberIds }.flatMap { planting ->
                listOf(
                    GardenPoint(planting.center.xMeters - planting.widthMeters / 2, planting.center.yMeters - planting.heightMeters / 2),
                    GardenPoint(planting.center.xMeters + planting.widthMeters / 2, planting.center.yMeters + planting.heightMeters / 2),
                )
            })
        }
    }

internal fun GardenMap.canvasBounds(): GardenMapWorldBounds? {
    val guidanceCorners = plantings.flatMap { planting ->
        val guidance = planting.guidance
        val angle = Math.toRadians(plantingGroups.firstOrNull { planting.id in it.memberIds }?.orientationDegrees ?: 0.0)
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
        plantings.flatMap {
            listOf(
                GardenPoint(it.center.xMeters - it.widthMeters / 2, it.center.yMeters - it.heightMeters / 2),
                GardenPoint(it.center.xMeters + it.widthMeters / 2, it.center.yMeters + it.heightMeters / 2),
            )
        } + guidanceCorners
    return GardenMapWorldBounds.of(points)
}

private val GardenMapObjectKind.specificity: Int
    get() = when (this) {
        GardenMapObjectKind.GROWING_AREA -> 1
        GardenMapObjectKind.BED -> 2
        GardenMapObjectKind.PLANTING_GROUP -> 3
        GardenMapObjectKind.PLANTING -> 4
    }
