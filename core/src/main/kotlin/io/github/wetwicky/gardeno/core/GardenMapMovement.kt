package io.github.wetwicky.gardeno.core

import java.util.UUID

sealed interface GardenMapMoveTarget {
    data object GrowingArea : GardenMapMoveTarget
    data class Bed(val id: UUID) : GardenMapMoveTarget
    data class Group(val id: UUID) : GardenMapMoveTarget
    data class Planting(val id: UUID) : GardenMapMoveTarget
}

/** Returns a preview; commit it through GardenMapsService.applyMapEdit. */
fun GardenMap.translate(target: GardenMapMoveTarget, dx: Double, dy: Double): GardenMap {
    require(dx.isFinite() && dy.isFinite())
    fun GardenPoint.moved() = GardenPoint(xMeters + dx, yMeters + dy)
    fun GardenPolygon.moved() = GardenPolygon(vertices.map { it.moved() })

    val bedIds = when (target) {
        GardenMapMoveTarget.GrowingArea -> beds.map { it.id }.toSet()
        is GardenMapMoveTarget.Bed -> setOf(beds.first { it.id == target.id }.id)
        else -> emptySet()
    }
    val groupIds = when (target) {
        GardenMapMoveTarget.GrowingArea, is GardenMapMoveTarget.Bed ->
            plantingGroups.filter { it.bedId in bedIds }.map { it.id }.toSet()
        is GardenMapMoveTarget.Group -> setOf(plantingGroups.first { it.id == target.id }.id)
        is GardenMapMoveTarget.Planting -> emptySet()
    }
    val memberIds = plantingGroups.filter { it.id in groupIds }.flatMap { it.memberIds }.toSet()
    if (target is GardenMapMoveTarget.Planting) require(plantings.any { it.id == target.id })
    if (target == GardenMapMoveTarget.GrowingArea) requireNotNull(growingArea)
    return copy(
        growingArea = if (target == GardenMapMoveTarget.GrowingArea) growingArea?.moved() else growingArea,
        beds = beds.map { if (it.id in bedIds) it.copy(polygon = it.polygon.moved()) else it },
        plantingGroups = plantingGroups.map { if (it.id in groupIds) it.copy(origin = it.origin.moved()) else it },
        plantings = plantings.map {
            if (it.bedId in bedIds || it.id in memberIds || (target is GardenMapMoveTarget.Planting && it.id == target.id)) {
                it.copy(center = it.center.moved())
            } else it
        },
    )
}
