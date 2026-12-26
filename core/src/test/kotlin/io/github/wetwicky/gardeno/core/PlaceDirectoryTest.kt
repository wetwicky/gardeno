package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** ADR 0003: offline search over the bundled places, accent- and separator-insensitive, st/ste expanded. */
class PlaceDirectoryTest {
    private val places = Fixtures.places()
    private fun first(query: String) = places.search(query).first()

    @Test
    fun `quebec finds the city of Québec first`() {
        val place = first("quebec")
        place.name shouldBe "Québec"
        place.type shouldBe "Ville"
        place.municipality shouldBe "Québec"
        place.region shouldBe "Capitale-Nationale"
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
        val place = first("ste foy")
        place.name shouldBe "Sainte-Foy"
        place.type shouldBe "Secteur"
        place.municipality shouldBe "Québec"
        place.region shouldBe "Capitale-Nationale"
        first("Ste. Foy").name shouldBe "Sainte-Foy"
        first("sainte-f").name shouldBe "Sainte-Foy"
    }

    @Test
    fun `homonyms are told apart by municipality and region`() {
        places.search("lac fictif").map { Triple(it.name, it.municipality, it.region) } shouldContainExactly listOf(
            Triple("Lac-Fictif", "Québec", "Capitale-Nationale"),
            Triple("Lac-Fictif", "Saint-Jérôme", "Laurentides"),
        )
    }

    @Test
    fun `a place without a region has a null region`() {
        val place = first("lieu fictif")
        place.name shouldBe "Lieu Fictif"
        place.municipality shouldBe "Territoire fictif"
        place.region.shouldBeNull()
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
