package io.github.wetwicky.gardeno.core

import java.util.UUID

data class GardenMapDeletionSelection(
    val growingArea: Boolean,
    val bedIds: Set<UUID>,
    val groupIds: Set<UUID>,
    val plantingIds: Set<UUID>,
)

/** Resolves the complete affected graph, including descendants of selected containers. */
fun GardenMap.deletionSelection(targets: Set<GardenMapMoveTarget>): GardenMapDeletionSelection {
    require(targets.isNotEmpty())
    targets.forEach {
        when (it) {
            GardenMapMoveTarget.GrowingArea -> requireNotNull(growingArea)
            is GardenMapMoveTarget.Bed -> require(beds.any { bed -> bed.id == it.id })
            is GardenMapMoveTarget.Group -> require(plantingGroups.any { group -> group.id == it.id })
            is GardenMapMoveTarget.Planting -> require(plantings.any { planting -> planting.id == it.id })
        }
    }
    val area = GardenMapMoveTarget.GrowingArea in targets
    val bedIds = beds.filter { area || GardenMapMoveTarget.Bed(it.id) in targets }.map { it.id }.toSet()
    val groups = plantingGroups.filter { it.bedId in bedIds || GardenMapMoveTarget.Group(it.id) in targets }
    val groupIds = groups.map { it.id }.toSet()
    val memberIds = groups.flatMap { it.memberIds }.toSet()
    val plantingIds = plantings.filter {
        it.bedId in bedIds || it.id in memberIds || GardenMapMoveTarget.Planting(it.id) in targets
    }.map { it.id }.toSet()
    return GardenMapDeletionSelection(area, bedIds, groupIds, plantingIds)
}

/** Returns a deletion edit for submission through GardenMapsService.applyMapEdit. */
fun GardenMap.deleteSelection(targets: Set<GardenMapMoveTarget>): GardenMap {
    val affected = deletionSelection(targets)
    return copy(
        growingArea = if (affected.growingArea) null else growingArea,
        beds = beds.filterNot { it.id in affected.bedIds },
        plantings = plantings.filterNot { it.id in affected.plantingIds },
        plantingGroups = plantingGroups.filterNot { it.id in affected.groupIds }.map { group ->
            val remaining = group.memberIds.zip(group.memberPositions).filterNot { it.first in affected.plantingIds }
            group.copy(memberIds = remaining.map { it.first }, memberPositions = remaining.map { it.second })
        },
    )
}
