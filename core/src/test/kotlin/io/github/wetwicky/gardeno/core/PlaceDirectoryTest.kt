package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** ADR 0003: offline search over the bundled places, accent- and separator-insensitive, st/ste expanded. */
class PlaceDirectoryTest {
    private val places = Fixtures.places()
    private fun first(query: String) = places.search(query).first()

    @Test
    fun `quebec finds the city of Québec first`() {
        first("quebec").label shouldBe "Québec — ville, Québec (Capitale-Nationale)"
    }

    @Test
    fun `municipal types rank before localities`() {
        places.search("québec").map { it.name } shouldContainExactly listOf("Québec", "Vieux-Québec")
    }

    @Test
    fun `st jerome finds Saint-Jérôme`() {
        first("st jerome").name shouldBe "Saint-Jérôme"
        first("St-Jérôme").name shouldBe "Saint-Jérôme"
    }

    @Test
    fun `ste foy finds the Sainte-Foy sector of Québec`() {
        first("ste foy").label shouldBe "Sainte-Foy — secteur, Québec (Capitale-Nationale)"
        first("Ste. Foy").name shouldBe "Sainte-Foy"
        first("sainte-f").name shouldBe "Sainte-Foy"
    }

    @Test
    fun `homonyms are told apart by municipality and region`() {
        places.search("lac fictif").map { it.label } shouldContainExactly listOf(
            "Lac-Fictif — hameau, Québec (Capitale-Nationale)",
            "Lac-Fictif — hameau, Saint-Jérôme (Laurentides)",
        )
    }

    @Test
    fun `a place without a region shows its municipality only`() {
        first("lieu fictif").label shouldBe "Lieu Fictif — lieu-dit, Territoire fictif"
    }

    @Test
    fun `a blank query or an unknown name finds nothing`() {
        places.search("  ").shouldBeEmpty()
        places.search("zzz").shouldBeEmpty()
    }

    @Test
    fun `results are capped`() {
        places.search("l", limit = 1).size shouldBe 1
    }
}
