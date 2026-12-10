package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** ADR 0004: crop ids are persisted keys. Changing this test means a schemaVersion bump with a mapping. */
class CropIdContractTest {
    private val catalog = GardenService().catalog()

    @Test
    fun `the 30 crop ids are the frozen persisted keys`() {
        catalog.map { it.id.value }.toSet() shouldBe setOf(
            "strawberries", "raspberries", "rhubarb", "garlic", "lettuce", "radish", "carrots", "beets",
            "fava-beans", "zucchini", "tomatoes", "broccoli", "cabbage", "leeks", "winter-squash", "pumpkins",
            "corn", "ground-cherries", "spinach", "turnips", "peas", "green-beans", "cucumbers",
            "cherry-tomatoes", "peppers", "eggplants", "cauliflower", "brussels-sprouts", "onions", "potatoes",
        )
    }

    @Test
    fun `an id is the lower-case hyphenated English name of its Fouine row, without the parenthesised part`() {
        catalog.forEach { crop ->
            crop.id.value shouldBe crop.fouineRow.substringBefore(" (").lowercase().replace(' ', '-')
        }
    }
}
