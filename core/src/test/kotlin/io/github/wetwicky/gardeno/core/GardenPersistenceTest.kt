package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.time.MonthDay

/** US-APP-05 and ADR 0004: a restart is a new GardenService on the same garden.json. */
class GardenPersistenceTest {
    @TempDir
    lateinit var dir: File

    private val file get() = File(dir, "datastore/garden.json")

    /** One app launch: open the file, use the garden, close the file as process death would. */
    private fun <T> launch(block: GardenService.() -> T): T = DataStoreGardenRepository(file).use { repository ->
        GardenService(frostSource = NearestStationFrostSource(Fixtures.stations()), places = Fixtures.places(), repository = repository).block()
    }

    private fun GardenService.id(name: String) = catalog().single { it.name == name }.id
    private fun GardenService.lines(crop: String) =
        calendar(SEASON)!!.single { it.crop.name == crop }.events.map(CalendarText::line)

    private fun storyGarden() = launch {
        select(id("Tomates"))
        select(id("Ail"))
        setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
    }

    @Test
    fun `the story garden is unchanged after a restart and the tomato transplant is still 3 June`() {
        storyGarden()

        launch {
            garden().map { it.name } shouldContainExactly listOf("Ail", "Tomates")
            state.lastFrost shouldBe FrostDate.Manual(MonthDay.of(4, 29))
            state.firstFrost shouldBe FrostDate.Manual(MonthDay.of(10, 14))
            lines("Tomates") shouldContainExactly listOf("Semis à l'intérieur : le 22 avril", "Repiquage : le 3 juin")
            gardenWasReset shouldBe false
        }
    }

    @Test
    fun `accepted station dates keep their full provenance after a restart`() {
        val accepted = launch {
            val suggestion = suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)!!
            acceptSuggestion(suggestion)
            suggestion
        }

        launch {
            state.lastFrost shouldBe accepted.lastFrost
            state.firstFrost shouldBe accepted.firstFrost
        }
    }

    @Test
    fun `changes made after a restart are saved and recalculate`() {
        storyGarden()
        launch {
            deselect(id("Ail"))
            setManualFrost(MonthDay.of(5, 11), MonthDay.of(10, 5))
        }

        launch {
            garden().map { it.name } shouldContainExactly listOf("Tomates")
            lines("Tomates") shouldContainExactly listOf("Semis à l'intérieur : le 4 mai", "Repiquage : le 15 juin")
        }
    }

    @Test
    fun `the first launch has an empty garden and no reset message`() {
        launch {
            state shouldBe GardenState()
            gardenWasReset shouldBe false
        }
    }

    @Test
    fun `a crop id the catalog does not know is dropped silently`() {
        file.parentFile.mkdirs()
        file.writeText("""{"schemaVersion":2,"selectedCropIds":["asparagus","tomatoes"],"lastFrost":null,"firstFrost":null}""")

        launch { state.selectedCropIds shouldBe setOf(CropId("tomatoes")) }
    }

    @Test
    fun `an unreadable file gives an empty garden with a one-time reset message`() {
        file.parentFile.mkdirs()
        file.writeText("{ not json")

        launch {
            state shouldBe GardenState()
            gardenWasReset shouldBe true
        }
        launch { gardenWasReset shouldBe false }
    }

    @Test
    fun `a date that is not a real day is an unreadable file too`() {
        file.parentFile.mkdirs()
        file.writeText("""{"schemaVersion":2,"selectedCropIds":["tomatoes"],"lastFrost":{"date":"02-30"},"firstFrost":null}""")

        launch {
            state shouldBe GardenState()
            gardenWasReset shouldBe true
        }
    }

    @Test
    fun `garden json is schema 2 and stores inputs only, with no coordinate, distance or computed date`() {
        storyGarden()

        val text = file.readText()
        Json.parseToJsonElement(text).jsonObject.keys shouldBe setOf("schemaVersion", "selectedCropIds", "lastFrost", "firstFrost")
        Json.parseToJsonElement(text).jsonObject["schemaVersion"].toString() shouldBe "2"
        listOf("06-03", "04-22", "lat", "lon", "distance").forEach { text shouldNotContain it }
    }

    private companion object {
        const val SEASON = 2026
    }
}
