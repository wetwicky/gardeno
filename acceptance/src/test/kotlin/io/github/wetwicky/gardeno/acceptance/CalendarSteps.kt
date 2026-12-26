package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropCatalog
import io.github.wetwicky.gardeno.core.CropDates
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.PlantingMethod
import io.github.wetwicky.gardeno.core.SeasonCalendar
import io.github.wetwicky.gardeno.core.SeasonPreview
import io.github.wetwicky.gardeno.core.currentSeason
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarSteps {
    /** Built here: every catalog crop has date windows, so none can stand for one whose windows are not in the app yet. */
    private val noDates = Crop(CropId("crop-without-dates"), listOf(PlantingMethod.DIRECT_SOW), "none")
    private val service = GardenService(
        catalog = CropCatalog.crops + noDates,
        frostSource = NearestStationFrostSource(Fixtures.stations()),
        places = Fixtures.places(),
    )
    private var calendar: List<CropDates> = emptyList()
    private var clock = Clock { LocalDate.of(SEASON, 3, 15) }
    private var preview = SeasonPreview(clock)
    private var gardenBeforePreview = service.state
    private var seasonCalendar: SeasonCalendar = SeasonCalendar.NoCrop(SEASON)

    private fun names(list: String) = list.split(",", " and ").map { it.trim() }.filter { it.isNotEmpty() }
    private fun monthDay(text: String) = MonthDay.parse(text.trim(), DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))
    private fun day(text: String) = LocalDate.parse(text.trim(), DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
    private fun timeline() = seasonCalendar.shouldBeInstanceOf<SeasonCalendar.Timeline>()
    private fun bar(id: String) = timeline().rows.flatMap { it.bars }.single { it.id == id }
    private fun dates(crop: String) = calendar.single { it.crop.id == AcceptanceTestLabels.idOf(crop) }

    private fun reads(crop: String, method: String, vararg lines: String) {
        val dates = dates(crop)
        dates.events.map { AcceptanceTestLabels.describe(dates.crop, it) } shouldContainExactly lines.map { "$crop — $method — $it" }
    }

    @Given("the gardener has selected {}")
    fun hasSelected(list: String) = names(list).forEach { name -> service.select(AcceptanceTestLabels.idOf(name)) }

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

    @Given("^today is (\\d{1,2} \\w+ \\d{4}) in America/Toronto$")
    fun todayIs(date: String) {
        val today = day(date)
        clock = Clock { today }
        preview = SeasonPreview(clock)
    }

    @Given("they have opened the calendar in the app")
    @When("they open the calendar in the app")
    @When("they return to the calendar")
    fun openTimeline() {
        preview.refresh()
        seasonCalendar = service.seasonCalendar(preview.season)
    }

    @When("they preview the next season")
    fun previewNextSeason() {
        gardenBeforePreview = service.state
        preview.next()
        seasonCalendar = service.seasonCalendar(preview.season)
    }

    @When("they return to the current season")
    fun returnToCurrentSeason() {
        preview.current()
        seasonCalendar = service.seasonCalendar(preview.season)
    }

    @Then("the saved garden is unchanged")
    fun savedGardenIsUnchanged() {
        service.state shouldBe gardenBeforePreview
    }

    @When("the gardener removes {word} and selects {word}")
    fun swapCrops(removed: String, added: String) {
        service.deselect(AcceptanceTestLabels.idOf(removed))
        service.select(AcceptanceTestLabels.idOf(added))
    }

    @Then("the calendar draws exactly these bars:")
    fun showsBars(rows: List<List<String>>) {
        val season = timeline().season
        timeline().rows.flatMap { it.bars }.map { Triple(it.id, it.event.start, it.event.endInclusive) } shouldContainExactlyInAnyOrder
            rows.map { (id, start, end) -> Triple(id, monthDay(start).atYear(season), monthDay(end).atYear(season)) }
    }

    @Then("the bar {word} covers {int} days")
    fun barCovers(id: String, days: Int) {
        bar(id).lengthDays shouldBe days
    }

    @Then("the calendar has no row for {word}")
    fun noRowFor(crop: String) {
        timeline().rows.map { AcceptanceTestLabels.nameOf(it.crop.id) } shouldNotContain crop
    }

    @Then("the calendar is empty and asks to select at least one crop")
    fun emptyCalendar() {
        seasonCalendar shouldBe SeasonCalendar.NoCrop(currentSeason(clock))
    }

    @Then("the calendar shows the {int} season")
    fun showsSeason(season: Int) {
        timeline().season shouldBe season
    }

    @Then("the bar {word} is on {}")
    fun barOn(id: String, date: String) {
        bar(id).event.start shouldBe day(date)
        bar(id).event.endInclusive shouldBe day(date)
    }

    @Then("the bar {word} runs from {} to {}")
    fun barRuns(id: String, start: String, end: String) {
        bar(id).event.start shouldBe day(start)
        bar(id).event.endInclusive shouldBe day(end)
    }

    @Then("the calendar shows succession advice for {word}:")
    fun successionAdvice(crop: String, advice: String) {
        advice.isNotBlank() shouldBe true
        timeline().rows.single { it.crop.id == AcceptanceTestLabels.idOf(crop) }.crop.hasSuccessionAdvice shouldBe true
    }

    @Then("the calendar shows no succession advice for {word}")
    fun noSuccessionAdvice(crop: String) {
        timeline().rows.single { it.crop.id == AcceptanceTestLabels.idOf(crop) }.crop.hasSuccessionAdvice shouldBe false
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
        dates.events.map { AcceptanceTestLabels.describe(dates.crop, it) } shouldContainExactly lines.map { (_, method, line) -> "$crop — $method — $line" }
    }

    @Then("the crop whose dates are not in the app yet is in the calendar, with no dates")
    fun cropWithoutDatesIsListed() {
        dates("Culture sans dates").events shouldBe emptyList()
    }

    @Then("{word} shows the tip {string}")
    fun showsTip(crop: String, tip: String) {
        tip.isNotBlank() shouldBe true
        dates(crop).crop.hasTip shouldBe true
    }

    @Then("the calendar shows exactly {}")
    fun showsExactly(list: String) {
        calendar.map { AcceptanceTestLabels.nameOf(it.crop.id) } shouldContainExactly names(list)
    }

    @Then("{word} is not in the calendar")
    fun notInCalendar(crop: String) {
        calendar.map { AcceptanceTestLabels.nameOf(it.crop.id) } shouldNotContain crop
    }

    private companion object {
        const val SEASON = 2026
    }
}
