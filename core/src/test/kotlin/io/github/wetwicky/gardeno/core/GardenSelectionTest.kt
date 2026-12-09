package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.junit.jupiter.api.Test

class GardenSelectionTest {
    private val service = GardenService()
    private fun idOf(name: String) = service.catalog().single { it.name == name }.id
    private fun select(vararg names: String) = names.forEach { service.select(idOf(it)) }
    private fun gardenNames() = service.garden().map { it.name }

    @Test
    fun `the garden is empty until a crop is selected`() {
        service.garden().shouldBeEmpty()
    }

    @Test
    fun `the garden holds exactly the selected crops, in catalog order`() {
        select("Tomates", "Radis", "Ail")
        gardenNames() shouldContainExactly listOf("Ail", "Radis", "Tomates")
    }

    @Test
    fun `deselecting a crop removes only that crop`() {
        select("Tomates", "Radis", "Ail")
        service.deselect(idOf("Radis"))
        gardenNames() shouldContainExactly listOf("Ail", "Tomates")
    }

    @Test
    fun `selecting a crop twice keeps it once, and deselecting a crop that is not selected changes nothing`() {
        select("Ail", "Ail")
        service.deselect(idOf("Pois"))
        gardenNames() shouldContainExactly listOf("Ail")
    }

    @Test
    fun `an id that is not in the catalog is ignored`() {
        select("Ail")
        service.select(CropId("quinoa"))
        gardenNames() shouldContainExactly listOf("Ail")
        service.state.selectedCropIds shouldContainExactly setOf(CropId("garlic"))
    }
}
