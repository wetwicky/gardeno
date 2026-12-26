package io.github.wetwicky.gardeno.core

/** The top-level destinations of ADR 0010. */
enum class Destination { CATALOGUE, FROST_DATES, CALENDAR }

/** ADR 0010: determines the initial screen on a cold start. */
object StartDestination {
    fun of(state: GardenState): Destination = when {
        state.selectedCropIds.isEmpty() -> Destination.CATALOGUE
        state.lastFrost == null || state.firstFrost == null -> Destination.FROST_DATES
        else -> Destination.CALENDAR
    }
}
