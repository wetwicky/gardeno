package io.github.wetwicky.gardeno.core

import kotlinx.serialization.Serializable
import java.util.UUID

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

data class Planting(
    val id: UUID,
    val bedId: UUID,
    val cropId: CropId,
    val center: GardenPoint,
    val widthMeters: Double,
    val heightMeters: Double,
    val guidance: PlantingGuidance? = null,
) {
    init {
        require(widthMeters.isFinite() && widthMeters > 0.0 && heightMeters.isFinite() && heightMeters > 0.0)
        val left = center.xMeters - widthMeters / 2
        val right = center.xMeters + widthMeters / 2
        val bottom = center.yMeters - heightMeters / 2
        val top = center.yMeters + heightMeters / 2
        require(left.isFinite() && right.isFinite() && left < right && bottom.isFinite() && top.isFinite() && bottom < top)
    }
}

enum class PlantingWarning { OUTSIDE_BED, OVERLAP }

data class GardenMap(
    val id: UUID,
    val name: String,
    val displayUnits: GardenMapUnits = GardenMapUnits.METRIC,
    val growingArea: GardenPolygon? = null,
    val beds: List<GardenBed> = emptyList(),
    val plantings: List<Planting> = emptyList(),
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
    var state: GardenMapsState = repository?.load()?.withValidSelection() ?: GardenMapsState()
        private set(value) {
            field = value
            repository?.save(value)
        }

    val maps: List<GardenMap> get() = state.maps
    val selectedMap: GardenMap? get() = state.selectedMap

    fun createMap(name: String): GardenMap {
        val map = GardenMap(UUID.randomUUID(), name.trim().also { require(it.isNotEmpty()) })
        state = GardenMapsState(state.maps + map, map.id)
        return map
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

    fun addPlanting(bedId: UUID, cropId: CropId, center: GardenPoint, widthMeters: Double, heightMeters: Double): Planting {
        val map = requireSelectedMap()
        val bed = requireNotNull(map.beds.firstOrNull { it.id == bedId })
        require(bed.polygon.contains(center)) { "Planting center must be inside its Bed." }
        require(CropCatalog.crops.any { it.id == cropId })
        val planting = Planting(UUID.randomUUID(), bedId, cropId, center, widthMeters, heightMeters)
        replaceMap(map.copy(plantings = map.plantings + planting))
        return planting
    }

    fun updatePlanting(id: UUID, center: GardenPoint, widthMeters: Double, heightMeters: Double) {
        val map = requireSelectedMap()
        val old = map.plantings.first { it.id == id }
        require(map.beds.first { it.id == old.bedId }.polygon.contains(center))
        val updated = old.copy(center = center, widthMeters = widthMeters, heightMeters = heightMeters)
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
        state = state.copy(maps = state.maps.map { map -> if (map.id == updated.id) updated else map })
    }
}

private fun GardenMapsState.withValidSelection(): GardenMapsState =
    if (selectedMapId == null || maps.any { it.id == selectedMapId }) this else copy(selectedMapId = maps.firstOrNull()?.id)
