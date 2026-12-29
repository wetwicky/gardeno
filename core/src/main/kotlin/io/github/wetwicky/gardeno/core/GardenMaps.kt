package io.github.wetwicky.gardeno.core

import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Serializable
enum class GardenMapUnits { METRIC, IMPERIAL }

data class GardenBed(
    val id: UUID,
    val name: String,
    val polygon: GardenPolygon,
)

@Serializable
data class PlantingGuidance(
    val inRowMeters: Double?,
    val betweenRowsMeters: Double?,
    val growingMethod: String = "",
    val harvestStage: String = "",
    val source: String = "",
) {
    init {
        require(inRowMeters != null || betweenRowsMeters != null)
        require(listOfNotNull(inRowMeters, betweenRowsMeters).all { it.isFinite() && it > 0.0 })
    }
}

data class PlantingPlacement(
    val center: GardenPoint,
    val widthMeters: Double,
    val heightMeters: Double,
)

data class Planting(
    val id: UUID,
    val bedId: UUID,
    val cropId: CropId,
    val center: GardenPoint,
    val widthMeters: Double,
    val heightMeters: Double,
    val guidance: PlantingGuidance? = null,
    val orientationDegrees: Double = 0.0,
    val guidanceOffsetDegrees: Double = 0.0,
) {
    init {
        require(orientationDegrees.isFinite() && guidanceOffsetDegrees.isFinite())
        require(widthMeters.isFinite() && widthMeters > 0.0 && heightMeters.isFinite() && heightMeters > 0.0)
        val left = center.xMeters - widthMeters / 2
        val right = center.xMeters + widthMeters / 2
        val bottom = center.yMeters - heightMeters / 2
        val top = center.yMeters + heightMeters / 2
        require(left.isFinite() && right.isFinite() && left < right && bottom.isFinite() && top.isFinite() && bottom < top)
    }
}

enum class PlantingWarning { OUTSIDE_BED, OVERLAP }

data class PlantingGroup(
    val id: UUID,
    val bedId: UUID,
    val cropId: CropId,
    val origin: GardenPoint,
    val count: Int,
    val columns: Int,
    val inRowMeters: Double,
    val betweenRowsMeters: Double?,
    val orientationDegrees: Double,
    val widthMeters: Double,
    val heightMeters: Double,
    val memberIds: List<UUID>,
    val guidance: PlantingGuidance? = null,
    val memberPositions: List<Int> = memberIds.indices.toList(),
) {
    init {
        require(count in 1..1000 && columns in 1..count)
        require(inRowMeters.isFinite() && inRowMeters > 0.0)
        require(betweenRowsMeters == null || (betweenRowsMeters.isFinite() && betweenRowsMeters > 0.0))
        require(count <= columns || betweenRowsMeters != null)
        require(orientationDegrees.isFinite())
        require(widthMeters.isFinite() && widthMeters > 0.0 && heightMeters.isFinite() && heightMeters > 0.0)
        require(memberPositions.size == memberIds.size && memberPositions.distinct().size == memberPositions.size)
    }

    fun position(index: Int): GardenPoint {
        val angle = Math.toRadians(orientationDegrees)
        val x = index % columns * inRowMeters
        val y = index / columns * (betweenRowsMeters ?: 0.0)
        return GardenPoint(origin.xMeters + x * cos(angle) - y * sin(angle), origin.yMeters + x * sin(angle) + y * cos(angle))
    }
}

data class GardenMap(
    val id: UUID,
    val name: String,
    val displayUnits: GardenMapUnits = GardenMapUnits.METRIC,
    val growingArea: GardenPolygon? = null,
    val beds: List<GardenBed> = emptyList(),
    val plantings: List<Planting> = emptyList(),
    val plantingGroups: List<PlantingGroup> = emptyList(),
) {
    fun plantingWarnings(id: UUID): Set<PlantingWarning> {
        val planting = plantings.first { it.id == id }
        val bed = beds.first { it.id == planting.bedId }
        return buildSet {
            if (!bed.polygon.containsFootprint(planting)) add(PlantingWarning.OUTSIDE_BED)
            if (plantings.any { it.id != id && planting.overlaps(it) }) add(PlantingWarning.OVERLAP)
        }
    }
}

