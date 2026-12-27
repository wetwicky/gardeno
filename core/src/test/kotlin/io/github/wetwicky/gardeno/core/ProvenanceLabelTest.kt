package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** Provenance classification: statistic and period per date; a median is never classified as a 1991–2020 normal. */
class ProvenanceLabelTest {
    private fun provenance(statistic: FrostStatistic, period: Period) =
        FrostProvenance.Station("S", "STATION", statistic, period, "source", "v1", qualityCode = null)

    @Test
    fun `a median resolves to ProvenanceText Median with its period of record`() {
        val p = provenance(FrostStatistic.MEDIAN, Period(1947, 2012, isNormal19912020 = false))
        ProvenanceText.of(p) shouldBe ProvenanceText.Median(1947, 2012)
    }

    @Test
    fun `a 1991-2020 mean resolves to MeanNormal1991To2020`() {
        val p = provenance(FrostStatistic.MEAN, Period.NORMAL_1991_2020)
        ProvenanceText.of(p) shouldBe ProvenanceText.MeanNormal1991To2020(1991, 2020)
    }

    @Test
    fun `a non-normal mean resolves to Mean with its period`() {
        val p = provenance(FrostStatistic.MEAN, Period(1981, 2010, isNormal19912020 = false))
        ProvenanceText.of(p) shouldBe ProvenanceText.Mean(1981, 2010)
    }

    @Test
    fun `a median covering 1991-2020 is still classified as Median, not a normal`() {
        val p = provenance(FrostStatistic.MEDIAN, Period(1991, 2020, isNormal19912020 = false))
        ProvenanceText.of(p) shouldBe ProvenanceText.Median(1991, 2020)
    }
}
