package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.MonthDay

/** US-APP-09: the Calendrier is a season timeline with one bar per planting window (ADR 0008). */
class SeasonCalendarTest {
    private fun service(vararg crops: String, catalog: List<Crop> = CropCatalog.crops) = GardenService(catalog = catalog).apply {
        crops.forEach { name -> select(catalog().single { it.name == name }.id) }
    }

    private fun GardenService.timeline(season: Int = 2026) = seasonCalendar(season).shouldBeInstanceOf<SeasonCalendar.Timeline>()
    private fun SeasonCalendar.Timeline.bar(id: String) = rows.flatMap { it.bars }.single { it.id == id }

    @Test
    fun `garlic 14 October to 4 November is one bar of 22 days, and the tomato days are one-day bars`() {
        val timeline = service("Tomates", "Ail").apply { setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14)) }.timeline()

        timeline.rows.map { it.crop.name } shouldContainExactly listOf("Ail", "Tomates")
        timeline.rows.flatMap { it.bars }.map { it.id } shouldContainExactly listOf("garlic:plant", "tomatoes:indoor-start", "tomatoes:transplant")
        timeline.firstDay shouldBe LocalDate.of(2026, 2, 1)
        timeline.lastDay shouldBe LocalDate.of(2026, 11, 30)
        timeline.days shouldBe 303
        with(timeline.bar("garlic:plant")) {
            startIndex shouldBe 255
            lengthDays shouldBe 22
            event.endInclusive shouldBe LocalDate.of(2026, 11, 4)
        }
        with(timeline.bar("tomatoes:indoor-start")) {
            event.start shouldBe LocalDate.of(2026, 4, 22)
            lengthDays shouldBe 1
        }
        timeline.bar("tomatoes:transplant").event.start shouldBe LocalDate.of(2026, 6, 3)
    }

    @Test
    fun `peas 1 to 29 April is one bar covering every day of the window`() {
        val bar = service("Pois").apply { setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14)) }.timeline().bar("peas:sow")

        bar.startIndex shouldBe 59
        bar.lengthDays shouldBe 29
    }

    @Test
    fun `a later window with the same step gets the suffix 2, then 3, in date order`() {
        val radish = Crop(
            CropId("radish"), "Radis", listOf(PlantingMethod.DIRECT_SOW), "test",
            windows = listOf(28, 0, 14).map { WindowRule(PlantingMethod.DIRECT_SOW, Step.SOW, Anchor.LAST_FROST, it, it + 7) },
        )
        val timeline = service("Radis", catalog = listOf(radish)).apply { setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14)) }.timeline()

        timeline.rows.single().bars.map { it.id to it.event.start } shouldContainExactly listOf(
            "radish:sow" to LocalDate.of(2026, 4, 29),
            "radish:sow:2" to LocalDate.of(2026, 5, 13),
            "radish:sow:3" to LocalDate.of(2026, 5, 27),
        )
    }

    @Test
    fun `an unusual first frost spills the axis into the next year, and the window stays one bar`() {
        val timeline = service("Ail").apply { setManualFrost(MonthDay.of(4, 29), MonthDay.of(12, 20)) }.timeline()

        timeline.lastDay shouldBe LocalDate.of(2027, 1, 31)
        timeline.bar("garlic:plant").lengthDays shouldBe 22
    }

    @Test
    fun `the 2027 season places the same crops on 2027 days`() {
        val timeline = service("Tomates").apply { setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14)) }.timeline(2027)

        timeline.season shouldBe 2027
        timeline.bar("tomatoes:transplant").event.start shouldBe LocalDate.of(2027, 6, 3)
    }

    @Test
    fun `no crop selected is an empty calendar that asks for a crop, even before frost dates`() {
        GardenService().seasonCalendar(2026) shouldBe SeasonCalendar.NoCrop(2026)
    }

    @Test
    fun `crops without frost dates ask for frost dates`() {
        service("Tomates").seasonCalendar(2026) shouldBe SeasonCalendar.NoFrostDates(2026)
    }

    @Test
    fun `a selected crop with no date rule keeps its row, with no bar`() {
        val noDates = Crop(CropId("crop-without-dates"), "Culture sans dates", listOf(PlantingMethod.DIRECT_SOW), "none")
        val timeline = service("Culture sans dates", catalog = listOf(noDates)).apply { setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14)) }.timeline()

        timeline.rows.single().bars shouldBe emptyList()
        timeline.firstDay shouldBe LocalDate.of(2026, 2, 1)
        timeline.lastDay shouldBe LocalDate.of(2026, 2, 28)
    }
}
