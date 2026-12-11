package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.MonthDay

/** US-APP-04: sowing and planting dates from the garden's frost dates (official MVP examples, ADR 0007 arithmetic). */
class PlantingCalendarTest {
    private val storyCrops = listOf("Pois", "Radis", "Haricots verts", "Fraises", "Tomates", "Ail")

    private fun service(lastFrost: MonthDay, firstFrost: MonthDay, crops: List<String> = storyCrops) = GardenService().apply {
        crops.forEach { name -> select(catalog().single { it.name == name }.id) }
        setManualFrost(lastFrost, firstFrost)
    }

    private fun GardenService.lines(season: Int = 2026): Map<String, List<String>> =
        calendar(season).shouldNotBeNull().associate { dates -> dates.crop.name to dates.events.map(CalendarText::line) }

    @Test
    fun `last frost 29 April and first frost 14 October give the official MVP examples`() {
        service(MonthDay.of(4, 29), MonthDay.of(10, 14)).lines() shouldBe mapOf(
            "Ail" to listOf("Plantation : du 14 octobre au 4 novembre"),
            "Fraises" to listOf("Plantation : du 1er avril au 15 avril"),
            "Haricots verts" to listOf("Semis : du 13 mai au 27 mai"),
            "Pois" to listOf("Semis : du 1er avril au 29 avril"),
            "Radis" to listOf("Semis : du 29 avril au 6 mai"),
            "Tomates" to listOf("Semis à l'intérieur : le 22 avril", "Repiquage : le 3 juin"),
        )
    }

    @Test
    fun `last frost 11 May and first frost 5 October move the tomatoes and the garlic`() {
        val lines = service(MonthDay.of(5, 11), MonthDay.of(10, 5)).lines()
        lines["Tomates"] shouldBe listOf("Semis à l'intérieur : le 4 mai", "Repiquage : le 15 juin")
        lines["Ail"] shouldBe listOf("Plantation : du 5 octobre au 26 octobre")
    }

    @Test
    fun `garlic follows first frost only, never last frost`() {
        val early = service(MonthDay.of(4, 1), MonthDay.of(10, 14), listOf("Ail")).lines()
        val late = service(MonthDay.of(6, 1), MonthDay.of(10, 14), listOf("Ail")).lines()
        early shouldBe late
    }

    @Test
    fun `events are real dates of the season, start and end inclusive`() {
        val tomatoes = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("Tomates")).calendar(2027).shouldNotBeNull().single()
        tomatoes.events.map { Triple(it.step, it.start, it.endInclusive) } shouldContainExactly listOf(
            Triple(Step.INDOOR_START, LocalDate.of(2027, 4, 22), LocalDate.of(2027, 4, 22)),
            Triple(Step.TRANSPLANT, LocalDate.of(2027, 6, 3), LocalDate.of(2027, 6, 3)),
        )
        tomatoes.events.map { it.method }.toSet() shouldBe setOf(PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST)
    }

    @Test
    fun `events come out in date order whatever order the windows are declared in`() {
        val tomatoes = CropCatalog.crops.single { it.name == "Tomates" }
        val reversed = tomatoes.copy(windows = tomatoes.windows.reversed())
        CalendarCalculator.events(reversed, MonthDay.of(4, 29), MonthDay.of(10, 14), 2026).map { it.step } shouldContainExactly
            listOf(Step.INDOOR_START, Step.TRANSPLANT)
    }

    @Test
    fun `only the selected crops are in the calendar, in catalog order`() {
        val service = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("Tomates", "Pois", "Ail"))
        service.calendar(2026).shouldNotBeNull().map { it.crop.name } shouldContainExactly listOf("Ail", "Pois", "Tomates")
    }

    @Test
    fun `there is no calendar until both frost dates are set`() {
        val service = GardenService().apply { select(CropId("tomatoes")) }
        service.calendar(2026).shouldBeNull()
    }

    @Test
    fun `a selected crop without date rules yet is listed with no events`() {
        val carrots = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("Carottes")).calendar(2026).shouldNotBeNull().single()
        carrots.crop.name shouldBe "Carottes"
        carrots.events shouldBe emptyList()
    }

    @Test
    fun `typed dates win over an accepted suggestion in the crop calculations`() {
        val service = GardenService(frostSource = NearestStationFrostSource(Fixtures.stations()), places = Fixtures.places()).apply {
            select(CropId("tomatoes"))
            acceptSuggestion(suggestForPlace(searchPlaces("L'Ancienne-Lorette").first()).shouldNotBeNull())
        }
        service.lines()["Tomates"] shouldBe listOf("Semis à l'intérieur : le 4 mai", "Repiquage : le 15 juin")

        service.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        service.lines()["Tomates"] shouldBe listOf("Semis à l'intérieur : le 22 avril", "Repiquage : le 3 juin")
    }

    @Test
    fun `each date reads its crop, its method and its day`() {
        val tomatoes = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("Tomates")).calendar(2026).shouldNotBeNull().single()
        CalendarText.describe(tomatoes.crop, tomatoes.events.last()) shouldBe
            "Tomates — Semis à l'intérieur, puis repiquage après le gel — Repiquage : le 3 juin"
    }

    @Test
    fun `strawberries carry the bed tip and no yearly sowing`() {
        val strawberries = GardenService().catalog().single { it.name == "Fraises" }
        strawberries.tip shouldBe
            "Pour établir ou renouveler une fraisière, pas un semis annuel. La plantation d'automne n'est pas recommandée."
        strawberries.windows.map { it.step } shouldContainExactly listOf(Step.PLANT)
    }
}
