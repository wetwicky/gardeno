package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import org.junit.jupiter.api.Test

class GardenSelectionTest {
    private val service = GardenService()
    private fun select(vararg ids: String) = ids.forEach { service.select(CropId(it)) }
    private fun gardenIds() = service.garden().map { it.id.value }

    @Test
    fun `the garden is empty until a crop is selected`() {
        service.garden().shouldBeEmpty()
    }

    @Test
    fun `the garden holds exactly the selected crops, in catalog order`() {
        select("tomatoes", "radish", "garlic")
        gardenIds() shouldContainExactly listOf("garlic", "radish", "tomatoes")
    }

    @Test
    fun `deselecting a crop removes only that crop`() {
        select("tomatoes", "radish", "garlic")
        service.deselect(CropId("radish"))
        gardenIds() shouldContainExactly listOf("garlic", "tomatoes")
    }

    @Test
    fun `selecting a crop twice keeps it once, and deselecting a crop that is not selected changes nothing`() {
        select("garlic", "garlic")
        service.deselect(CropId("peas"))
        gardenIds() shouldContainExactly listOf("garlic")
    }

    @Test
    fun `an id that is not in the catalog is ignored`() {
        select("garlic")
        service.select(CropId("quinoa"))
        gardenIds() shouldContainExactly listOf("garlic")
        service.state.selectedCropIds shouldContainExactly setOf(CropId("garlic"))
    }
}
