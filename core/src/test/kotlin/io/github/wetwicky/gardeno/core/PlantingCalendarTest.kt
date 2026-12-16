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

    @Test
    fun `radishes show succession advice alongside their first frost-relative window`() {
        val radishes = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("Radis"))
            .calendar(2026).shouldNotBeNull().single()

        radishes.events.map(CalendarText::line) shouldBe listOf("Semis : du 29 avril au 6 mai")
        radishes.crop.successionAdvice shouldBe
            "Semer toutes les 2 semaines jusqu'à la mi-juin, puis de nouveau de la fin août au début septembre."
    }

    @Test
    fun `spinach shows its first window and the recommended succession rhythm`() {
        val spinach = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("Épinards"))
            .calendar(2026).shouldNotBeNull().single()

        spinach.events.map(CalendarText::line) shouldBe listOf("Semis : du 8 avril au 6 mai")
        spinach.crop.successionAdvice shouldBe
            "Semer toutes les 2 à 3 semaines jusqu'à la mi-juin, puis de nouveau à la mi-août."
    }

    @Test
    fun `lettuce recommends sowing every two weeks`() {
        val lettuce = service(MonthDay.of(4, 29), MonthDay.of(10, 14), listOf("Laitue"))
            .calendar(2026).shouldNotBeNull().single()

        lettuce.crop.successionAdvice shouldBe "Semer toutes les 2 semaines."
    }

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
    fun `last frost 29 April gives the example dates of the PO table for the other 24 crops`() {
        val indoorThenOut = listOf("Semis à l'intérieur : le 6 mai", "Repiquage : le 3 juin", "Semis : le 3 juin")
        val expected = mapOf(
            "Aubergines" to listOf("Semis à l'intérieur : le 8 avril", "Repiquage : le 3 juin"),
            "Betteraves" to listOf("Semis : du 29 avril au 6 mai"),
            "Brocoli" to listOf("Semis à l'intérieur : le 15 avril", "Repiquage : le 13 mai"),
            "Carottes" to listOf("Semis : du 22 avril au 6 mai"),
            "Cerises de terre" to listOf("Semis à l'intérieur : le 22 avril", "Repiquage : le 3 juin"),
            "Chou-fleur" to listOf("Semis à l'intérieur : le 1er avril", "Repiquage : le 13 mai"),
            "Choux" to listOf("Semis à l'intérieur : le 8 avril", "Repiquage : le 13 mai"),
            "Choux de Bruxelles" to listOf("Semis à l'intérieur : le 1er avril", "Repiquage : le 13 mai"),
            "Citrouilles" to indoorThenOut,
            "Concombres" to indoorThenOut,
            "Courges" to indoorThenOut,
            "Courgettes" to indoorThenOut,
            "Épinards" to listOf("Semis : du 8 avril au 6 mai"),
            "Fèves" to listOf("Semis : du 15 avril au 29 avril"),
            "Framboises" to listOf("Plantation : du 1er avril au 15 avril"),
            "Laitue" to listOf("Semis à l'intérieur : le 15 avril", "Semis : du 29 avril au 6 mai", "Repiquage : le 20 mai"),
            "Maïs" to listOf("Semis : du 6 mai au 27 mai"),
            "Navets" to listOf("Semis : du 15 avril au 6 mai"),
            "Oignons" to listOf("Semis à l'intérieur : le 4 mars", "Repiquage : du 29 avril au 6 mai"),
            "Poireaux" to listOf("Semis à l'intérieur : le 4 mars", "Repiquage : du 29 avril au 6 mai"),
            "Poivrons" to listOf("Semis à l'intérieur : le 8 avril", "Repiquage : le 3 juin"),
            "Pommes de terre" to listOf("Plantation : du 15 avril au 13 mai"),
            "Rhubarbe" to listOf("Plantation : du 1er avril au 15 avril"),
            "Tomates cerises" to listOf("Semis à l'intérieur : le 22 avril", "Repiquage : le 3 juin"),
        )
        service(MonthDay.of(4, 29), MonthDay.of(10, 14), expected.keys.toList()).lines() shouldBe expected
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
        val noDates = Crop(CropId("crop-without-dates"), "Culture sans dates", listOf(PlantingMethod.DIRECT_SOW), "none")
        val service = GardenService(catalog = listOf(noDates)).apply {
            select(noDates.id)
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        service.calendar(2026).shouldNotBeNull().single() shouldBe CropDates(noDates, emptyList())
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
    fun `each step has the kebab-case tag of the date lines`() {
        Step.entries.map { it.tag } shouldContainExactly listOf("sow", "indoor-start", "transplant", "plant")
    }

    @Test
    fun `strawberries carry the bed tip and no yearly sowing`() {
        val strawberries = GardenService().catalog().single { it.name == "Fraises" }
        strawberries.tip shouldBe
            "Pour établir ou renouveler une fraisière, pas un semis annuel. La plantation d'automne n'est pas recommandée."
        strawberries.windows.map { it.step } shouldContainExactly listOf(Step.PLANT)
    }

    @Test
    fun `raspberries and rhubarb carry the tip PO gave and no yearly sowing`() {
        val catalog = GardenService().catalog()
        val raspberries = catalog.single { it.name == "Framboises" }
        val rhubarb = catalog.single { it.name == "Rhubarbe" }
        raspberries.tip shouldBe "Pour établir ou renouveler une plantation de framboisiers, pas un semis annuel."
        rhubarb.tip shouldBe
            "Pour établir ou renouveler une plantation de rhubarbe à partir de couronnes ou de divisions, pas un semis annuel."
        raspberries.windows.map { it.step } shouldContainExactly listOf(Step.PLANT)
        rhubarb.windows.map { it.step } shouldContainExactly listOf(Step.PLANT)
    }
}
