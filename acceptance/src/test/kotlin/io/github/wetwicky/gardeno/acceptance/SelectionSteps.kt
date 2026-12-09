package io.github.wetwicky.gardeno.acceptance

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.GardenService
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain

class SelectionSteps {
    private lateinit var service: GardenService

    private fun names(list: String) = list.split(",", " and ").map { it.trim() }.filter { it.isNotEmpty() }
    private fun idOf(name: String) = service.catalog().single { it.name == name }.id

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
        service.garden().map { it.name } shouldContainExactly names(list)
    }

    @Then("{} is not in the garden")
    fun notInGarden(name: String) {
        service.garden().map { it.name } shouldNotContain name
    }
}
