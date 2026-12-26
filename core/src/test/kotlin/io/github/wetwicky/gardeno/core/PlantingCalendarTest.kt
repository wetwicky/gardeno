package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.MonthDay

/** Sowing and planting dates calculated from frost dates (ADR 0007 arithmetic). */
class PlantingCalendarTest {
    private val referenceCrops = listOf("peas", "radish", "green-beans", "strawberries", "tomatoes", "garlic")

    private fun service(lastFrost: MonthDay, firstFrost: MonthDay, crops: List<String> = referenceCrops) = GardenService().apply {
        crops.forEach { select(CropId(it)) }
        setManualFrost(lastFrost, firstFrost)
    }

    private fun GardenService.lines(season: Int = 2026): Map<String, List<CalendarLine>> =
        calendar(season).shouldNotBeNull().associate { dates -> dates.crop.id.value to dates.events.map(CalendarLines::of) }

    @Test
    fun `radishes, spinach, and lettuce carry succession advice flags`() {
        val radishes = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("radish"))
            .calendar(2026).shouldNotBeNull().single()
        radishes.events.map(CalendarLines::of) shouldBe listOf(
            CalendarLine(Step.SOW, LocalDate.of(2026, 4, 29), LocalDate.of(2026, 5, 6)),
        )
        radishes.crop.hasSuccessionAdvice shouldBe true

        val spinach = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("spinach"))
            .calendar(2026).shouldNotBeNull().single()
        spinach.events.map(CalendarLines::of) shouldBe listOf(
            CalendarLine(Step.SOW, LocalDate.of(2026, 4, 8), LocalDate.of(2026, 5, 6)),
        )
        spinach.crop.hasSuccessionAdvice shouldBe true

        val lettuce = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("lettuce"))
            .calendar(2026).shouldNotBeNull().single()
        lettuce.crop.hasSuccessionAdvice shouldBe true
    }

    @Test
    fun `last frost 29 April and first frost 14 October produce expected windows`() {
        service(MonthDay.of(4, 29), MonthDay.of(10, 14)).lines() shouldBe mapOf(
            "garlic" to listOf(CalendarLine(Step.PLANT, LocalDate.of(2026, 10, 14), LocalDate.of(2026, 11, 4))),
            "strawberries" to listOf(CalendarLine(Step.PLANT, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 15))),
            "green-beans" to listOf(CalendarLine(Step.SOW, LocalDate.of(2026, 5, 13), LocalDate.of(2026, 5, 27))),
            "peas" to listOf(CalendarLine(Step.SOW, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 29))),
            "radish" to listOf(CalendarLine(Step.SOW, LocalDate.of(2026, 4, 29), LocalDate.of(2026, 5, 6))),
            "tomatoes" to listOf(
                CalendarLine(Step.INDOOR_START, LocalDate.of(2026, 4, 22), LocalDate.of(2026, 4, 22)),
                CalendarLine(Step.TRANSPLANT, LocalDate.of(2026, 6, 3), LocalDate.of(2026, 6, 3)),
            ),
        )
    }

    @Test
    fun `last frost 11 May and first frost 5 October shift every window`() {
        service(MonthDay.of(5, 11), MonthDay.of(10, 5)).lines() shouldBe mapOf(
            "garlic" to listOf(CalendarLine(Step.PLANT, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 26))),
            "strawberries" to listOf(CalendarLine(Step.PLANT, LocalDate.of(2026, 4, 13), LocalDate.of(2026, 4, 27))),
            "green-beans" to listOf(CalendarLine(Step.SOW, LocalDate.of(2026, 5, 25), LocalDate.of(2026, 6, 8))),
            "peas" to listOf(CalendarLine(Step.SOW, LocalDate.of(2026, 4, 13), LocalDate.of(2026, 5, 11))),
            "radish" to listOf(CalendarLine(Step.SOW, LocalDate.of(2026, 5, 11), LocalDate.of(2026, 5, 18))),
            "tomatoes" to listOf(
                CalendarLine(Step.INDOOR_START, LocalDate.of(2026, 5, 4), LocalDate.of(2026, 5, 4)),
                CalendarLine(Step.TRANSPLANT, LocalDate.of(2026, 6, 15), LocalDate.of(2026, 6, 15)),
            ),
        )
    }

    @Test
    fun `calendar is null until both frost dates are set`() {
        val garden = GardenService().apply { select(CropId("tomatoes")) }
        garden.calendar(2026).shouldBeNull()
    }

    @Test
    fun `a crop without windows stays in the calendar with an empty event list`() {
        val custom = Crop(CropId("custom"), listOf(PlantingMethod.DIRECT_SOW), "Custom")
        val garden = GardenService(catalog = listOf(custom)).apply {
            select(custom.id)
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        val dates = garden.calendar(2026).shouldNotBeNull().single()
        dates.crop.id shouldBe custom.id
        dates.events shouldContainExactly emptyList()
    }

    @Test
    fun `perennial crops with tips expose hasTip true`() {
        val catalog = GardenService().catalog().associateBy { it.id.value }
        catalog.getValue("strawberries").hasTip shouldBe true
        catalog.getValue("raspberries").hasTip shouldBe true
        catalog.getValue("rhubarb").hasTip shouldBe true
        catalog.getValue("tomatoes").hasTip shouldBe false
    }
}
