package io.github.wetwicky.gardeno.core

import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Parses user-typed day/month frost dates (d/M) using strict calendar validation. */
object TypedMonthDay {
    private val FORMAT = DateTimeFormatter.ofPattern("d/M").withResolverStyle(ResolverStyle.STRICT)

    fun parse(text: String): MonthDay? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val parsed = runCatching { MonthDay.parse(trimmed, FORMAT) }.getOrNull() ?: return null
        val parts = trimmed.split('/')
        if (parts.size != 2) return null
        val day = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        return if (parsed.dayOfMonth == day && parsed.monthValue == month) parsed else null
    }
}
