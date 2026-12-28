package io.github.wetwicky.gardeno

import androidx.lifecycle.ViewModel
import androidx.compose.runtime.mutableStateMapOf
import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.FrostDate
import io.github.wetwicky.gardeno.core.FrostSuggestion
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenMapUnits
import io.github.wetwicky.gardeno.core.GardenMapsService
import io.github.wetwicky.gardeno.core.GardenPolygon
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.GardenState
import io.github.wetwicky.gardeno.core.IcsExport
import io.github.wetwicky.gardeno.core.IcsTextProvider
import io.github.wetwicky.gardeno.core.LocationProvider
import io.github.wetwicky.gardeno.core.Place
import io.github.wetwicky.gardeno.core.PlantingGuidance
import io.github.wetwicky.gardeno.core.PlantingGroup
import io.github.wetwicky.gardeno.core.PlantingPlacement
import io.github.wetwicky.gardeno.core.SeasonCalendar
import io.github.wetwicky.gardeno.core.SeasonPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.time.MonthDay
import java.util.UUID

/**
 * What the screens show (ADR 0010). [suggestion] and [places] are the Frost dates screen's pending choices.
 * [calendar] is the Calendar for the selected preview season.
 */
data class GardenUiState(
    val crops: List<Crop>,
    val calendar: SeasonCalendar,
    val selectedCropIds: Set<CropId>,
    val previewingNextSeason: Boolean = false,
    val lastFrost: FrostDate? = null,
    val firstFrost: FrostDate? = null,
    val hasFrostData: Boolean = false,
    val suggestion: FrostSuggestion? = null,
    val places: List<Place> = emptyList(),
    val locationUnavailable: Boolean = false,
    val gardenWasReset: Boolean = false,
    val gardenMaps: List<GardenMap> = emptyList(),
    val selectedGardenMapId: UUID? = null,
    val canUndoGardenMapEdit: Boolean = false,
    val canRedoGardenMapEdit: Boolean = false,
    val redoableGardenMapCopies: List<GardenMap> = emptyList(),
)

