package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.CalendarText
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropCatalog
import io.github.wetwicky.gardeno.core.CropDates
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.PlantingMethod
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarSteps {
    /** Built here: every catalog crop has date windows, so none can stand for one whose windows are not in the app yet. */
    private val noDates = Crop(CropId("crop-without-dates"), "Culture sans dates", listOf(PlantingMethod.DIRECT_SOW), "none")
    private val service = GardenService(
        catalog = CropCatalog.crops + noDates,
        frostSource = NearestStationFrostSource(Fixtures.stations()),
        places = Fixtures.places(),
    )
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

    @Given("the gardener has also selected the other crops of the catalog")
    fun hasSelectedTheWholeCatalog() = CropCatalog.crops.forEach { service.select(it.id) }

    @Given("the gardener has also selected a crop whose dates are not in the app yet")
    fun hasSelectedACropWithoutDates() = service.select(noDates.id)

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

    @Then("each crop reads, in date order:")
    fun cropsRead(rows: List<List<String>>) = rows.groupBy { (crop) -> crop }.forEach { (crop, lines) ->
        val dates = dates(crop)
        dates.events.map { CalendarText.describe(dates.crop, it) } shouldContainExactly lines.map { (_, method, line) -> "$crop — $method — $line" }
    }

    @Then("the crop whose dates are not in the app yet is in the calendar, with no dates")
    fun cropWithoutDatesIsListed() {
        dates(noDates.name).events shouldBe emptyList()
    }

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
