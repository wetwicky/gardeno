package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.CalendarText
import io.github.wetwicky.gardeno.core.CropDates
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarSteps {
    private val service = GardenService(frostSource = NearestStationFrostSource(Fixtures.stations()), places = Fixtures.places())
    private var calendar: List<CropDates> = emptyList()

    private fun names(list: String) = list.split(",", " and ").map { it.trim() }.filter { it.isNotEmpty() }
    private fun monthDay(text: String) = MonthDay.parse(text.trim(), DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))
    private fun dates(crop: String) = calendar.single { it.crop.name == crop }

    private fun reads(crop: String, method: String, vararg lines: String) {
        val dates = dates(crop)
        dates.events.map { CalendarText.describe(dates.crop, it) } shouldContainExactly lines.map { "$crop — $method — $it" }
    }

    @Given("the gardener has selected {}")
    fun hasSelected(list: String) = names(list).forEach { name -> service.select(service.catalog().single { it.name == name }.id) }

    @Given("last frost = {} and first frost = {}")
    @When("the frost dates change to last frost = {} and first frost = {}")
    @When("the gardener then types their own dates, last frost = {} and first frost = {}")
    fun frostDates(lastFrost: String, firstFrost: String) = service.setManualFrost(monthDay(lastFrost), monthDay(firstFrost))

    @Given("the garden uses the suggested dates of the place {string}")
    fun suggestedDatesOf(place: String) =
        service.acceptSuggestion(service.suggestForPlace(service.searchPlaces(place).first()).shouldNotBeNull())

    @Given("they have opened their garden calendar")
    @When("they open their garden calendar")
    fun open() {
        calendar = service.calendar(SEASON).shouldNotBeNull()
    }

    @Then("{word} \\({}) reads {string}")
    fun cropReads(crop: String, method: String, line: String) = reads(crop, method, line)

    @Then("Haricots verts \\({}) reads {string}")
    fun greenBeansRead(method: String, line: String) = reads("Haricots verts", method, line)

    @Then("{word} \\({}) reads {string} then {string}")
    fun cropReadsTwo(crop: String, method: String, first: String, second: String) = reads(crop, method, first, second)

    @Then("{word} shows the tip {string}")
    fun showsTip(crop: String, tip: String) {
        dates(crop).crop.tip shouldBe tip
    }

    @Then("the calendar shows exactly {}")
    fun showsExactly(list: String) {
        calendar.map { it.crop.name } shouldContainExactly names(list)
    }

    @Then("{word} is not in the calendar")
    fun notInCalendar(crop: String) {
        calendar.map { it.crop.name } shouldNotContain crop
    }

    private companion object {
        const val SEASON = 2026
    }
}