data class GardenMapsState(
    val maps: List<GardenMap> = emptyList(),
    val selectedMapId: UUID? = null,
) {
    val selectedMap: GardenMap? get() = maps.firstOrNull { it.id == selectedMapId }
}

interface GardenMapsRepository {
    fun load(): GardenMapsState
    fun save(state: GardenMapsState)
    fun flush()
}

class GardenMapsService(private val repository: GardenMapsRepository? = null) {
    private data class HistoryEntry(val map: GardenMap?)
    private data class MapHistory(
        var undo: List<HistoryEntry> = emptyList(),
        var redo: List<HistoryEntry> = emptyList(),
        val sourceMapId: UUID? = null,
    )

    private val history = mutableMapOf<UUID, MapHistory>()

    var state: GardenMapsState = repository?.load()?.withValidSelection() ?: GardenMapsState()
        private set(value) {
            field = value
            repository?.save(value)
        }

    val maps: List<GardenMap> get() = state.maps
    val selectedMap: GardenMap? get() = state.selectedMap

    fun canUndo(mapId: UUID): Boolean = history[mapId]?.undo?.isNotEmpty() == true

    fun canRedo(mapId: UUID): Boolean = history[mapId]?.redo?.isNotEmpty() == true

    fun redoableCopies(sourceMapId: UUID): List<GardenMap> = history.mapNotNull { (id, entries) ->
        if (entries.sourceMapId == sourceMapId && state.maps.none { it.id == id }) entries.redo.lastOrNull()?.map
        else null
    }

    /**
     * Commits one validated Garden Map edit. Gestures, bulk operations, and inspector Apply
     * can share this boundary so each completed user action is atomic and undoable.
     */
    fun applyMapEdit(mapId: UUID, edit: (GardenMap) -> GardenMap): GardenMap {
        val current = state.maps.first { it.id == mapId }
        val updated = edit(current)
        validateEdit(current, updated)
        if (updated == current) return current
        val mapHistory = history.getOrPut(mapId) { MapHistory() }
        mapHistory.undo = (mapHistory.undo + HistoryEntry(current)).takeLast(MAX_HISTORY_PER_MAP)
        mapHistory.redo = emptyList()
        persistMap(updated)
        return updated
    }

    fun isValidMapEdit(mapId: UUID, proposed: GardenMap): Boolean = runCatching {
        validateEdit(state.maps.first { it.id == mapId }, proposed)
    }.isSuccess

    fun undo(mapId: UUID): Boolean {
        val mapHistory = history[mapId] ?: return false
        val previous = mapHistory.undo.lastOrNull() ?: return false
        val current = state.maps.firstOrNull { it.id == mapId }
        mapHistory.undo = mapHistory.undo.dropLast(1)
        mapHistory.redo = (mapHistory.redo + HistoryEntry(current)).takeLast(MAX_HISTORY_PER_MAP)
        restoreHistory(mapId, previous.map, current, mapHistory.sourceMapId)
        return true
    }

    fun redo(mapId: UUID): Boolean {
        val mapHistory = history[mapId] ?: return false
        val next = mapHistory.redo.lastOrNull() ?: return false
        val current = state.maps.firstOrNull { it.id == mapId }
        mapHistory.redo = mapHistory.redo.dropLast(1)
        mapHistory.undo = (mapHistory.undo + HistoryEntry(current)).takeLast(MAX_HISTORY_PER_MAP)
        restoreHistory(mapId, next.map, current, mapHistory.sourceMapId)
        return true
    }

