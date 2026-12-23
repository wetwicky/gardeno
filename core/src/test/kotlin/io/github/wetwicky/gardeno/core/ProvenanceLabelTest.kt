package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import org.junit.jupiter.api.Test

/** US-APP-03 honesty criterion: statistic and period per date; a median is never called a 1991–2020 normal. */
class ProvenanceLabelTest {
    private fun provenance(statistic: FrostStatistic, period: Period) =
        FrostProvenance.Station("S", "STATION", statistic, period, "source", "v1", qualityCode = null)

    @Test
    fun `a median reads médiane and its period of record`() {
        ProvenanceLabel.of(provenance(FrostStatistic.MEDIAN, Period(1947, 2012, false))) shouldBe "médiane 1947–2012"
    }

    @Test
    fun `a 1991-2020 mean reads moyenne, normale 1991-2020`() {
        ProvenanceLabel.of(provenance(FrostStatistic.MEAN, Period.NORMAL_1991_2020)) shouldBe "moyenne, normale 1991–2020"
    }

    @Test
    fun `a median whose record is exactly 1991-2020 is still not a normal`() {
        val label = ProvenanceLabel.of(provenance(FrostStatistic.MEDIAN, Period(1991, 2020, true)))
        label shouldBe "médiane 1991–2020"
        label shouldNotContain "normale"
    }

    @Test
    fun `a mean outside the normal period shows its own years without the word normale`() {
        ProvenanceLabel.of(provenance(FrostStatistic.MEAN, Period(1981, 2010, false))) shouldBe "moyenne 1981–2010"
    }

    @Test
    fun `no median label of any fixture station says normale`() {
        val source = NearestStationFrostSource(Fixtures.stations())
        Fixtures.stations().stations.mapNotNull { source.suggestAt(it.lat, it.lon) }
            .flatMap { listOf(it.lastFrost, it.firstFrost) }
            .filter { it.provenance.statistic == FrostStatistic.MEDIAN }
            .forEach { ProvenanceLabel.of(it.provenance) shouldNotContain "normale" }
    }
}
