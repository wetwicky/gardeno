package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.MonthDay

/** US-APP-28: why one calendar line has its dates (Archie design §3, PO answers F1–F3). LF 29 April, FF 14 October, 2026. */
class DateExplanationTest {
    private val lastFrost = FrostDate.Manual(MonthDay.of(4, 29))
    private val firstFrost = FrostDate.Manual(MonthDay.of(10, 14))

    private fun timeline(season: Int = 2026, crops: List<Crop> = CropCatalog.crops, last: FrostDate = lastFrost, first: FrostDate = firstFrost) =
        SeasonCalendarModel.layout(
            crops.map { CropDates(it, CalendarCalculator.events(it, last.date, first.date, season)) },
            season,
        )

    private fun explain(barId: String, season: Int = 2026, last: FrostDate = lastFrost, first: FrostDate = firstFrost): DateExplanation {
        val calendar = timeline(season, last = last, first = first)
        val row = calendar.rows.single { r -> r.bars.any { it.id == barId } }
        return DateExplanations.explain(row, row.bars.single { it.id == barId }, season, last, first)
    }

    private fun rules(barId: String, season: Int = 2026) = ExplanationText.rule(explain(barId, season).rule)

    @Test
    fun `the tomato transplant shows its dates in words, its rule and the Fouine row`() {
        val explanation = explain("tomatoes:transplant")

        explanation.barId shouldBe "tomatoes:transplant"
        explanation.cropName shouldBe "Tomates"
        explanation.methodLabel shouldBe "Semis à l'intérieur, puis repiquage après le gel"
        explanation.datesInWords shouldBe "Repiquage : le 3 juin"
        ExplanationText.rule(explanation.rule) shouldContainExactly listOf("Dernier gel 29 avril + 5 semaines")
        explanation.fouineRow shouldBe "Tomatoes"
        ExplanationText.source(explanation.fouineRow) shouldBe
            "Rapport de recherche de Fouine, 22 novembre 2026, section 3, ligne « Tomatoes »."
    }

    @Test
    fun `every window of the 30 crops has the rule text of the design table`() {
        val expected = mapOf(
            "garlic:plant" to listOf("Du premier gel, 14 octobre, à 3 semaines après"),
            "eggplants:indoor-start" to listOf("8 semaines avant le repiquage du 3 juin", "Repiquage : dernier gel 29 avril + 5 semaines"),
            "eggplants:transplant" to listOf("Dernier gel 29 avril + 5 semaines"),
            "beets:sow" to listOf("Du dernier gel, 29 avril, à 1 semaine après"),
            "broccoli:indoor-start" to listOf("4 semaines avant le repiquage du 13 mai", "Repiquage : dernier gel 29 avril + 2 semaines"),
            "broccoli:transplant" to listOf("Dernier gel 29 avril + 2 semaines"),
            "carrots:sow" to listOf("De 1 semaine avant à 1 semaine après le dernier gel, 29 avril"),
            "ground-cherries:indoor-start" to listOf("6 semaines avant le repiquage du 3 juin", "Repiquage : dernier gel 29 avril + 5 semaines"),
            "cauliflower:indoor-start" to listOf("6 semaines avant le repiquage du 13 mai", "Repiquage : dernier gel 29 avril + 2 semaines"),
            "cabbage:indoor-start" to listOf("5 semaines avant le repiquage du 13 mai", "Repiquage : dernier gel 29 avril + 2 semaines"),
            "brussels-sprouts:transplant" to listOf("Dernier gel 29 avril + 2 semaines"),
            "pumpkins:indoor-start" to listOf("Dernier gel 29 avril + 1 semaine"),
            "zucchini:transplant" to listOf("Dernier gel 29 avril + 5 semaines"),
            "cucumbers:sow" to listOf("Dernier gel 29 avril + 5 semaines"),
            "spinach:sow" to listOf("De 3 semaines avant à 1 semaine après le dernier gel, 29 avril"),
            "fava-beans:sow" to listOf("De 2 semaines avant le dernier gel, 29 avril, au dernier gel"),
            "strawberries:plant" to listOf("De 4 semaines à 2 semaines avant le dernier gel, 29 avril"),
            "raspberries:plant" to listOf("De 4 semaines à 2 semaines avant le dernier gel, 29 avril"),
            "rhubarb:plant" to listOf("De 4 semaines à 2 semaines avant le dernier gel, 29 avril"),
            "green-beans:sow" to listOf("De 2 semaines à 4 semaines après le dernier gel, 29 avril"),
            "lettuce:indoor-start" to listOf("Dernier gel 29 avril − 2 semaines"),
            "lettuce:transplant" to listOf("Dernier gel 29 avril + 3 semaines"),
            "lettuce:sow" to listOf("Du dernier gel, 29 avril, à 1 semaine après"),
            "corn:sow" to listOf("De 1 semaine à 4 semaines après le dernier gel, 29 avril"),
            "turnips:sow" to listOf("De 2 semaines avant à 1 semaine après le dernier gel, 29 avril"),
            "onions:indoor-start" to listOf("8 semaines avant le début du repiquage, le 29 avril", "Repiquage : du dernier gel, 29 avril, à 1 semaine après"),
            "leeks:transplant" to listOf("Du dernier gel, 29 avril, à 1 semaine après"),
            "peas:sow" to listOf("De 4 semaines avant le dernier gel, 29 avril, au dernier gel"),
            "potatoes:plant" to listOf("De 2 semaines avant à 2 semaines après le dernier gel, 29 avril"),
            "radish:sow" to listOf("Du dernier gel, 29 avril, à 1 semaine après"),
            "tomatoes:indoor-start" to listOf("6 semaines avant le repiquage du 3 juin", "Repiquage : dernier gel 29 avril + 5 semaines"),
            "cherry-tomatoes:indoor-start" to listOf("6 semaines avant le repiquage du 3 juin", "Repiquage : dernier gel 29 avril + 5 semaines"),
        )
        expected.forEach { (barId, text) -> rules(barId) shouldBe text }

        // Every bar of every crop is explained, and the table above covers each distinct rule shape.
        timeline().rows.flatMap { it.bars }.forEach { bar -> rules(bar.id).isNotEmpty() shouldBe true }
    }

