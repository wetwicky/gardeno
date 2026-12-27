package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.MonthDay

/** Date explanation rules and structured statements. LF 29 April, FF 14 October, 2026. */
class DateExplanationTest {
    private val lastFrost = FrostDate.Manual(MonthDay.of(4, 29))
    private val firstFrost = FrostDate.Manual(MonthDay.of(10, 14))
    private val lf2026 = LocalDate.of(2026, 4, 29)
    private val ff2026 = LocalDate.of(2026, 10, 14)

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

    private fun statements(barId: String, season: Int = 2026) = RuleStatements.of(explain(barId, season).rule)

    @Test
    fun `the tomato transplant exposes its structured crop, method, calendar line, rule, and source row`() {
        val explanation = explain("tomatoes:transplant")

        explanation.barId shouldBe "tomatoes:transplant"
        explanation.crop shouldBe CropId("tomatoes")
        explanation.method shouldBe PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST
        explanation.line shouldBe CalendarLine(Step.TRANSPLANT, LocalDate.of(2026, 6, 3), LocalDate.of(2026, 6, 3))
        RuleStatements.of(explanation.rule) shouldContainExactly listOf(
            RuleStatement.SingleOffset(Anchor.LAST_FROST, lf2026, Offset(5, OffsetUnit.WEEK, Direction.AFTER)),
        )
        explanation.sourceRow shouldBe "Tomatoes"
    }

    @Test
    fun `every window shape produces the expected structured RuleStatement cases`() {
        statements("garlic:plant") shouldContainExactly listOf(
            RuleStatement.FromAnchorToOffset(Anchor.FIRST_FROST, ff2026, Offset(3, OffsetUnit.WEEK, Direction.AFTER)),
        )
        statements("eggplants:indoor-start") shouldContainExactly listOf(
            RuleStatement.BeforeTransplant(Offset(8, OffsetUnit.WEEK, Direction.BEFORE), LocalDate.of(2026, 6, 3), transplantIsWindow = false),
            RuleStatement.TransplantRule(RuleStatement.SingleOffset(Anchor.LAST_FROST, lf2026, Offset(5, OffsetUnit.WEEK, Direction.AFTER))),
        )
        statements("onions:indoor-start") shouldContainExactly listOf(
            RuleStatement.BeforeTransplant(Offset(8, OffsetUnit.WEEK, Direction.BEFORE), lf2026, transplantIsWindow = true),
            RuleStatement.TransplantRule(RuleStatement.FromAnchorToOffset(Anchor.LAST_FROST, lf2026, Offset(1, OffsetUnit.WEEK, Direction.AFTER))),
        )
        statements("beets:sow") shouldContainExactly listOf(
            RuleStatement.FromAnchorToOffset(Anchor.LAST_FROST, lf2026, Offset(1, OffsetUnit.WEEK, Direction.AFTER)),
        )
        statements("carrots:sow") shouldContainExactly listOf(
            RuleStatement.CrossAnchorRange(
                Anchor.LAST_FROST,
                lf2026,
                Offset(1, OffsetUnit.WEEK, Direction.BEFORE),
                Offset(1, OffsetUnit.WEEK, Direction.AFTER),
            ),
        )
        statements("fava-beans:sow") shouldContainExactly listOf(
            RuleStatement.FromOffsetToAnchor(Anchor.LAST_FROST, lf2026, Offset(2, OffsetUnit.WEEK, Direction.BEFORE)),
        )
        statements("strawberries:plant") shouldContainExactly listOf(
            RuleStatement.SameSideRange(
                Anchor.LAST_FROST,
                lf2026,
                Offset(4, OffsetUnit.WEEK, Direction.BEFORE),
                Offset(2, OffsetUnit.WEEK, Direction.BEFORE),
            ),
        )
        statements("green-beans:sow") shouldContainExactly listOf(
            RuleStatement.SameSideRange(
                Anchor.LAST_FROST,
                lf2026,
                Offset(2, OffsetUnit.WEEK, Direction.AFTER),
                Offset(4, OffsetUnit.WEEK, Direction.AFTER),
            ),
        )
    }

    @Test
    fun `next season shifts the anchor date to the displayed season`() {
        val explanation = explain("tomatoes:transplant", season = 2027)
        RuleStatements.of(explanation.rule) shouldContainExactly listOf(
            RuleStatement.SingleOffset(Anchor.LAST_FROST, LocalDate.of(2027, 4, 29), Offset(5, OffsetUnit.WEEK, Direction.AFTER)),
        )
    }

    @Test
    fun `FrostOrigin preserves manual, station, and grid provenance`() {
        val station = FrostDate.FromStation(
            MonthDay.of(4, 29),
            FrostProvenance.Station("S", "MONTREAL TRUDEAU (AIRPORT)", FrostStatistic.MEDIAN, Period(1947, 2012, false), "ECCC", "1", null),
        )
        val explanation = explain("tomatoes:indoor-start", last = station)
        FrostOrigin.of(explanation.rule) shouldBe FrostOrigin(Anchor.LAST_FROST, MonthDay.of(4, 29), station)
    }

    @Test
    fun `every catalog crop has a non-blank source row`() {
        CropCatalog.crops.forEach { it.sourceRow.isNotBlank() shouldBe true }
    }

    @Test
    fun `day offsets that are not multiples of 7 use OffsetUnit DAY`() {
        val rule = AppliedRule.FromFrost(Anchor.LAST_FROST, lf2026, lastFrost, 1, 1)
        RuleStatements.of(rule) shouldContainExactly listOf(
            RuleStatement.SingleOffset(Anchor.LAST_FROST, lf2026, Offset(1, OffsetUnit.DAY, Direction.AFTER)),
        )
    }
}
