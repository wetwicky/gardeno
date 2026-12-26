package io.github.wetwicky.gardeno.core

import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.jupiter.api.Test
import java.time.MonthDay

class IcsExportTest {
    private val stubText = object : IcsTextProvider {
        override fun summary(crop: CropId, step: Step): String = "${crop.value} — ${step.tag}"
        override fun description(method: PlantingMethod): String = method.name
        override val languageTag: String = "en"
    }

    @Test
    fun `export contains selected crops and inclusive planting windows as all-day events`() {
        val garden = GardenService().apply {
            listOf("tomatoes", "garlic").forEach { select(CropId(it)) }
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }

        val ics = requireNotNull(IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId, stubText))

        ics shouldContain "BEGIN:VCALENDAR\r\n"
        ics shouldContain "PRODID:-//Gardeno//Planting Calendar//EN\r\n"
        ics shouldContain "DTSTART;VALUE=DATE:20260422\r\n"
        ics shouldContain "DTSTART;VALUE=DATE:20260603\r\n"
        ics shouldContain "DTSTART;VALUE=DATE:20261014\r\n"
        ics shouldContain "DTEND;VALUE=DATE:20261105\r\n"
        ics shouldContain "SUMMARY:tomatoes — transplant\r\n"
        ics shouldNotContain "peas"
        ics shouldNotContain "RRULE"
        ics.split("BEGIN:VEVENT").size - 1 shouldBe 3
    }

    @Test
    fun `export requires selected crops and frost dates`() {
        val garden = GardenService()
        IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId, stubText).shouldBeNull()
        garden.select(CropId("tomatoes"))
        IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId, stubText).shouldBeNull()
    }

    @Test
    fun `UIDs are stable across re-exports for the same garden and differ across gardens`() {
        val garden = GardenService().apply {
            select(CropId("tomatoes"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        fun ids(year: Int) = requireNotNull(IcsExport.generate(garden.seasonCalendar(year), garden.gardenId, stubText))
            .lineSequence().filter { it.startsWith("UID:") }.toList()

        ids(2026) shouldBe ids(2026)
        ids(2026) shouldBe ids(2027)

        val otherGarden = GardenService().apply {
            select(CropId("tomatoes"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        val otherIds = requireNotNull(IcsExport.generate(otherGarden.seasonCalendar(2026), otherGarden.gardenId, stubText))
            .lineSequence().filter { it.startsWith("UID:") }.toList()
        ids(2026) shouldNotBe otherIds
    }

    @Test
    fun `text is escaped and folded without splitting UTF-8 characters`() {
        val specialCrop = Crop(
            id = CropId("special"),
            methods = listOf(PlantingMethod.DIRECT_SOW),
            sourceRow = "Special",
            windows = listOf(WindowRule(PlantingMethod.DIRECT_SOW, Step.SOW, Anchor.LAST_FROST, 0, 0)),
        )
        val garden = GardenService(catalog = listOf(specialCrop)).apply {
            select(specialCrop.id)
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        val specialText = object : IcsTextProvider {
            override fun summary(crop: CropId, step: Step): String = "Épinards, été; hiver\\printemps — " + "é".repeat(40)
            override fun description(method: PlantingMethod): String = "Ligne 1\nLigne 2, suite; fin"
            override val languageTag: String = "fr"
        }

        val text = requireNotNull(IcsExport.generate(garden.seasonCalendar(2026), garden.gardenId, specialText))

        text shouldContain "PRODID:-//Gardeno//Planting Calendar//FR\r\n"
        text shouldContain """Épinards\, été\; hiver\\printemps"""
        text shouldContain """DESCRIPTION:Ligne 1\nLigne 2\, suite\; fin""" + "\r\n"
        text.split("\r\n").all { it.toByteArray(Charsets.UTF_8).size <= 75 }.shouldBeTrue()
    }
}
