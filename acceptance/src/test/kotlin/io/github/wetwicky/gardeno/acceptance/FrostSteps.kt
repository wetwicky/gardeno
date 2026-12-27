package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.Coordinates
import io.github.wetwicky.gardeno.core.FrostDate
import io.github.wetwicky.gardeno.core.FrostStatistic
import io.github.wetwicky.gardeno.core.FrostSuggestion
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.GriddedFrostDateSource
import io.github.wetwicky.gardeno.core.GridFallbackFrostSource
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.LocationProvider
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.Period
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

class FrostSteps {
    private lateinit var service: GardenService
    private var suggestion: FrostSuggestion? = null

    /** A fake one-shot location near Dorval; never anyone's real coordinates. */
    private val nearDorval = LocationProvider { onResult -> onResult(Coordinates(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)) }

    private fun monthDay(text: String): MonthDay =
        MonthDay.parse(text.trim(), DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))

    private fun stationSuggestion() = suggestion.shouldNotBeNull().shouldBeInstanceOf<FrostSuggestion.Station>()

    private fun suggestForLocation() = service.suggestFromLocation(nearDorval) { suggestion = it }

    private fun suggestForPlace(name: String) {
        suggestion = service.suggestForPlace(service.searchPlaces(name).first())
    }

    @Given("the frost data holds the story example stations")
    fun storyExampleStations() {
        service = GardenService(frostSource = NearestStationFrostSource(Fixtures.stations()), places = Fixtures.places())
    }

    @Given("the frost data includes the AAFC grid and station catalog")
    fun aafcGridAndStations() {
        val stations = NearestStationFrostSource(Fixtures.stations())
        val grid = GriddedFrostDateSource(Fixtures.grid())
        service = GardenService(frostSource = GridFallbackFrostSource(stations, grid), places = Fixtures.places())
    }

    @Given("the frost service resolves my current location to Montréal Trudeau")
    fun locationResolvesToTrudeau() {
        suggestForLocation()
        stationSuggestion().lastFrost.provenance.stationName shouldBe "MONTREAL TRUDEAU (AIRPORT)"
    }

    @Given("the gardener chooses the place {string}, which resolves to Québec Jean Lesage")
    fun placeResolvesToJeanLesage(name: String) {
        suggestForPlace(name)
        stationSuggestion().lastFrost.provenance.stationName shouldBe "QUEBEC JEAN LESAGE (AIRPORT)"
    }

    @Given("suggested dates are shown for the place {string}")
    fun suggestionForPlace(name: String) {
        suggestForPlace(name)
        suggestion.shouldNotBeNull()
    }

    @Given("suggested dates are shown for my current location")
    fun suggestionForLocation() {
        suggestForLocation()
        suggestion.shouldNotBeNull()
    }

    @When("the gardener accepts the suggested dates")
    @When("they confirm that place")
    fun accept() = service.acceptSuggestion(suggestion.shouldNotBeNull())

    @When("the gardener types last frost = {} and first frost = {}")
    fun types(lastFrost: String, firstFrost: String) = service.setManualFrost(monthDay(lastFrost), monthDay(firstFrost))

    @When("the app shows the suggestion")
    fun showsSuggestion() {
        suggestion.shouldNotBeNull()
    }

    @Then("the suggestion is a 10 km AAFC grid mean for 1991 through 2020")
    fun gridMeanPeriodAndResolution() {
        val grid = suggestion.shouldNotBeNull().shouldBeInstanceOf<FrostSuggestion.Grid>()
        grid.lastFrost.provenance.statistic shouldBe FrostStatistic.MEAN
        grid.lastFrost.provenance.period shouldBe Period.NORMAL_1991_2020
        grid.lastFrost.provenance.resolutionKm shouldBe 10.0
    }

    @Then("the nearest station remains available as an alternative beyond 75 km")
    fun stationAlternative() {
        val grid = suggestion.shouldNotBeNull().shouldBeInstanceOf<FrostSuggestion.Grid>()
        (grid.stationDistanceKm.shouldNotBeNull() > 75.0) shouldBe true
        grid.stationAlternative.shouldNotBeNull()
    }

    @When("the gardener chooses the station alternative")
    fun chooseStationAlternative() = service.acceptStationAlternative(suggestion.shouldNotBeNull())

    @Then("both suggested frost dates retain station provenance")
    fun acceptedDatesAreStationDates() {
        service.state.lastFrost.shouldNotBeNull().shouldBeInstanceOf<FrostDate.FromStation>()
        service.state.firstFrost.shouldNotBeNull().shouldBeInstanceOf<FrostDate.FromStation>()
    }

    @Then("the garden uses last frost = {} and first frost = {}")
    fun gardenUses(lastFrost: String, firstFrost: String) {
        service.state.lastFrost.shouldNotBeNull().date shouldBe monthDay(lastFrost)
        service.state.firstFrost.shouldNotBeNull().date shouldBe monthDay(firstFrost)
    }

    @Then("both frost dates are typed dates, with no station, statistic or zone")
    fun typedDates() {
        service.state.lastFrost.shouldBeInstanceOf<FrostDate.Manual>()
        service.state.firstFrost.shouldBeInstanceOf<FrostDate.Manual>()
    }

    @Then("it shows the station {string}")
    fun showsStation(name: String) {
        stationSuggestion().lastFrost.provenance.stationName shouldBe name
        stationSuggestion().firstFrost.provenance.stationName shouldBe name
    }

    @Then("the station is between {double} and {double} km away")
    fun stationDistance(min: Double, max: Double) {
        (stationSuggestion().distanceKm in min..max) shouldBe true
    }

    @Then("last frost reads {string}")
    fun lastFrostReads(text: String) {
        val lastFrost = suggestion!!.lastFrost
        "${AcceptanceTestLabels.formatFrenchMonthDay(lastFrost.date)} — ${AcceptanceTestLabels.provenanceText(lastFrost.provenance)}" shouldBe text
    }

    @Then("first frost reads {string}")
    fun firstFrostReads(text: String) {
        val firstFrost = suggestion!!.firstFrost
        "${AcceptanceTestLabels.formatFrenchMonthDay(firstFrost.date)} — ${AcceptanceTestLabels.provenanceText(firstFrost.provenance)}" shouldBe text
    }

    @Then("no date labelled as a median is called a {string} normal")
    fun medianNeverNormal(period: String) {
        listOf(suggestion!!.lastFrost, suggestion!!.firstFrost)
            .filter { it.provenance.statistic == FrostStatistic.MEDIAN }
            .forEach {
                AcceptanceTestLabels.provenanceText(it.provenance) shouldNotContain "normale"
                if (it.provenance.period.firstYear != 1991) AcceptanceTestLabels.provenanceText(it.provenance) shouldNotContain period
            }
    }
}
