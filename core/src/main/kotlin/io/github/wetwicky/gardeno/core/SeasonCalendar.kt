package io.github.wetwicky.gardeno.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** What the Calendrier shows for one season (US-APP-09, ADR 0008). */
sealed interface SeasonCalendar {
    val season: Int

    data class NoCrop(override val season: Int) : SeasonCalendar

    data class NoFrostDates(override val season: Int) : SeasonCalendar

    /** A day axis from [firstDay] to [lastDay] inclusive, and one row per selected crop in catalog order. */
    data class Timeline(override val season: Int, val firstDay: LocalDate, val lastDay: LocalDate, val rows: List<CalendarRow>) : SeasonCalendar {
        val days: Int get() = daysBetween(firstDay, lastDay) + 1
    }
}

/** A selected crop and its bars in date order. No bars means the crop has no date rules yet. */
data class CalendarRow(val crop: Crop, val bars: List<Bar>)

/**
 * One planting window as one bar: [lengthDays] days from day [startIndex] of the axis. [id] is `<cropId>:<step>`;
 * a later window with the same step gets `:2`, `:3`… in date order.
 */
data class Bar(val event: PlantingEvent, val id: String, val startIndex: Int, val lengthDays: Int)

/** ADR 0008: the axis runs from the first day of the earliest window's month (1 February at the latest) to the end of the last window's month. */
object SeasonCalendarModel {
    fun layout(dates: List<CropDates>, season: Int): SeasonCalendar.Timeline {
        val events = dates.flatMap { it.events }
        val firstDay = (events.map { it.start } + LocalDate.of(season, 2, 1)).min().withDayOfMonth(1)
        val lastDay = (events.map { it.endInclusive } + firstDay).max().with(TemporalAdjusters.lastDayOfMonth())
        val rows = dates.map { (crop, events) ->
            CalendarRow(
                crop,
                events.mapIndexed { index, event ->
                    val rank = events.take(index + 1).count { it.step == event.step }
                    val id = "${crop.id.value}:${event.step.tag}" + if (rank > 1) ":$rank" else ""
                    Bar(event, id, daysBetween(firstDay, event.start), daysBetween(event.start, event.endInclusive) + 1)
                },
            )
        }
        return SeasonCalendar.Timeline(season, firstDay, lastDay, rows)
    }
}

private fun daysBetween(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt()
