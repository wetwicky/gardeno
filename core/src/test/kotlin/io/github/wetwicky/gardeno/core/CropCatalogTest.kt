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
    fun `the catalog lists the 30 crops of Fouine section 3 by French name, in report order`() {
        catalog.map { it.name } shouldContainExactly listOf(
            "Fraises", "Framboises", "Rhubarbe", "Ail", "Laitue", "Radis", "Carottes", "Betteraves",
            "Fèves", "Courgettes", "Tomates", "Brocoli", "Choux", "Poireaux", "Courges", "Citrouilles",
            "Maïs", "Cerises de terre", "Épinards", "Navets", "Pois", "Haricots verts", "Concombres",
            "Tomates cerises", "Poivrons", "Aubergines", "Chou-fleur", "Choux de Bruxelles", "Oignons",
            "Pommes de terre",
        )
    }

    @Test
    fun `crop ids are unique and every crop has a planting method`() {
        catalog.map { it.id }.distinct().size shouldBe catalog.size
        catalog.filter { it.methods.isEmpty() }.shouldBeEmpty()
        catalog.forEach { it.fouineRow.shouldNotBeEmpty() }
    }

    @Test
    fun `the story examples show the planting method of their Fouine row`() {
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
}
