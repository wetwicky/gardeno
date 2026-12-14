package io.github.wetwicky.gardeno.core

import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Day-and-month dates as the French UI shows and reads them: « 29 avril », « 1er octobre », typed as jj/mm. */
object FrenchDate {
    private val MONTH = DateTimeFormatter.ofPattern("MMMM", Locale.CANADA_FRENCH)
    private val TYPED = Regex("""(\d{1,2})/(\d{1,2})""")

    fun format(date: MonthDay): String =
        "${if (date.dayOfMonth == 1) "1er" else date.dayOfMonth} ${MONTH.format(date)}"

    fun format(date: LocalDate): String =
        "${if (date.dayOfMonth == 1) "1er" else date.dayOfMonth} ${MONTH.format(date)} ${date.year}"

    /** Reads « 29/04 »; returns null for anything that is not a real day and month. */
    fun parse(text: String): MonthDay? {
        val match = TYPED.matchEntire(text.trim()) ?: return null
        val (day, month) = match.destructured
        return runCatching { MonthDay.of(month.toInt(), day.toInt()) }.getOrNull()
    }
}