    private fun restoreHistory(mapId: UUID, snapshot: GardenMap?, current: GardenMap?, sourceMapId: UUID?) {
        if (snapshot == null) {
            val maps = state.maps.filterNot { it.id == mapId }
            val selected = if (state.selectedMapId == mapId) {
                sourceMapId?.takeIf { id -> maps.any { it.id == id } } ?: maps.firstOrNull()?.id
            } else state.selectedMapId
            state = GardenMapsState(maps, selected)
        } else if (current == null) {
            state = GardenMapsState(state.maps + snapshot, snapshot.id)
        } else {
            persistMap(snapshot.copy(name = current.name, displayUnits = current.displayUnits))
        }
    }

    fun duplicateMap(mapId: UUID, name: String): GardenMap {
        val trimmedName = name.trim().also { require(it.isNotEmpty()) }
        val source = state.maps.first { it.id == mapId }
        require(state.maps.none { it.name.equals(trimmedName, ignoreCase = true) })
        val bedIds = source.beds.associate { it.id to UUID.randomUUID() }
        val plantingIds = source.plantings.associate { it.id to UUID.randomUUID() }
        val copy = source.copy(
            id = UUID.randomUUID(),
            name = trimmedName,
            beds = source.beds.map { it.copy(id = bedIds.getValue(it.id)) },
            plantings = source.plantings.map {
                it.copy(id = plantingIds.getValue(it.id), bedId = bedIds.getValue(it.bedId))
            },
            plantingGroups = source.plantingGroups.map {
                it.copy(id = UUID.randomUUID(), bedId = bedIds.getValue(it.bedId),
                    memberIds = it.memberIds.map(plantingIds::getValue))
            },
        )
        history[copy.id] = MapHistory(undo = listOf(HistoryEntry(null)), sourceMapId = source.id)
        state = GardenMapsState(state.maps + copy, copy.id)
        return copy
    }

    fun createMap(name: String): GardenMap {
        val map = GardenMap(UUID.randomUUID(), name.trim().also { require(it.isNotEmpty()) })
        state = GardenMapsState(state.maps + map, map.id)
        return map
    }

    fun renameMap(id: UUID, name: String) {
        val trimmedName = name.trim().also { require(it.isNotEmpty()) }
        val map = state.maps.first { it.id == id }
        state = state.copy(maps = state.maps.map { if (it.id == id) map.copy(name = trimmedName) else it })
    }

    fun selectMap(id: UUID) {
        if (state.maps.any { it.id == id }) state = state.copy(selectedMapId = id)
    }

    fun setDisplayUnits(units: GardenMapUnits) {
        val selectedId = state.selectedMapId ?: return
        state = state.copy(
            maps = state.maps.map { map -> if (map.id == selectedId) map.copy(displayUnits = units) else map },
        )
    }

    fun createGrowingArea(mapId: UUID, polygon: GardenPolygon) {
        applyMapEdit(mapId) { map ->
            require(map.growingArea == null) { "A Garden Map already has a Growing Area." }
            map.copy(growingArea = polygon)
        }
    }

    fun setGrowingArea(polygon: GardenPolygon) {
        val map = requireSelectedMap()
        require(map.beds.all { polygon.contains(it.polygon) }) { "Growing Area must contain every Bed." }
        replaceMap(map.copy(growingArea = polygon))
    }

    fun addBed(name: String, polygon: GardenPolygon): GardenBed {
        val map = requireSelectedMap()
        val area = requireNotNull(map.growingArea) { "Create a Growing Area before adding Beds." }
        require(area.contains(polygon)) { "Bed must be inside the Growing Area." }
        val bed = GardenBed(UUID.randomUUID(), name.trim().also { require(it.isNotEmpty()) }, polygon)
        replaceMap(map.copy(beds = map.beds + bed))
        return bed
    }

