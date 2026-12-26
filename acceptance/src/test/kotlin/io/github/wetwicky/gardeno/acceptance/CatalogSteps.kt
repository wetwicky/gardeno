package io.github.wetwicky.gardeno.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.GardenService
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly

class CatalogSteps {
    private lateinit var service: GardenService
    private var shown: List<Crop> = emptyList()

    @Given("the gardener opens the crop catalog for the first time")
    fun opensCatalog() {
        service = GardenService()
    }

    @When("the catalog is shown")
    fun catalogIsShown() {
        shown = service.catalog()
    }

    @Then("exactly these crops are listed, with these planting methods:")
    fun exactlyTheseCrops(table: DataTable) {
        val expected = table.asMaps().map { it.getValue("crop") to it.getValue("planting method") }
        shown.map { crop -> AcceptanceTestLabels.nameOf(crop.id) to AcceptanceTestLabels.methodsLabel(crop) } shouldContainExactly expected
    }

    @Then("none of these crops is listed: {}")
    fun noneListed(names: String) {
        val absent = names.split(",").map { it.trim() }
        shown.filter { AcceptanceTestLabels.nameOf(it.id) in absent }.shouldBeEmpty()
    }
}
