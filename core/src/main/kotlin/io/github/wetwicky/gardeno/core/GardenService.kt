package io.github.wetwicky.gardeno.core

import java.time.MonthDay
import java.util.UUID

/** What the gardener chose. Architecture §8: [selectedCropIds] holds the frozen crop ids (ADR 0004). */
data class GardenState(
    val selectedCropIds: Set<CropId> = emptySet(),
    val lastFrost: FrostDate? = null,
    val firstFrost: FrostDate? = null,
)

/**
 * Single entry point for the ViewModels and the BDD steps (architecture §4). [frostSource] and [places] are absent
 * when the build carries no frost data; typed dates still work. Without a [repository] the
 * garden lives in memory only; with one, it starts from the saved garden and saves every change (US-APP-05).
 */
class GardenService(
    private val catalog: List<Crop> = CropCatalog.crops,
    private val frostSource: FrostDateSource? = null,
    private val places: PlaceDirectory = PlaceDirectory(emptyList()),
    private val repository: GardenRepository? = null,
) {
    private val stored = repository?.load()
    val gardenId: UUID = repository?.gardenId ?: UUID.randomUUID()

    /** True when the saved garden could not be read and was replaced by an empty one (ADR 0004). */
    val gardenWasReset: Boolean = stored == StoredGarden.Reset

    var state: GardenState = (stored as? StoredGarden.Found)?.state?.let { saved ->
        saved.copy(selectedCropIds = saved.selectedCropIds.filterTo(mutableSetOf()) { id -> catalog.any { it.id == id } })
    } ?: GardenState()
        private set(value) {
            field = value
            repository?.save(value)
        }

    fun catalog(): List<Crop> = catalog

    /** Writes the latest change to the saved garden now (called when the app stops). A no-op without a repository. */
    fun flush() {
        repository?.flush()
    }

    /** Adds the crop to the garden. An id that is not in the catalog is ignored (architecture §8). */
    fun select(cropId: CropId) {
        if (catalog.any { it.id == cropId }) state = state.copy(selectedCropIds = state.selectedCropIds + cropId)
    }

    /** Removes the crop from the garden. A crop that is not selected is left as is. */
    fun deselect(cropId: CropId) {
        state = state.copy(selectedCropIds = state.selectedCropIds - cropId)
    }

    /** The selected crops, in catalog order. */
    fun garden(): List<Crop> = catalog.filter { it.id in state.selectedCropIds }

    /** US-APP-04: each selected crop's dates for [season], or null until both frost dates are set. */
    fun calendar(season: Int): List<CropDates>? {
        val lastFrost = state.lastFrost ?: return null
        val firstFrost = state.firstFrost ?: return null
        return garden().map { CropDates(it, CalendarCalculator.events(it, lastFrost.date, firstFrost.date, season)) }
    }

    /** US-APP-09: the Calendrier timeline for [season], recomputed from the current garden on every call. */
    fun seasonCalendar(season: Int): SeasonCalendar {
        if (garden().isEmpty()) return SeasonCalendar.NoCrop(season)
        val dates = calendar(season) ?: return SeasonCalendar.NoFrostDates(season)
        return SeasonCalendarModel.layout(dates, season)
    }

    val hasFrostData: Boolean get() = frostSource != null

    /** US-APP-03: station or grid dates from a one-shot coarse location. The coordinate is not stored. */
    fun suggestAt(lat: Double, lon: Double): FrostSuggestion? = frostSource?.suggestAt(lat, lon)

    /** Asks [location] once; the coordinate goes no further than [suggestAt]. */
    fun suggestFromLocation(location: LocationProvider, onResult: (FrostSuggestion?) -> Unit) =
        location.currentCoarse { coordinates -> onResult(coordinates?.let { suggestAt(it.lat, it.lon) }) }

    fun searchPlaces(query: String): List<Place> = places.search(query)

    fun suggestForPlace(place: Place): FrostSuggestion? = frostSource?.suggestForPlace(place)

    fun acceptSuggestion(suggestion: FrostSuggestion) {
        state = state.copy(lastFrost = suggestion.lastFrost, firstFrost = suggestion.firstFrost)
    }

    fun acceptStationAlternative(suggestion: FrostSuggestion) {
        val station = requireNotNull((suggestion as? FrostSuggestion.Grid)?.stationAlternative) {
            "suggestion has no station alternative"
        }
        acceptSuggestion(station)
    }

    /** Typed dates always win over a suggestion (US-APP-03). */
    fun setManualFrost(lastFrost: MonthDay, firstFrost: MonthDay) {
        state = state.copy(lastFrost = FrostDate.Manual(lastFrost), firstFrost = FrostDate.Manual(firstFrost))
    }
}