    fun updateBedGeometry(id: UUID, polygon: GardenPolygon) {
        val map = requireSelectedMap()
        val area = requireNotNull(map.growingArea) { "Create a Growing Area before editing Beds." }
        require(area.contains(polygon)) { "Bed must be inside the Growing Area." }
        require(map.beds.any { it.id == id })
        replaceMap(map.copy(beds = map.beds.map { bed -> if (bed.id == id) bed.copy(polygon = polygon) else bed }))
    }

    fun addPlanting(bedId: UUID, cropId: CropId, placement: PlantingPlacement): Planting {
        val map = requireSelectedMap()
        val bed = requireNotNull(map.beds.firstOrNull { it.id == bedId })
        require(bed.polygon.contains(placement.center)) { "Planting center must be inside its Bed." }
        require(CropCatalog.crops.any { it.id == cropId })
        val planting = Planting(
            UUID.randomUUID(), bedId, cropId, placement.center, placement.widthMeters, placement.heightMeters,
        )
        replaceMap(map.copy(plantings = map.plantings + planting))
        return planting
    }

    fun addPlantingGroup(
        bedId: UUID, cropId: CropId, origin: GardenPoint, count: Int, columns: Int,
        inRowMeters: Double, betweenRowsMeters: Double?, orientationDegrees: Double,
        widthMeters: Double, heightMeters: Double,
    ): PlantingGroup {
        val map = requireSelectedMap()
        require(map.beds.any { it.id == bedId } && CropCatalog.crops.any { it.id == cropId })
        require(count in 1..1000)
        val group = PlantingGroup(
            UUID.randomUUID(), bedId, cropId, origin, count, columns, inRowMeters, betweenRowsMeters,
            orientationDegrees, widthMeters, heightMeters, (0 until count).map { UUID.randomUUID() },
        )
        val members = (0 until count).map { index ->
            Planting(
                group.memberIds[index], bedId, cropId, group.position(index), widthMeters, heightMeters,
                guidanceOffsetDegrees = group.orientationDegrees,
            )
        }
        replaceMap(map.copy(plantings = map.plantings + members, plantingGroups = map.plantingGroups + group))
        return group
    }

    fun updatePlantingGroup(group: PlantingGroup) {
        updatePlantingGroup(requireSelectedMap().id, group)
    }

    fun updatePlantingGroup(mapId: UUID, group: PlantingGroup, confirmOccupiedRemoval: Boolean = false) {
        applyMapEdit(mapId) { map -> map.withUpdatedPlantingGroup(group, confirmOccupiedRemoval) }
    }

    fun removeGroupMember(mapId: UUID, memberId: UUID) {
        leaveGroup(mapId, memberId, delete = true)
    }

    fun detachGroupMember(mapId: UUID, memberId: UUID) {
        leaveGroup(mapId, memberId, delete = false)
    }

    private fun leaveGroup(mapId: UUID, memberId: UUID, delete: Boolean) {
        applyMapEdit(mapId) { map ->
            val group = map.plantingGroups.first { memberId in it.memberIds }
            val index = group.memberIds.indexOf(memberId)
            map.copy(
                plantings = if (delete) map.plantings.filterNot { it.id == memberId } else map.plantings,
                plantingGroups = map.plantingGroups.map {
                    if (it.id == group.id) it.copy(
                        memberIds = it.memberIds.filterIndexed { i, _ -> i != index },
                        memberPositions = it.memberPositions.filterIndexed { i, _ -> i != index },
                    ) else it
                },
            )
        }
    }

    fun resetGroupLayout(mapId: UUID, groupId: UUID) {
        applyMapEdit(mapId) { map ->
            val group = map.plantingGroups.first { it.id == groupId }
            val existing = group.memberPositions.zip(group.memberIds).toMap()
            val ids = (0 until group.count).map { existing[it] ?: UUID.randomUUID() }
            val members = ids.mapIndexed { index, id ->
                Planting(id, group.bedId, group.cropId, group.position(index), group.widthMeters, group.heightMeters, group.guidance,
                    guidanceOffsetDegrees = group.orientationDegrees)
            }
            map.copy(
                plantings = map.plantings.filterNot { it.id in group.memberIds } + members,
                plantingGroups = map.plantingGroups.map {
                    if (it.id == groupId) it.copy(memberIds = ids, memberPositions = ids.indices.toList()) else it
                },
            )
        }
    }