/** One per Activity. Screens are stateless: they read [state] and call the handlers. */
class GardenViewModel(
    private val service: GardenService,
    private val location: LocationProvider,
    private val clock: Clock,
    private val gardenMaps: GardenMapsService = GardenMapsService(),
) : ViewModel() {
    val gardenMapViewports = mutableStateMapOf<UUID, GardenMapCanvasViewport>()
    private val season = SeasonPreview(clock)
    private val _state = MutableStateFlow(
        GardenUiState(
            service.catalog(),
            service.seasonCalendar(season.season),
            emptySet(),
            hasFrostData = service.hasFrostData,
            gardenWasReset = service.gardenWasReset,
        ),
    )
    val state: StateFlow<GardenUiState> = _state

    val gardenState: GardenState get() = service.state

    fun exportCalendar(text: IcsTextProvider): String? = IcsExport.generate(state.value.calendar, service.gardenId, text)

    init {
        refresh()
    }

    fun onCropToggled(id: CropId) {
        if (id in service.state.selectedCropIds) service.deselect(id) else service.select(id)
        refresh()
    }

    /** Reset the preview when the current season changes on 1 January. */
    fun refreshSeason() {
        season.refresh()
        refresh()
    }

    fun onNextSeason() {
        season.next()
        refresh()
    }

    fun onCurrentSeason() {
        season.current()
        refresh()
    }

    /** Writes the garden to garden.json now; the Activity calls it when it stops, as the process may be killed after that. */
    fun flush() {
        service.flush()
        gardenMaps.flush()
    }

    fun onGardenMapCreated(name: String) {
        if (name.isBlank()) return
        gardenMaps.createMap(name)
        refresh()
    }

    fun onGardenMapRenamed(id: UUID, name: String) {
        if (name.isBlank()) return
        gardenMaps.renameMap(id, name)
        refresh()
    }

    fun onGardenMapDuplicated(id: UUID, name: String): Boolean = runCatching {
        gardenMaps.duplicateMap(id, name)
        refresh()
    }.isSuccess

    fun onGardenMapSelected(id: UUID) {
        gardenMaps.selectMap(id)
        refresh()
    }

    fun onGardenMapEdit(mapId: UUID, edit: (GardenMap) -> GardenMap): Boolean = runCatching {
        gardenMaps.applyMapEdit(mapId, edit)
        refresh()
    }.isSuccess

    fun isGardenMapEditValid(mapId: UUID, preview: GardenMap): Boolean = gardenMaps.isValidMapEdit(mapId, preview)

    fun onGardenMapGroupEdit(mapId: UUID, group: PlantingGroup, confirm: Boolean): Boolean = runCatching {
        gardenMaps.updatePlantingGroup(mapId, group, confirm)
        refresh()
    }.isSuccess

    fun onGroupMemberEdit(mapId: UUID, memberId: UUID, detach: Boolean): Boolean = runCatching {
        if (detach) gardenMaps.detachGroupMember(mapId, memberId) else gardenMaps.removeGroupMember(mapId, memberId)
        refresh()
    }.isSuccess

    fun onGroupReset(mapId: UUID, groupId: UUID): Boolean = runCatching {
        gardenMaps.resetGroupLayout(mapId, groupId)
        refresh()
    }.isSuccess

    fun onGardenMapUndo(mapId: UUID): GardenMap? {
        if (!gardenMaps.undo(mapId)) return null
        refresh()
        return gardenMaps.maps.firstOrNull { it.id == mapId }
    }

    fun onGardenMapRedo(mapId: UUID): GardenMap? {
        if (!gardenMaps.redo(mapId)) return null
        refresh()
        return gardenMaps.maps.firstOrNull { it.id == mapId }
    }

    fun onGardenMapUnitsChanged(units: GardenMapUnits) {
        gardenMaps.setDisplayUnits(units)
        refresh()
    }

    fun onGrowingAreaChanged(polygon: GardenPolygon) {
        gardenMaps.setGrowingArea(polygon)
        refresh()
    }

    fun onGardenBedAdded(name: String, polygon: GardenPolygon) {
        gardenMaps.addBed(name, polygon)
        refresh()
    }

    fun onGardenBedChanged(id: UUID, polygon: GardenPolygon) {
        gardenMaps.updateBedGeometry(id, polygon)
        refresh()
    }

    fun onPlantingAdded(bed: UUID, crop: CropId, placement: PlantingPlacement) {
        gardenMaps.addPlanting(bed, crop, placement)
        refresh()
    }

    fun onPlantingChanged(id: UUID, placement: PlantingPlacement) {
        gardenMaps.updatePlanting(id, placement)
        refresh()
    }

    fun onPlantingGuidanceChanged(id: UUID, guidance: PlantingGuidance?) {
        gardenMaps.updatePlantingGuidance(id, guidance)
        refresh()
    }

    fun onPlantingGroupAdded(group: PlantingGroup) {
        gardenMaps.addPlantingGroup(group.bedId, group.cropId, group.origin, group.count, group.columns,
            group.inRowMeters, group.betweenRowsMeters, group.orientationDegrees, group.widthMeters, group.heightMeters)
        refresh()
    }

    fun onPlantingGroupChanged(group: PlantingGroup, confirm: Boolean) {
        gardenMaps.updatePlantingGroup(requireNotNull(gardenMaps.selectedMap).id, group, confirm)
        refresh()
    }

    fun onPlantingGroupGuidanceChanged(id: UUID, guidance: PlantingGuidance?) {
        gardenMaps.updatePlantingGroupGuidance(id, guidance)
        refresh()
    }

    fun onUseMyLocation() = service.suggestFromLocation(location) { suggestion ->
        _state.update { it.copy(suggestion = suggestion, locationUnavailable = suggestion == null) }
    }

    fun onLocationUnavailable() = _state.update { it.copy(locationUnavailable = true) }

    fun onPlaceQuery(query: String) = _state.update { it.copy(places = service.searchPlaces(query)) }

    fun onPlaceChosen(place: Place) =
        _state.update { it.copy(suggestion = service.suggestForPlace(place), places = emptyList(), locationUnavailable = false) }

    fun onAcceptSuggestion() {
        _state.value.suggestion?.let(service::acceptSuggestion)
        _state.update { it.copy(suggestion = null) }
        refresh()
    }

    fun onAcceptStationAlternative() {
        _state.value.suggestion?.let(service::acceptStationAlternative)
        _state.update { it.copy(suggestion = null) }
        refresh()
    }

    fun onTypedDates(lastFrost: MonthDay, firstFrost: MonthDay) {
        service.setManualFrost(lastFrost, firstFrost)
        refresh()
    }

    private fun refresh() = _state.update {
        it.copy(
            selectedCropIds = service.state.selectedCropIds,
            lastFrost = service.state.lastFrost,
            firstFrost = service.state.firstFrost,
            calendar = service.seasonCalendar(season.season),
            previewingNextSeason = season.isNext,
            gardenMaps = gardenMaps.maps,
            selectedGardenMapId = gardenMaps.selectedMap?.id,
            canUndoGardenMapEdit = gardenMaps.selectedMap?.id?.let(gardenMaps::canUndo) == true,
            canRedoGardenMapEdit = gardenMaps.selectedMap?.id?.let(gardenMaps::canRedo) == true,
            redoableGardenMapCopies = gardenMaps.selectedMap?.id?.let(gardenMaps::redoableCopies) ?: emptyList(),
        )
    }
}
