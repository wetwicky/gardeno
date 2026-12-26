package io.github.wetwicky.gardeno.core

import java.time.LocalDate
import java.time.MonthDay

/** One dated window of a crop for a season. A single day has [start] == [endInclusive]. */
data class PlantingEvent(
    val crop: CropId,
    val method: PlantingMethod,
    val step: Step,
    val start: LocalDate,
    val endInclusive: LocalDate,
)

/** A selected crop and its events, in date order. No events means the crop has no date rules yet. */
data class CropDates(val crop: Crop, val events: List<PlantingEvent>)

/** ADR 0007: frost month-days placed in the season year, then offset in days. Nothing computed here is stored. */
object CalendarCalculator {
    fun events(crop: Crop, lastFrost: MonthDay, firstFrost: MonthDay, season: Int): List<PlantingEvent> {
        val frostAnchors = mapOf(Anchor.LAST_FROST to lastFrost.atYear(season), Anchor.FIRST_FROST to firstFrost.atYear(season))
        val transplant = crop.transplantRule()
            ?.let { frostAnchors.getValue(it.anchor).plusDays(it.fromDays.toLong()) }
        return crop.windows.map { rule ->
            val anchor = if (rule.anchor == Anchor.TRANSPLANT) checkNotNull(transplant) else frostAnchors.getValue(rule.anchor)
            PlantingEvent(crop.id, rule.method, rule.step, anchor.plusDays(rule.fromDays.toLong()), anchor.plusDays(rule.toDays.toLong()))
        }.sortedBy { it.start }
    }
}

/** Language-agnostic representation of a calendar line: step and date bounds. */
data class CalendarLine(
    val step: Step,
    val start: LocalDate,
    val endInclusive: LocalDate,
) {
    val singleDay: Boolean get() = start == endInclusive
}

object CalendarLines {
    fun of(event: PlantingEvent): CalendarLine = CalendarLine(event.step, event.start, event.endInclusive)
}
