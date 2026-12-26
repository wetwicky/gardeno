package io.github.wetwicky.gardeno.core

import io.github.wetwicky.gardeno.core.PlantingMethod.DIRECT_SOW
import io.github.wetwicky.gardeno.core.PlantingMethod.FALL_CLOVES
import io.github.wetwicky.gardeno.core.PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST
import io.github.wetwicky.gardeno.core.PlantingMethod.PERENNIAL_PLANTS
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.string.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CropCatalogTest {
    private val catalog = GardenService().catalog()
    private fun crop(name: String) = catalog.single { it.name == name }

    @Test
    fun `the catalog lists the 30 crops of the reference table by French name, in French alphabetical order`() {
        catalog.map { it.name } shouldContainExactly listOf(
            "Ail", "Aubergines", "Betteraves", "Brocoli", "Carottes", "Cerises de terre",
            "Chou-fleur", "Choux", "Choux de Bruxelles", "Citrouilles", "Concombres", "Courges",
            "Courgettes", "Épinards", "Fèves", "Fraises", "Framboises", "Haricots verts",
            "Laitue", "Maïs", "Navets", "Oignons", "Poireaux", "Pois",
            "Poivrons", "Pommes de terre", "Radis", "Rhubarbe", "Tomates", "Tomates cerises",
        )
    }

    @Test
    fun `crop ids are unique and every crop has a planting method`() {
        catalog.map { it.id.value }.distinct().size shouldBe catalog.size
        catalog.filter { it.methods.isEmpty() }.shouldBeEmpty()
        catalog.forEach { it.sourceRow.shouldNotBeEmpty() }
    }

    @Test
    fun `the story examples show the planting method of their source row`() {
        crop("Tomates").methods shouldContainExactly listOf(INDOOR_START_TRANSPLANT_AFTER_FROST)
        crop("Radis").methods shouldContainExactly listOf(DIRECT_SOW)
        crop("Fraises").methods shouldContainExactly listOf(PERENNIAL_PLANTS)
        crop("Ail").methods shouldContainExactly listOf(FALL_CLOVES)
    }

    @Test
    fun `woody crops and asparagus from the old ICS are absent`() {
        val absent = listOf("Cerises", "Bleuets", "Mûres", "Groseilles", "Cassis", "Pommes", "Poires", "Prunes", "Asperges")
        catalog.filter { it.name in absent }.shouldBeEmpty()
    }

    @Test
    fun `a crop with two methods has them joined by ou in its methods label`() {
        crop("Laitue").methodsLabel shouldBe "Semis à l'intérieur, puis repiquage ou Semis direct"
        crop("Tomates").methodsLabel shouldBe "Semis à l'intérieur, puis repiquage après le gel"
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
        catalog.forEach { crop -> (crop.name to crop.windows.map { it.method }.toSet()) shouldBe (crop.name to crop.methods.toSet()) }
    }
}
