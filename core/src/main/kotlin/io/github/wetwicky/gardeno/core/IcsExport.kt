package io.github.wetwicky.gardeno.core

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Exports the same bars shown in the selected season, without yearly recurrence. */
object IcsExport {
    fun generate(calendar: SeasonCalendar, gardenId: UUID): String? {
        val timeline = calendar as? SeasonCalendar.Timeline ?: return null
        if (timeline.rows.none { it.bars.isNotEmpty() }) return null
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(Instant.now())
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Gardeno//Planting Calendar//FR", "CALSCALE:GREGORIAN")
        timeline.rows.forEach { row ->
            row.bars.forEach { bar ->
                lines += listOf(
                    "BEGIN:VEVENT",
                    "UID:$gardenId:${bar.id}@gardeno",
                    "DTSTAMP:$stamp",
                    "DTSTART;VALUE=DATE:${bar.event.start.format(DateTimeFormatter.BASIC_ISO_DATE)}",
                    "DTEND;VALUE=DATE:${bar.event.endInclusive.plusDays(1).format(DateTimeFormatter.BASIC_ISO_DATE)}",
                    "SUMMARY:${escape("${row.crop.name} — ${bar.event.step.label}")}",
                    "DESCRIPTION:${escape(bar.event.method.label)}",
                    "END:VEVENT",
                )
            }
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("") { fold(it) + "\r\n" }
    }

    private fun escape(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n')
        .replace("\\", "\\\\").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,")

    private fun fold(line: String): String {
        val result = StringBuilder()
        var bytes = 0
        line.codePoints().forEach { codePoint ->
            val character = String(Character.toChars(codePoint))
            val size = character.toByteArray(Charsets.UTF_8).size
            if (bytes + size > 75) {
                result.append("\r\n ")
                bytes = 1
            }
            result.append(character)
            bytes += size
        }
        return result.toString()
    }
}
