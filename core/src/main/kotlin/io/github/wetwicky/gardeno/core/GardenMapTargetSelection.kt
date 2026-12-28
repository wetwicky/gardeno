package io.github.wetwicky.gardeno.core

import java.util.UUID

internal data class GardenMapTargetSelection(
    val growingArea: Boolean,
    val bedIds: Set<UUID>,
    val groupIds: Set<UUID>,
    val plantingIds: Set<UUID>,
)

internal fun GardenMap.resolveTargets(targets: Set<GardenMapMoveTarget>): GardenMapTargetSelection {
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
    return GardenMapTargetSelection(area, bedIds, groupIds, plantingIds)
}
