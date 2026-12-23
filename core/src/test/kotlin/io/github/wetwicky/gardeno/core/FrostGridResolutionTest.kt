package io.github.wetwicky.gardeno.core

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import java.time.MonthDay

class FrostGridResolutionTest {
    private val catalog = Fixtures.grid()
    private val source = GriddedFrostDateSource(catalog)

    @Test
    fun `coordinates resolve to the containing grid cell and round average day to nearest calendar day`() {
        val suggestion = source.suggestAt(50.0, -70.0).shouldNotBeNull()

        suggestion.lastFrost.date shouldBe MonthDay.of(5, 17)
        suggestion.firstFrost.date shouldBe MonthDay.of(10, 2)
        suggestion.lastFrost.provenance shouldBe FrostProvenance.Grid(
            statistic = FrostStatistic.MEAN,
            period = Period.NORMAL_1991_2020,
            source = catalog.source,
            datasetVersion = catalog.datasetVersion,
            resolutionKm = 10.0,
        )
    }

    @Test
    fun `a missing cell or a coordinate outside the bundled grid has no suggestion`() {
        source.suggestAt(49.91, -70.0).shouldBeNull()
        source.suggestAt(40.0, -70.0).shouldBeNull()
    }

    @Test
    fun `invalid raster dimensions fail when the asset is read`() {
        val broken = Fixtures.gridJson.replace("\"columns\": 2", "\"columns\": 3")
        shouldThrow<IllegalArgumentException> { FrostGridCatalog.fromJson(broken) }
    }
}

class GridFallbackFrostSourceTest {
    private val stations = NearestStationFrostSource(Fixtures.stations())
    private val grid = GriddedFrostDateSource(Fixtures.grid())
    private val source = GridFallbackFrostSource(stations, grid)

    @Test
    fun `a far place uses the grid estimate and keeps the nearest station available`() {
        val place = Fixtures.places().search("Lieu Fictif").first()
        val suggestion = source.suggestForPlace(place).shouldNotBeNull().shouldBeInstanceOf<FrostSuggestion.Grid>()

        suggestion.lastFrost.date shouldBe MonthDay.of(5, 17)
        suggestion.firstFrost.date shouldBe MonthDay.of(10, 2)
        (suggestion.stationDistanceKm!! in 222.3..222.5) shouldBe true
        suggestion.stationAlternative?.lastFrost?.provenance?.stationName shouldBe "STATION FICTIVE SANS MOYENNE"
        suggestion.stationAlternative?.lastFrost?.date shouldBe MonthDay.of(5, 20)
    }

    @Test
    fun `a nearby place keeps the nearest station recommendation`() {
        val place = Fixtures.places().search("Dorval").first()
        val suggestion = source.suggestForPlace(place).shouldNotBeNull().shouldBeInstanceOf<FrostSuggestion.Station>()

        suggestion.lastFrost.provenance.stationName shouldBe "MONTREAL TRUDEAU (AIRPORT)"
    }

    @Test
    fun `the gardener can accept the station alternative to a grid estimate`() {
        val service = GardenService(frostSource = source, places = Fixtures.places())
        val suggestion = service.suggestForPlace(Fixtures.places().search("Lieu Fictif").first()).shouldNotBeNull()
        service.acceptStationAlternative(suggestion)

        service.state.lastFrost shouldBe FrostDate.FromStation(
            MonthDay.of(5, 20),
            FrostProvenance.Station(
                stationId = "FIXTURE-NO-MEAN",
                stationName = "STATION FICTIVE SANS MOYENNE",
                statistic = FrostStatistic.MEDIAN,
                period = Period(1960, 2000, isNormal19912020 = false),
                source = Fixtures.stations().source,
                datasetVersion = "fixture-1",
                qualityCode = null,
            ),
        )
    }
}
