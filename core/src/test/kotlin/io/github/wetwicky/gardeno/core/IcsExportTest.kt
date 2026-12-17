package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.jupiter.api.Test
import java.time.MonthDay

class IcsExportTest {
    @Test
    fun `export contains selected crops and inclusive planting windows as all-day events`() {
        val garden = GardenService().apply {
            listOf("Tomates", "Ail").forEach { name -> select(catalog().single { it.name == name }.id) }
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }

        val ics = requireNotNull(IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId))

        ics shouldContain "BEGIN:VCALENDAR\r\n"
        ics shouldContain "DTSTART;VALUE=DATE:20260422\r\n"
        ics shouldContain "DTSTART;VALUE=DATE:20260603\r\n"
        ics shouldContain "DTSTART;VALUE=DATE:20261014\r\n"
        ics shouldContain "DTEND;VALUE=DATE:20261105\r\n"
        ics shouldNotContain "Pois"
        ics shouldNotContain "RRULE"
        ics.split("BEGIN:VEVENT").size - 1 shouldBe 3
    }

    @Test
    fun `export requires selected crops and frost dates`() {
        val garden = GardenService()
        IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId).shouldBeNull()
        garden.select(CropId("tomatoes"))
        IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId).shouldBeNull()
    }

    @Test
    fun `events retain identifiers across season exports`() {
        val garden = GardenService().apply {
            select(CropId("tomatoes"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        fun ids(year: Int) = requireNotNull(IcsExport.generate(garden.seasonCalendar(year), garden.gardenId))
            .lineSequence().filter { it.startsWith("UID:") }.toList()

        ids(2026) shouldBe ids(2027)
        ids(2026).distinct().size shouldBe 2
        val otherGarden = GardenService().apply {
            select(CropId("tomatoes"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        val otherIds = requireNotNull(IcsExport.generate(otherGarden.seasonCalendar(2026), otherGarden.gardenId))
            .lineSequence().filter { it.startsWith("UID:") }.toList()
        otherIds shouldNotBe ids(2026)
    }

    @Test
    fun `text is escaped and folded without splitting UTF-8 characters`() {
        val crop = Crop(
            CropId("example"), "É".repeat(38) + ", test;\r\nnext\\line", listOf(PlantingMethod.DIRECT_SOW), "test",
            listOf(WindowRule(PlantingMethod.DIRECT_SOW, Step.SOW, Anchor.LAST_FROST, 0, 0)),
        )
        val garden = GardenService(catalog = listOf(crop)).apply {
            select(crop.id)
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        val text = requireNotNull(IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId))
        text.split("\r\n").all { it.toByteArray(Charsets.UTF_8).size <= 75 }.shouldBeTrue()
        text.replace("\r\n ", "") shouldContain "SUMMARY:${"É".repeat(38)}\\, test\\;\\nnext\\\\line"
    }
}
