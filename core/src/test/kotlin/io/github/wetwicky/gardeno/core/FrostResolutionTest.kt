package io.github.wetwicky.gardeno.core

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.MonthDay

/** US-APP-03, ADR 0002 and 0003: nearest complete station, median LF, mean FF, with per-date provenance. */
class FrostResolutionTest {
    private val catalog = Fixtures.stations()
    private val source = NearestStationFrostSource(catalog)

    @Test
    fun `a location near Dorval resolves to the Trudeau example, median LF and mean FF`() {
        val suggestion = source.suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON).shouldNotBeNull()

        suggestion.lastFrost.date shouldBe MonthDay.of(4, 29)
        suggestion.lastFrost.provenance.statistic shouldBe FrostStatistic.MEDIAN
        suggestion.lastFrost.provenance.period shouldBe Period(1947, 2012, isNormal19912020 = false)
        suggestion.firstFrost.date shouldBe MonthDay.of(10, 14)
        suggestion.firstFrost.provenance.statistic shouldBe FrostStatistic.MEAN
        suggestion.firstFrost.provenance.period shouldBe Period.NORMAL_1991_2020
        suggestion.firstFrost.provenance.qualityCode shouldBe "C"
        suggestion.lastFrost.provenance.stationName shouldBe "MONTREAL TRUDEAU (AIRPORT)"
        suggestion.lastFrost.provenance.source shouldBe catalog.source
        suggestion.lastFrost.provenance.datasetVersion shouldBe "fixture-1"
    }

    @Test
    fun `a nearer station without a first frost is skipped`() {
        catalog.nearest(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON).shouldNotBeNull().station.id shouldBe "FIXTURE-TRUDEAU"
    }

    @Test
    fun `suggestion reports the distance to the chosen complete station`() {
        val atStation = source.suggestAt(45.5, -73.7).shouldNotBeNull()
        atStation.distanceKm shouldBe 0.0

        val nearDorval = source.suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON).shouldNotBeNull()
        nearDorval.lastFrost.provenance.stationName shouldBe "MONTREAL TRUDEAU (AIRPORT)"
        (nearDorval.distanceKm in 6.7..6.9) shouldBe true
    }

    @Test
    fun `a place resolves through its own coordinates to the Jean Lesage example`() {
        // L'Ancienne-Lorette: with the real dataset too, its nearest station is Jean Lesage (1.3 km). Québec (Ville) is not.
        val ancienneLorette = Fixtures.places().search("Ancienne-Lorette").first()
        val suggestion = source.suggestForPlace(ancienneLorette).shouldNotBeNull()

        suggestion.lastFrost.date shouldBe MonthDay.of(5, 11)
        suggestion.firstFrost.date shouldBe MonthDay.of(10, 5)
        suggestion.firstFrost.provenance.stationName shouldBe "QUEBEC JEAN LESAGE (AIRPORT)"
    }

    @Test
    fun `FF falls back to the period-of-record median when the station has no mean`() {
        val suggestion = source.suggestAt(48.0, -70.0).shouldNotBeNull()
        suggestion.firstFrost.date shouldBe MonthDay.of(9, 20)
        suggestion.firstFrost.provenance.statistic shouldBe FrostStatistic.MEDIAN
        suggestion.firstFrost.provenance.period shouldBe Period(1960, 2000, isNormal19912020 = false)
        suggestion.firstFrost.provenance.qualityCode.shouldBeNull()
    }

    @Test
    fun `LF falls back to the 1991-2020 mean when the station has no median`() {
        val suggestion = source.suggestAt(47.0, -75.0).shouldNotBeNull()
        suggestion.lastFrost.date shouldBe MonthDay.of(5, 15)
        suggestion.lastFrost.provenance.statistic shouldBe FrostStatistic.MEAN
        suggestion.lastFrost.provenance.period shouldBe Period.NORMAL_1991_2020
    }

    @Test
    fun `a station with both statistics gives the median for LF and the 1991-2020 mean for FF (ADR 0002)`() {
        // An invented station (far from every other fixture station) whose median and mean differ for both dates.
        val suggestion = source.suggestAt(44.0, -79.0).shouldNotBeNull()

        suggestion.lastFrost.date shouldBe MonthDay.of(5, 2)
        suggestion.lastFrost.provenance.statistic shouldBe FrostStatistic.MEDIAN
        suggestion.lastFrost.provenance.period shouldBe Period(1951, 2010, isNormal19912020 = false)
        suggestion.firstFrost.date shouldBe MonthDay.of(10, 3)
        suggestion.firstFrost.provenance.statistic shouldBe FrostStatistic.MEAN
        suggestion.firstFrost.provenance.period shouldBe Period.NORMAL_1991_2020
        suggestion.firstFrost.provenance.stationName shouldBe "STATION FICTIVE MÉDIANE ET MOYENNE"
    }

    @Test
    fun `no station data means no suggestion`() {
        val empty = NearestStationFrostSource(FrostStationCatalog(emptyList(), source = "none", datasetVersion = "none"))
        empty.suggestAt(45.0, -73.0).shouldBeNull()
    }

    @Test
    fun `a malformed date in the asset fails loudly`() {
        val broken = Fixtures.stationsJson.replace("\"04-29\"", "\"Apr 29\"")
        shouldThrow<IllegalArgumentException> { FrostStationCatalog.fromJson(broken) }
    }

    @Test
    fun `distance is the great-circle distance in km`() {
        // Two invented points one degree of latitude apart: about 111 km.
        haversineKm(45.0, -73.0, 46.0, -73.0).toInt() shouldBe 111
    }
}
