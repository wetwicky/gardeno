package io.github.wetwicky.gardeno.core

import java.util.UUID

/** Builds an independent copy for preview or an atomic applyMapEdit. */
fun GardenMap.duplicateSelection(
    targets: Set<GardenMapMoveTarget>,
    dx: Double,
    dy: Double,
): GardenMap {
    require(targets.isNotEmpty() && GardenMapMoveTarget.GrowingArea !in targets)
    require(dx.isFinite() && dy.isFinite())
    targets.forEach {
        when (it) {
            GardenMapMoveTarget.GrowingArea -> error("Duplicate the map instead")
            is GardenMapMoveTarget.Bed -> require(beds.any { bed -> bed.id == it.id })
            is GardenMapMoveTarget.Group -> require(plantingGroups.any { group -> group.id == it.id })
            is GardenMapMoveTarget.Planting -> require(plantings.any { planting -> planting.id == it.id })
        }
    }
    val selectedBeds = beds.filter { GardenMapMoveTarget.Bed(it.id) in targets }
    val bedIds = selectedBeds.map { it.id }.toSet()
    val selectedGroups = plantingGroups.filter { it.bedId in bedIds || GardenMapMoveTarget.Group(it.id) in targets }
    val members = selectedGroups.flatMap { it.memberIds }.toSet()
    val selectedPlantings = plantings.filter {
        it.bedId in bedIds || it.id in members || GardenMapMoveTarget.Planting(it.id) in targets
    }
    val bedCopies = selectedBeds.associate { it.id to UUID.randomUUID() }
    val plantingCopies = selectedPlantings.associate { it.id to UUID.randomUUID() }
    val copiedGroupIds = selectedGroups.map { it.id }.toSet()
    val updatedGroups = plantingGroups.map { group ->
        val copiedMembers = if (group.id in copiedGroupIds) emptyList()
            else group.memberIds.filter { it in plantingCopies }
        if (copiedMembers.isEmpty()) group else {
            val newCount = group.count + copiedMembers.size
            require(newCount <= 1000) { "Group layout capacity cannot exceed 1000." }
            group.copy(
                count = newCount,
                columns = if (group.columns == group.count) newCount else group.columns,
                memberIds = group.memberIds + copiedMembers.map { plantingCopies.getValue(it) },
                memberPositions = group.memberPositions + (group.count until newCount),
            )
        }
    }
    fun GardenPoint.shifted() = GardenPoint(xMeters + dx, yMeters + dy)
    val names = beds.map { it.name }.toMutableSet()
    val copiedBeds = selectedBeds.map { bed ->
        var index = 1
        var name = "${bed.name} ($index)"
        while (name in names) { index++; name = "${bed.name} ($index)" }
        names.add(name)
        bed.copy(id = bedCopies.getValue(bed.id), name = name,
            polygon = GardenPolygon(bed.polygon.vertices.map { it.shifted() }))
    }
    return copy(
        beds = beds + copiedBeds,
        plantingGroups = updatedGroups + selectedGroups.map { group ->
            group.copy(id = UUID.randomUUID(), bedId = bedCopies[group.bedId] ?: group.bedId,
                origin = group.origin.shifted(), memberIds = group.memberIds.map { plantingCopies.getValue(it) })
        },
        plantings = plantings + selectedPlantings.map { planting ->
            planting.copy(id = plantingCopies.getValue(planting.id),
                bedId = bedCopies[planting.bedId] ?: planting.bedId, center = planting.center.shifted())
        },
    )
}
