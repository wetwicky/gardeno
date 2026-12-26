package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.IcsExport
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.time.MonthDay

class SelectionSteps {
    private lateinit var service: GardenService
    private var exported: String? = null

    private fun names(list: String) = list.split(",", " and ").map { it.trim() }.filter { it.isNotEmpty() }
    private fun idOf(name: String) = AcceptanceTestLabels.idOf(name)

    @Given("the catalog is visible and no crop is selected")
    fun catalogVisibleNothingSelected() {
        service = GardenService()
    }

    @When("the gardener selects {}")
    fun selects(list: String) = names(list).forEach { service.select(idOf(it)) }

    @When("the gardener deselects {}")
    fun deselects(list: String) = names(list).forEach { service.deselect(idOf(it)) }

    @Then("the garden contains exactly {}")
    fun gardenContainsExactly(list: String) {
        service.garden().map { AcceptanceTestLabels.nameOf(it.id) } shouldContainExactly names(list)
    }

    @Then("{} is not in the garden")
    fun notInGarden(name: String) {
        service.garden().map { AcceptanceTestLabels.nameOf(it.id) } shouldNotContain name
    }

    @When("the gardener exports the selected crops for last frost 29 April and first frost 14 October")
    fun exportSelection() {
        service.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        exported = IcsExport.generate(service.seasonCalendar(2026), service.gardenId, AcceptanceTestLabels.icsTextProvider)
    }

    @Then("the export contains Tomates and Ail but not Pois")
    fun exportContainsOnlySelectedCrops() {
        val text = requireNotNull(exported)
        text shouldContain "SUMMARY:Tomates"
        text shouldContain "SUMMARY:Ail"
        text shouldNotContain "SUMMARY:Pois"
    }
}
