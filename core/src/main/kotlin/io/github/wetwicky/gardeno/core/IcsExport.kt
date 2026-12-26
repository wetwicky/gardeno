package io.github.wetwicky.gardeno.core

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/** Supplies localized event text and language tag for ICS calendar export. */
interface IcsTextProvider {
    fun summary(crop: CropId, step: Step): String
    fun description(method: PlantingMethod): String
    val languageTag: String
}

/** Exports the same bars shown in the selected season, without yearly recurrence. */
object IcsExport {
    fun generate(calendar: SeasonCalendar, gardenId: UUID): String? {
        val timeline = calendar as? SeasonCalendar.Timeline ?: return null
        val names = timeline.rows.associate { it.crop.id to it.crop.name }
        return generate(
            calendar = calendar,
            gardenId = gardenId,
            text = object : IcsTextProvider {
                override fun summary(crop: CropId, step: Step): String = "${names.getValue(crop)} — ${step.label}"
                override fun description(method: PlantingMethod): String = method.label
                override val languageTag: String = "FR"
            },
        )
    }

    fun generate(calendar: SeasonCalendar, gardenId: UUID, text: IcsTextProvider): String? {
        val timeline = calendar as? SeasonCalendar.Timeline ?: return null
        if (timeline.rows.none { it.bars.isNotEmpty() }) return null
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(Instant.now())
        val prodIdLang = text.languageTag.uppercase(Locale.ROOT)
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Gardeno//Planting Calendar//$prodIdLang", "CALSCALE:GREGORIAN")
        timeline.rows.forEach { row ->
            row.bars.forEach { bar ->
                lines += listOf(
                    "BEGIN:VEVENT",
                    "UID:$gardenId:${bar.id}@gardeno",
                    "DTSTAMP:$stamp",
                    "DTSTART;VALUE=DATE:${bar.event.start.format(DateTimeFormatter.BASIC_ISO_DATE)}",
                    "DTEND;VALUE=DATE:${bar.event.endInclusive.plusDays(1).format(DateTimeFormatter.BASIC_ISO_DATE)}",
                    "SUMMARY:${escape(text.summary(row.crop.id, bar.event.step))}",
                    "DESCRIPTION:${escape(text.description(bar.event.method))}",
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
