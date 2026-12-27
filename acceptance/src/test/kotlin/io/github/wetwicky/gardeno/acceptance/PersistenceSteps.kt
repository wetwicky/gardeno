package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.DataStoreGardenRepository
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.Step
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.io.File
import java.nio.file.Files
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Uses the real DataStore adapter on a temp garden.json; a restart creates a new repository and service on it. */
class PersistenceSteps {
    private val dir: File = Files.createTempDirectory("gardeno-persistence").toFile()
    private var repository = DataStoreGardenRepository(File(dir, "datastore/garden.json"))
    private var service = open()

    private fun open() = GardenService(frostSource = NearestStationFrostSource(Fixtures.stations()), places = Fixtures.places(), repository = repository)
    private fun names(list: String) = list.split(",", " and ").map { it.trim() }.filter { it.isNotEmpty() }
    private fun idOf(name: String) = AcceptanceTestLabels.idOf(name)
    private fun monthDay(text: String) = MonthDay.parse(text.trim(), DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))
    private fun day(text: String) = monthDay(text).atYear(SEASON)

    private fun tomatoTransplant() = service.calendar(SEASON)!!
        .single { it.crop.id == AcceptanceTestLabels.idOf("Tomates") }.events.single { it.step == Step.TRANSPLANT }.start

    @After
    fun closeTheFile() {
        repository.close()
        dir.deleteRecursively()
    }

    @Given("a saved garden where the gardener selected {}")
    fun savedGardenWith(list: String) = names(list).forEach { service.select(idOf(it)) }

    @Given("they set last frost to {} and first frost to {}")
    fun setFrost(lastFrost: String, firstFrost: String) = service.setManualFrost(monthDay(lastFrost), monthDay(firstFrost))

    @Given("they see a tomato transplant on {}")
    @Then("the tomato transplant is still {}")
    @Then("the tomato transplant is now {}")
    fun tomatoTransplantOn(date: String) {
        tomatoTransplant() shouldBe day(date)
    }

    @When("they close the app and open it again without changing anything")
    fun restart() {
        repository.close()
        repository = DataStoreGardenRepository(File(dir, "datastore/garden.json"))
        service = open()
    }

    @When("they change last frost to {}")
    fun changeLastFrost(date: String) = service.setManualFrost(monthDay(date), service.state.firstFrost!!.date)

    @When("they deselect {}")
    fun deselect(name: String) = service.deselect(idOf(name))

    @Then("{} are still selected")
    fun stillSelected(list: String) {
        service.garden().map { AcceptanceTestLabels.nameOf(it.id) }.sorted() shouldContainExactly names(list).sorted()
    }

    @Then("the frost dates are still {} and {}")
    fun frostStill(lastFrost: String, firstFrost: String) {
        service.state.lastFrost!!.date shouldBe monthDay(lastFrost)
        service.state.firstFrost!!.date shouldBe monthDay(firstFrost)
    }

    @Then("the garden calendar shows only {}")
    fun calendarShowsOnly(list: String) {
        service.calendar(SEASON)!!.map { AcceptanceTestLabels.nameOf(it.crop.id) } shouldContainExactly names(list)
    }

    private companion object {
        const val SEASON = 2026
    }
}
