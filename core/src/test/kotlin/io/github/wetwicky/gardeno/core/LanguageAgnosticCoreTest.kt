package io.github.wetwicky.gardeno.core

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.MonthDay
import java.util.UUID

/** Language-agnostic domain types and formatters for calendar lines, rules, provenance, typed dates, and ICS export. */
class LanguageAgnosticCoreTest {

    @Test
    fun `TypedMonthDay parses valid day-month inputs and rejects invalid ones`() {
        TypedMonthDay.parse("29/04") shouldBe MonthDay.of(4, 29)
        TypedMonthDay.parse(" 1/5 ") shouldBe MonthDay.of(5, 1)
        TypedMonthDay.parse("29/02") shouldBe MonthDay.of(2, 29)
        TypedMonthDay.parse("31/02").shouldBeNull()
        TypedMonthDay.parse("32/01").shouldBeNull()
        TypedMonthDay.parse("01/13").shouldBeNull()
        TypedMonthDay.parse("avril").shouldBeNull()
        TypedMonthDay.parse("").shouldBeNull()
    }

    @Test
    fun `CalendarLines distinguishes single-day events from multi-day windows`() {
        val singleDay = PlantingEvent(
            crop = CropId("tomatoes"),
            method = PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST,
            step = Step.TRANSPLANT,
            start = LocalDate.of(2026, 6, 3),
            endInclusive = LocalDate.of(2026, 6, 3),
        )
        val lineSingle = CalendarLines.of(singleDay)
        lineSingle shouldBe CalendarLine(Step.TRANSPLANT, LocalDate.of(2026, 6, 3), LocalDate.of(2026, 6, 3))
        lineSingle.singleDay shouldBe true

        val window = PlantingEvent(
            crop = CropId("peas"),
            method = PlantingMethod.DIRECT_SOW,
            step = Step.SOW,
            start = LocalDate.of(2026, 4, 1),
            endInclusive = LocalDate.of(2026, 4, 29),
        )
        val lineWindow = CalendarLines.of(window)
        lineWindow shouldBe CalendarLine(Step.SOW, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 29))
        lineWindow.singleDay shouldBe false
    }

    @Test
    fun `ProvenanceText maps station and grid provenance to structured cases`() {
        val median = FrostProvenance.Station(
            stationId = "S1",
            stationName = "MONTREAL",
            statistic = FrostStatistic.MEDIAN,
            period = Period(1947, 2012, isNormal19912020 = false),
            source = "ECCC",
            datasetVersion = "1",
            qualityCode = null,
        )
        ProvenanceText.of(median) shouldBe ProvenanceText.Median(1947, 2012)

        val meanNormal = median.copy(
            statistic = FrostStatistic.MEAN,
            period = Period.NORMAL_1991_2020,
        )
        ProvenanceText.of(meanNormal) shouldBe ProvenanceText.MeanNormal1991To2020(1991, 2020)

        val meanOther = median.copy(
            statistic = FrostStatistic.MEAN,
            period = Period(1981, 2010, isNormal19912020 = false),
        )
        ProvenanceText.of(meanOther) shouldBe ProvenanceText.Mean(1981, 2010)
    }

    @Test
    fun `RuleStatements produces structured cases for every rule shape`() {
        val lf = FrostDate.Manual(MonthDay.of(4, 29))
        val ff = FrostDate.Manual(MonthDay.of(10, 14))
        val lfDate = LocalDate.of(2026, 4, 29)
        val ffDate = LocalDate.of(2026, 10, 14)

        RuleStatements.of(AppliedRule.FromFrost(Anchor.LAST_FROST, lfDate, lf, 0, 0)) shouldBe listOf(
            RuleStatement.OnAnchorDay(Anchor.LAST_FROST, lfDate),
        )

        RuleStatements.of(AppliedRule.FromFrost(Anchor.LAST_FROST, lfDate, lf, 35, 35)) shouldBe listOf(
            RuleStatement.SingleOffset(Anchor.LAST_FROST, lfDate, Offset(5, OffsetUnit.WEEK, Direction.AFTER)),
        )

        RuleStatements.of(AppliedRule.FromFrost(Anchor.FIRST_FROST, ffDate, ff, 0, 21)) shouldBe listOf(
            RuleStatement.FromAnchorToOffset(Anchor.FIRST_FROST, ffDate, Offset(3, OffsetUnit.WEEK, Direction.AFTER)),
        )

        RuleStatements.of(AppliedRule.FromFrost(Anchor.LAST_FROST, lfDate, lf, -28, 0)) shouldBe listOf(
            RuleStatement.FromOffsetToAnchor(Anchor.LAST_FROST, lfDate, Offset(4, OffsetUnit.WEEK, Direction.BEFORE)),
        )

        RuleStatements.of(AppliedRule.FromFrost(Anchor.LAST_FROST, lfDate, lf, 14, 28)) shouldBe listOf(
            RuleStatement.SameSideRange(
                Anchor.LAST_FROST,
                lfDate,
                Offset(2, OffsetUnit.WEEK, Direction.AFTER),
                Offset(4, OffsetUnit.WEEK, Direction.AFTER),
            ),
        )

        RuleStatements.of(AppliedRule.FromFrost(Anchor.LAST_FROST, lfDate, lf, -7, 7)) shouldBe listOf(
            RuleStatement.CrossAnchorRange(
                Anchor.LAST_FROST,
                lfDate,
                Offset(1, OffsetUnit.WEEK, Direction.BEFORE),
                Offset(1, OffsetUnit.WEEK, Direction.AFTER),
            ),
        )

        val transplantRule = AppliedRule.FromFrost(Anchor.LAST_FROST, lfDate, lf, 35, 35)
        val indoorRule = AppliedRule.BeforeTransplant(
            offsetDays = -42,
            transplantStart = LocalDate.of(2026, 6, 3),
            transplantIsWindow = false,
            transplantRule = transplantRule,
        )
        RuleStatements.of(indoorRule) shouldBe listOf(
            RuleStatement.BeforeTransplant(
                offset = Offset(6, OffsetUnit.WEEK, Direction.BEFORE),
                transplantStart = LocalDate.of(2026, 6, 3),
                transplantIsWindow = false,
            ),
            RuleStatement.TransplantRule(
                RuleStatement.SingleOffset(Anchor.LAST_FROST, lfDate, Offset(5, OffsetUnit.WEEK, Direction.AFTER)),
            ),
        )

        FrostOrigin.of(indoorRule) shouldBe FrostOrigin(Anchor.LAST_FROST, MonthDay.of(4, 29), lf)
    }

    @Test
    fun `Crop exposes hasTip and hasSuccessionAdvice flags matching the catalog`() {
        val withTips = CropCatalog.crops.filter { it.hasTip }.map { it.id.value }.toSet()
        withTips shouldBe setOf("strawberries", "raspberries", "rhubarb")

        val withSuccession = CropCatalog.crops.filter { it.hasSuccessionAdvice }.map { it.id.value }.toSet()
        withSuccession shouldBe setOf("spinach", "lettuce", "radish")
    }

    @Test
    fun `IcsExport uses IcsTextProvider for summary, description, and PRODID language tag`() {
        val service = GardenService()
        service.setSelection(setOf(CropId("tomatoes")))
        service.setManualFrostDates(MonthDay.of(4, 29), MonthDay.of(10, 14))
        val calendar = service.seasonCalendar(2026)

        val provider = object : IcsTextProvider {
            override fun summary(crop: CropId, step: Step): String = "${crop.value} - ${step.tag}"
            override fun description(method: PlantingMethod): String = method.name
            override val languageTag: String = "en"
        }

        val ics = IcsExport.generate(calendar, UUID.fromString("00000000-0000-0000-0000-000000000001"), provider)!!
        ics shouldContain "PRODID:-//Gardeno//Planting Calendar//EN\r\n"
        ics shouldContain "SUMMARY:tomatoes - transplant\r\n"
        ics shouldContain "DESCRIPTION:INDOOR_START_TRANSPLANT_AFTER_FROST\r\n"
    }
}
