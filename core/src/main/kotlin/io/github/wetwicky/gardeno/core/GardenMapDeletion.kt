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
    val selection = resolveTargets(targets)
    return GardenMapDeletionSelection(selection.growingArea, selection.bedIds, selection.groupIds, selection.plantingIds)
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