    private fun GardenMap.withUpdatedPlantingGroup(group: PlantingGroup, confirmOccupiedRemoval: Boolean): GardenMap {
        val map = this
        val old = map.plantingGroups.first { it.id == group.id }
        require(group.bedId == old.bedId && group.cropId == old.cropId && group.memberIds == old.memberIds && group.memberPositions == old.memberPositions && group.guidance == old.guidance)
        if (group.copy(orientationDegrees = old.orientationDegrees) == old) {
            return map.rotatePlantingGroup(group.id, group.orientationDegrees)
        }
        require(confirmOccupiedRemoval || old.memberPositions.none { it >= group.count }) {
            "Removing occupied layout positions requires confirmation."
        }
        val kept = old.memberIds.zip(old.memberPositions).filter { it.second < group.count }
        val added = (old.count until group.count).map { UUID.randomUUID() to it }
        val entries = kept + added
        val updated = group.copy(memberIds = entries.map { it.first }, memberPositions = entries.map { it.second })
        val angle = Math.toRadians(group.orientationDegrees - old.orientationDegrees)
        val members = entries.map { (id, index) ->
            val base = updated.position(index)
            val previous = map.plantings.firstOrNull { it.id == id }
            if (previous == null) {
                Planting(id, group.bedId, group.cropId, base, group.widthMeters, group.heightMeters, group.guidance,
                    guidanceOffsetDegrees = group.orientationDegrees)
            } else {
                val oldBase = old.position(index)
                val dx = previous.center.xMeters - oldBase.xMeters
                val dy = previous.center.yMeters - oldBase.yMeters
                previous.copy(
                    center = GardenPoint(base.xMeters + dx * cos(angle) - dy * sin(angle), base.yMeters + dx * sin(angle) + dy * cos(angle)),
                    widthMeters = if (group.widthMeters == old.widthMeters) previous.widthMeters else previous.widthMeters * group.widthMeters / old.widthMeters,
                    heightMeters = if (group.heightMeters == old.heightMeters) previous.heightMeters else previous.heightMeters * group.heightMeters / old.heightMeters,
                    orientationDegrees = previous.orientationDegrees + group.orientationDegrees - old.orientationDegrees,
                )
            }
        }
        return copy(
            plantings = map.plantings.filterNot { it.id in old.memberIds } + members,
            plantingGroups = map.plantingGroups.map { if (it.id == group.id) updated else it },
        )
    }

    fun updatePlantingGroupGuidance(id: UUID, guidance: PlantingGuidance?) {
        val map = requireSelectedMap()
        val group = map.plantingGroups.first { it.id == id }
        replaceMap(map.copy(
            plantingGroups = map.plantingGroups.map { if (it.id == id) it.copy(guidance = guidance) else it },
            plantings = map.plantings.map { if (it.id in group.memberIds) it.copy(guidance = guidance) else it },
        ))
    }

    fun updatePlanting(id: UUID, placement: PlantingPlacement) {
        val map = requireSelectedMap()
        val old = map.plantings.first { it.id == id }
        require(map.plantingGroups.any { id in it.memberIds } || map.beds.first { it.id == old.bedId }.polygon.contains(placement.center))
        val updated = old.copy(
            center = placement.center,
            widthMeters = placement.widthMeters,
            heightMeters = placement.heightMeters,
        )
        replaceMap(map.copy(plantings = map.plantings.map { if (it.id == id) updated else it }))
    }

