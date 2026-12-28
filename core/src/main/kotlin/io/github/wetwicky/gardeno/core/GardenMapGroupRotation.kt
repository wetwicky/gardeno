package io.github.wetwicky.gardeno.core

import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

fun GardenMap.rotatePlantingGroup(groupId: UUID, orientationDegrees: Double): GardenMap {
    require(orientationDegrees.isFinite())
    val group = plantingGroups.first { it.id == groupId }
    if (orientationDegrees == group.orientationDegrees) return this
    val delta = orientationDegrees - group.orientationDegrees
    require(delta.isFinite())
    val angle = Math.toRadians(delta)
    val cosine = cos(angle)
    val sine = sin(angle)
    return copy(
        plantingGroups = plantingGroups.map { if (it.id == groupId) it.copy(orientationDegrees = orientationDegrees) else it },
        plantings = plantings.map { planting ->
            if (planting.id !in group.memberIds) planting else {
                val x = planting.center.xMeters - group.origin.xMeters
                val y = planting.center.yMeters - group.origin.yMeters
                planting.copy(
                    center = GardenPoint(group.origin.xMeters + x * cosine - y * sine, group.origin.yMeters + x * sine + y * cosine),
                    orientationDegrees = planting.orientationDegrees + delta,
                )
            }
        },
    )
}
