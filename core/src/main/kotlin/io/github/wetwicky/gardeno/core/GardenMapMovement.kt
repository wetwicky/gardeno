package io.github.wetwicky.gardeno.core

import java.util.UUID

sealed interface GardenMapMoveTarget {
    data object GrowingArea : GardenMapMoveTarget
    data class Bed(val id: UUID) : GardenMapMoveTarget
    data class Group(val id: UUID) : GardenMapMoveTarget
    data class Planting(val id: UUID) : GardenMapMoveTarget
}

/** Builds a same-map transfer preview; commit through applyMapEdit after validation. */
fun GardenMap.transferToBed(target: GardenMapMoveTarget, bedId: UUID, destination: GardenPoint): GardenMap {
    require(beds.any { it.id == bedId })
    val origin = when (target) {
        is GardenMapMoveTarget.Planting -> {
            val planting = plantings.first { it.id == target.id }
            require(planting.bedId != bedId && plantingGroups.none { target.id in it.memberIds })
            planting.center
        }
        is GardenMapMoveTarget.Group -> {
            val group = plantingGroups.first { it.id == target.id }
            require(group.bedId != bedId)
            group.origin
        }
        else -> throw IllegalArgumentException("Only a Planting or Group can be transferred.")
    }
    val moved = translate(target, destination.xMeters - origin.xMeters, destination.yMeters - origin.yMeters)
    val members = when (target) {
        is GardenMapMoveTarget.Planting -> setOf(target.id)
        is GardenMapMoveTarget.Group -> plantingGroups.first { it.id == target.id }.memberIds.toSet()
        else -> emptySet()
    }
    return moved.copy(
        plantings = moved.plantings.map { if (it.id in members) it.copy(bedId = bedId) else it },
        plantingGroups = moved.plantingGroups.map {
            if (target is GardenMapMoveTarget.Group && it.id == target.id) it.copy(bedId = bedId) else it
        },
    )
}

/** Returns a preview; commit it through GardenMapsService.applyMapEdit. */
fun GardenMap.translate(target: GardenMapMoveTarget, dx: Double, dy: Double): GardenMap =
    translate(setOf(target), dx, dy)

fun GardenMap.translate(targets: Set<GardenMapMoveTarget>, dx: Double, dy: Double): GardenMap {
    require(dx.isFinite() && dy.isFinite())
    fun GardenPoint.moved() = GardenPoint(xMeters + dx, yMeters + dy)
    fun GardenPolygon.moved() = GardenPolygon(vertices.map { it.moved() })

    targets.forEach { target ->
        when (target) {
            GardenMapMoveTarget.GrowingArea -> requireNotNull(growingArea)
            is GardenMapMoveTarget.Bed -> require(beds.any { it.id == target.id })
            is GardenMapMoveTarget.Group -> require(plantingGroups.any { it.id == target.id })
            is GardenMapMoveTarget.Planting -> require(plantings.any { it.id == target.id })
        }
    }
    val areaSelected = GardenMapMoveTarget.GrowingArea in targets
    val bedIds = if (areaSelected) beds.map { it.id }.toSet()
        else targets.filterIsInstance<GardenMapMoveTarget.Bed>().map { it.id }.toSet()
    val groupIds = plantingGroups.filter {
        it.bedId in bedIds || GardenMapMoveTarget.Group(it.id) in targets
    }.map { it.id }.toSet()
    val memberIds = plantingGroups.filter { it.id in groupIds }.flatMap { it.memberIds }.toSet()
    return copy(
        growingArea = if (areaSelected) growingArea?.moved() else growingArea,
        beds = beds.map { if (it.id in bedIds) it.copy(polygon = it.polygon.moved()) else it },
        plantingGroups = plantingGroups.map { if (it.id in groupIds) it.copy(origin = it.origin.moved()) else it },
        plantings = plantings.map {
            if (it.bedId in bedIds || it.id in memberIds || GardenMapMoveTarget.Planting(it.id) in targets) {
                it.copy(center = it.center.moved())
            } else it
        },
    )
}
