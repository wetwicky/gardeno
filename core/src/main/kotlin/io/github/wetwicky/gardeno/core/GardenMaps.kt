package io.github.wetwicky.gardeno.core

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class GardenMapUnits { METRIC, IMPERIAL }

data class GardenMap(
    val id: UUID,
    val name: String,
    val displayUnits: GardenMapUnits = GardenMapUnits.METRIC,
)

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

    fun flush() = repository?.flush() ?: Unit
}

private fun GardenMapsState.withValidSelection(): GardenMapsState =
    if (selectedMapId == null || maps.any { it.id == selectedMapId }) this else copy(selectedMapId = maps.firstOrNull()?.id)