    fun updatePlantingGuidance(id: UUID, guidance: PlantingGuidance?) {
        val map = requireSelectedMap()
        require(map.plantings.any { it.id == id })
        replaceMap(map.copy(plantings = map.plantings.map { if (it.id == id) it.copy(guidance = guidance) else it }))
    }

    fun flush() = repository?.flush() ?: Unit

    private fun requireSelectedMap(): GardenMap =
        requireNotNull(selectedMap) { "Select a Garden Map before editing its geometry." }

    private fun replaceMap(updated: GardenMap) {
        applyMapEdit(updated.id) { updated }
    }

    private fun persistMap(updated: GardenMap) {
        state = state.copy(maps = state.maps.map { map -> if (map.id == updated.id) updated else map })
    }

    private fun validateMap(map: GardenMap, previous: GardenMap) {
        require(map.growingArea != null || map.beds.isEmpty()) { "Create a Growing Area before adding Beds." }
        require(map.beds.map { it.id }.distinct().size == map.beds.size)
        require(map.plantings.map { it.id }.distinct().size == map.plantings.size)
        require(map.plantingGroups.map { it.id }.distinct().size == map.plantingGroups.size)
        require(map.growingArea?.let { area -> map.beds.all { area.contains(it.polygon) } } != false) {
            "Growing Area must contain every Bed."
        }

        require(map.plantings.all { planting ->
            map.beds.any { it.id == planting.bedId } &&
                (CropCatalog.crops.any { it.id == planting.cropId } ||
                    previous.plantings.any { it.cropId == planting.cropId })
        })
        val groupedPlantingIds = map.plantingGroups.flatMap { it.memberIds }
        require(groupedPlantingIds.distinct().size == groupedPlantingIds.size)
        require(map.plantingGroups.all { group ->
            group.memberPositions.all { it in 0 until group.count } && group.memberIds.all { memberId ->
                map.plantings.count {
                    it.id == memberId && it.bedId == group.bedId && it.cropId == group.cropId
                } == 1
            }
        })
        require(map.plantings.all { planting ->
            planting.id in groupedPlantingIds ||
                map.beds.first { it.id == planting.bedId }.polygon.contains(planting.center) ||
                previous.plantings.firstOrNull { it.id == planting.id }?.let { old ->
                    val oldBed = previous.beds.first { it.id == old.bedId }.polygon
                    val newBed = map.beds.first { it.id == planting.bedId }.polygon
                    old.bedId == planting.bedId &&
                        ((old.center == planting.center && previous.plantingGroups.any { planting.id in it.memberIds }) ||
                            (!oldBed.contains(old.center) && movedWithBed(old.center, planting.center, oldBed, newBed)))
                } == true
        }) { "Planting center must be inside its Bed." }
    }

    private fun movedWithBed(old: GardenPoint, updated: GardenPoint, before: GardenPolygon, after: GardenPolygon): Boolean {
        val dx = updated.xMeters - old.xMeters
        val dy = updated.yMeters - old.yMeters
        return before.vertices.size == after.vertices.size && before.vertices.zip(after.vertices).all { (a, b) ->
            abs((b.xMeters - a.xMeters) - dx) < 1e-9 && abs((b.yMeters - a.yMeters) - dy) < 1e-9
        }
    }

    private fun validateEdit(current: GardenMap, updated: GardenMap) {
        require(updated.id == current.id) { "An edit cannot change the Garden Map identity." }
        require(updated.name == current.name && updated.displayUnits == current.displayUnits) {
            "Map name and display units are managed separately from geometry edits."
        }
        validateMap(updated, current)
    }

    private companion object {
        const val MAX_HISTORY_PER_MAP = 100
    }
}

private fun GardenMapsState.withValidSelection(): GardenMapsState =
    if (selectedMapId == null || maps.any { it.id == selectedMapId }) this else copy(selectedMapId = maps.firstOrNull()?.id)
