package io.github.wetwicky.gardeno.core

import io.github.wetwicky.gardeno.core.PlantingMethod.DIRECT_SOW
import io.github.wetwicky.gardeno.core.PlantingMethod.FALL_CLOVES
import io.github.wetwicky.gardeno.core.PlantingMethod.INDOOR_START_TRANSPLANT
import io.github.wetwicky.gardeno.core.PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST
import io.github.wetwicky.gardeno.core.PlantingMethod.PERENNIAL_PLANTS
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import org.junit.jupiter.api.Test

class CropCatalogTest {
    private val catalog = GardenService().catalog()
    private fun crop(id: String) = catalog.single { it.id == CropId(id) }

    @Test
    fun `the catalog lists all 30 frozen crop ids`() {
        catalog.map { it.id.value } shouldContainExactly listOf(
            "garlic", "eggplants", "beets", "broccoli", "carrots", "ground-cherries",
            "cauliflower", "cabbage", "brussels-sprouts", "pumpkins", "cucumbers", "winter-squash",
            "zucchini", "spinach", "fava-beans", "strawberries", "raspberries", "green-beans",
            "lettuce", "corn", "turnips", "onions", "leeks", "peas",
            "peppers", "potatoes", "radish", "rhubarb", "tomatoes", "cherry-tomatoes",
        )
    }

    @Test
    fun `crop ids are unique and every crop has a planting method`() {
        catalog.map { it.id.value }.distinct().size shouldBe catalog.size
        catalog.filter { it.methods.isEmpty() }.shouldBeEmpty()
        catalog.forEach { it.sourceRow.shouldNotBeEmpty() }
    }

    @Test
    fun `the reference crops expose their declared planting methods`() {
        crop("tomatoes").methods shouldContainExactly listOf(INDOOR_START_TRANSPLANT_AFTER_FROST)
        crop("radish").methods shouldContainExactly listOf(DIRECT_SOW)
        crop("strawberries").methods shouldContainExactly listOf(PERENNIAL_PLANTS)
        crop("garlic").methods shouldContainExactly listOf(FALL_CLOVES)
        crop("lettuce").methods shouldContainExactly listOf(INDOOR_START_TRANSPLANT, DIRECT_SOW)
    }

    @Test
    fun `woody crops and asparagus are absent from the catalog`() {
        val absent = setOf("cherries", "blueberries", "blackberries", "currants", "apples", "pears", "plums", "asparagus")
        catalog.filter { it.id.value in absent }.shouldBeEmpty()
    }

    @Test
    fun `a transplant-anchored rule has a frost-anchored transplant, and no window ends before it starts`() {
        catalog.forEach { crop ->
            if (crop.windows.any { it.anchor == Anchor.TRANSPLANT }) {
                crop.windows.count { it.step == Step.TRANSPLANT && it.anchor != Anchor.TRANSPLANT } shouldBe 1
            }
            crop.windows.forEach { rule -> (rule.fromDays <= rule.toDays) shouldBe true }
        }
    }

    @Test
    fun `every crop's windows use exactly its declared methods`() {
        catalog.forEach { crop -> (crop.id to crop.windows.map { it.method }.toSet()) shouldBe (crop.id to crop.methods.toSet()) }
    }
}