    @Test
    fun `a window starting on the frost day and a single day on the frost day read in words, not with a sign`() {
        rules("onions:indoor-start")[1] shouldBe "Repiquage : du dernier gel, 29 avril, à 1 semaine après"
        ExplanationText.rule(AppliedRule.FromFrost(Anchor.LAST_FROST, lastFrost.date.atYear(2026), lastFrost, 0, 0)) shouldContainExactly
            listOf("Le jour du dernier gel, 29 avril")
    }

    @Test
    fun `an offset that is not whole weeks is written in days`() {
        ExplanationText.rule(AppliedRule.FromFrost(Anchor.LAST_FROST, lastFrost.date.atYear(2026), lastFrost, 10, 10)) shouldContainExactly
            listOf("Dernier gel 29 avril + 10 jours")
    }

    @Test
    fun `garlic with first frost 5 October`() {
        val fifth = FrostDate.Manual(MonthDay.of(10, 5))
        val explanation = explain("garlic:plant", first = fifth)

        explanation.datesInWords shouldBe "Plantation : du 5 octobre au 26 octobre"
        ExplanationText.rule(explanation.rule) shouldContainExactly listOf("Du premier gel, 5 octobre, à 3 semaines après")
    }

    @Test
    fun `the dates in words are the calendar line of the bar, for every bar of every crop`() {
        val calendar = timeline()
        calendar.rows.forEach { row ->
            row.bars.forEach { bar ->
                DateExplanations.explain(row, bar, 2026, lastFrost, firstFrost).datesInWords shouldBe CalendarText.line(bar.event)
            }
        }
    }

    @Test
    fun `applying the rule offsets to its anchor gives the dates of the event, for every window`() {
        val calendar = timeline()
        calendar.rows.forEach { row ->
            row.bars.forEach { bar ->
                val rule = DateExplanations.explain(row, bar, 2026, lastFrost, firstFrost).rule
                val (anchor, from, to) = when (rule) {
                    is AppliedRule.FromFrost -> Triple(rule.anchorDate, rule.fromDays, rule.toDays)
                    is AppliedRule.BeforeTransplant -> Triple(rule.transplantStart, rule.offsetDays, rule.offsetDays)
                }
                anchor.plusDays(from.toLong()) shouldBe bar.event.start
                anchor.plusDays(to.toLong()) shouldBe bar.event.endInclusive
            }
        }
    }

    @Test
    fun `method and step identify one window of each crop, so the rule lookup is never ambiguous`() {
        CropCatalog.crops.forEach { crop ->
            crop.windows.map { it.method to it.step }.distinct().size shouldBe crop.windows.size
        }
    }

    @Test
    fun `every offset of the catalog is a whole number of weeks`() {
        CropCatalog.crops.flatMap { it.windows }.forEach { rule ->
            (rule.fromDays % 7) shouldBe 0
            (rule.toDays % 7) shouldBe 0
        }
    }

    @Test
    fun `the frost origin says whether the date was typed or comes from a station`() {
        ExplanationText.frostOrigin(explain("tomatoes:transplant").rule) shouldBe "Dernier gel : 29 avril — date entrée"
        ExplanationText.frostOrigin(explain("garlic:plant").rule) shouldBe "Premier gel : 14 octobre — date entrée"

        val station = FrostProvenance.Station(
            "S1", "MONTREAL TRUDEAU (AIRPORT)", FrostStatistic.MEDIAN, Period(1947, 2012, false), "eccc", "v1", null,
        )
        val fromStation = explain("tomatoes:indoor-start", last = FrostDate.FromStation(MonthDay.of(4, 29), station))
        ExplanationText.frostOrigin(fromStation.rule) shouldBe
            "Dernier gel : 29 avril — médiane 1947–2012, station MONTREAL TRUDEAU (AIRPORT)"
    }

    @Test
    fun `the next season keeps the rule text and shows its own dates`() {
        val explanation = explain("tomatoes:transplant", season = 2027)

        explanation.datesInWords shouldBe "Repiquage : le 3 juin"
        ExplanationText.rule(explanation.rule) shouldContainExactly listOf("Dernier gel 29 avril + 5 semaines")
        (explanation.rule as AppliedRule.FromFrost).anchorDate.year shouldBe 2027
    }

    @Test
    fun `a blank Fouine row shows that the source is not given`() {
        ExplanationText.source("") shouldBe "Source non indiquée."
        CropCatalog.crops.forEach { it.fouineRow.isNotBlank() shouldBe true }
    }

    @Test
    fun `the source note is the static French note approved by the PO`() {
        ExplanationText.SOURCE_NOTE shouldBe "Repères généraux pour le Québec (confiance moyenne) : ajustez selon votre microclimat."
    }
}
