package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.time.LocalDate
import java.time.MonthDay
import java.util.UUID

/** ADR 0004: a restart creates a new GardenService on the same garden.json. */
class GardenPersistenceTest {
    @TempDir
    lateinit var dir: File

    private val file get() = File(dir, "datastore/garden.json")

    /** One app launch: open the file, use the garden, close the file as process death would. */
    private fun <T> launch(
        frostSource: FrostDateSource = NearestStationFrostSource(Fixtures.stations()),
        block: GardenService.() -> T,
    ): T = DataStoreGardenRepository(file).use { repository ->
        GardenService(frostSource = frostSource, places = Fixtures.places(), repository = repository).block()
    }

    private val stubIcsText = object : IcsTextProvider {
        override fun summary(crop: CropId, step: Step): String = "${crop.value} — ${step.tag}"
        override fun description(method: PlantingMethod): String = method.name
        override val languageTag: String = "en"
    }

    private fun GardenService.lines(cropId: String) =
        calendar(SEASON)!!.single { it.crop.id == CropId(cropId) }.events.map(CalendarLines::of)

    private fun storyGarden() = launch {
        select(CropId("tomatoes"))
        select(CropId("garlic"))
        setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
    }

    @Test
    fun `the story garden is unchanged after a restart and the tomato transplant is still 3 June`() {
        storyGarden()

        launch {
            garden().map { it.id.value } shouldContainExactly listOf("garlic", "tomatoes")
            state.lastFrost shouldBe FrostDate.Manual(MonthDay.of(4, 29))
            state.firstFrost shouldBe FrostDate.Manual(MonthDay.of(10, 14))
            lines("tomatoes") shouldContainExactly listOf(CalendarLine(Step.INDOOR_START, LocalDate.of(2026, 4, 22), LocalDate.of(2026, 4, 22)), CalendarLine(Step.TRANSPLANT, LocalDate.of(2026, 6, 3), LocalDate.of(2026, 6, 3)))
            gardenWasReset shouldBe false
        }

        @Test
        fun `export identifiers use the saved garden identity across restarts`() {
            val first = launch {
                select(CropId("tomatoes"))
                setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
                IcsExport.generate(seasonCalendar(2026), gardenId, stubIcsText)!!
            }
            val second = launch { IcsExport.generate(seasonCalendar(2027), gardenId, stubIcsText)!! }
            fun ids(text: String) = text.lineSequence().filter { it.startsWith("UID:") }.toList()
            ids(first) shouldBe ids(second)
            ids(first) shouldNotBe emptyList<String>()
        }
    }

    @Test
    fun `three quick changes then process death are all in the next launch`() {
        launch {
            select(CropId("tomatoes"))
            select(CropId("garlic"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }

        launch {
            garden().map { it.id.value } shouldContainExactly listOf("garlic", "tomatoes")
            state.firstFrost shouldBe FrostDate.Manual(MonthDay.of(10, 14))
        }
    }

    @Test
    fun `a garden json that cannot be written keeps the garden in memory, does not crash, and is saved at the next change`() {
        dir.resolve("datastore").writeText("a file where the folder should be, so garden.json cannot be written")
        val crashes = mutableListOf<Throwable>()
        val appHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> synchronized(crashes) { crashes += e } }
        try {
            DataStoreGardenRepository(file).use { repository ->
                val service = GardenService(repository = repository)
                service.select(CropId("tomatoes"))
                service.state.selectedCropIds shouldBe setOf(CropId("tomatoes"))
                Thread.sleep(500) // the deferred write of Tomates fails in this time; the next change must still be written

                dir.resolve("datastore").delete()
                service.select(CropId("garlic"))
            }
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(appHandler)
        }

        synchronized(crashes) { crashes shouldBe emptyList() }
        launch { garden().map { it.id.value } shouldContainExactly listOf("garlic", "tomatoes") }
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
            deselect(CropId("garlic"))
            setManualFrost(MonthDay.of(5, 11), MonthDay.of(10, 5))
        }

        launch {
            garden().map { it.id.value } shouldContainExactly listOf("tomatoes")
            lines("tomatoes") shouldContainExactly listOf(CalendarLine(Step.INDOOR_START, LocalDate.of(2026, 5, 4), LocalDate.of(2026, 5, 4)), CalendarLine(Step.TRANSPLANT, LocalDate.of(2026, 6, 15), LocalDate.of(2026, 6, 15)))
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
        val root = Json.parseToJsonElement(text).jsonObject
        root.keys shouldBe setOf(
            "schemaVersion", "gardenId", "selectedCropIds", "lastFrost", "firstFrost", "marginDays", "marginPolicyVersion",
        )
        root["schemaVersion"].toString() shouldBe "2"
        listOf("06-03", "04-22").forEach { text shouldNotContain it }
    }

    @Test
    fun `marginDays and marginPolicyVersion are written as null because no feature computes a margin yet`() {
        launch {
            acceptSuggestion(suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)!!)
        }

        val root = Json.parseToJsonElement(file.readText()).jsonObject
        root["marginDays"] shouldBe JsonNull
        root["marginPolicyVersion"] shouldBe JsonNull
    }

    @Test
    fun `the garden id is a random UUID, written once and unchanged by restarts and later saves`() {
        storyGarden()
        val first = gardenId()
        UUID.fromString(first).version() shouldBe 4

        launch { select(CropId("peas")) }
        gardenId() shouldBe first

        launch { setManualFrost(MonthDay.of(5, 11), MonthDay.of(10, 5)) }
        launch { state.selectedCropIds.size shouldBe 3 }
        gardenId() shouldBe first
    }

    @Test
    fun `two gardens get two different ids`() {
        storyGarden()
        val other = File(dir, "other/garden.json")
        DataStoreGardenRepository(other).use { GardenService(repository = it).select(CropId("tomatoes")) }

        gardenId(other) shouldNotBe gardenId()
    }

    @Test
    fun `a garden id read from the file is the one kept by the next save`() {
        val id = "3f2c1b7e-5a49-4d0e-9c1a-0b6d2e8f4a11"
        file.parentFile.mkdirs()
        file.writeText("""{"schemaVersion":2,"gardenId":"$id","selectedCropIds":[],"lastFrost":null,"firstFrost":null}""")

        launch {
            gardenWasReset shouldBe false
            select(CropId("tomatoes"))
        }
        gardenId() shouldBe id
    }

    @Test
    fun `a garden id that is not a UUID is an unreadable file`() {
        file.parentFile.mkdirs()
        file.writeText("""{"schemaVersion":2,"gardenId":"not-a-uuid","selectedCropIds":["tomatoes"],"lastFrost":null,"firstFrost":null}""")

        launch {
            state shouldBe GardenState()
            gardenWasReset shouldBe true
        }
    }

    @Test
    fun `a null where the crop list is required is an unreadable file, not an empty selection`() {
        file.parentFile.mkdirs()
        file.writeText("""{"schemaVersion":2,"selectedCropIds":null,"lastFrost":{"date":"04-29"},"firstFrost":{"date":"10-14"}}""")

        launch {
            state shouldBe GardenState()
            gardenWasReset shouldBe true
        }
    }

    @Test
    fun `a station date is stored with its provenance, lowRepresentativeness and reason as null, and no place`() {
        launch { acceptSuggestion(suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)!!) }

        val root = Json.parseToJsonElement(file.readText()).jsonObject
        listOf("lastFrost", "firstFrost").forEach { name ->
            val provenance = root[name]!!.jsonObject["provenance"]!!.jsonObject
            provenance.keys shouldBe setOf(
                "kind", "stationId", "stationName", "statistic", "period", "source", "datasetVersion", "qualityCode",
                "gridResolutionKm", "lowRepresentativeness", "reason",
            )
            provenance["kind"] shouldBe JsonPrimitive("STATION")
            provenance["gridResolutionKm"] shouldBe JsonNull
            provenance["lowRepresentativeness"] shouldBe JsonNull
            provenance["reason"] shouldBe JsonNull
        }
    }

    @Test
    fun `a grid estimate and its source survive a garden restart`() {
        val source = GridFallbackFrostSource(
            NearestStationFrostSource(Fixtures.stations()),
            GriddedFrostDateSource(Fixtures.grid()),
        )
        val place = Fixtures.places().search("Lieu Fictif").first()
        val accepted = launch(source) {
            acceptSuggestion(suggestForPlace(place)!!)
            state.lastFrost
        }

        launch(source) { state.lastFrost shouldBe accepted }

        val stored = Json.parseToJsonElement(file.readText()).jsonObject["lastFrost"]!!.jsonObject
        val provenance = stored["provenance"]!!.jsonObject
        provenance["kind"] shouldBe JsonPrimitive("GRID")
        provenance["gridResolutionKm"] shouldBe JsonPrimitive(10.0)
        provenance["stationId"] shouldBe JsonNull
    }

    @Test
    fun `no key anywhere in garden json names a distance or a coordinate`() {
        launch { acceptSuggestion(suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)!!) }

        val keys = allKeys(Json.parseToJsonElement(file.readText()))
        keys.filter { it.lowercase() in COORDINATE_KEYS || "distance" in it.lowercase() || "coord" in it.lowercase() } shouldBe emptyList()
        file.readText().lowercase() shouldNotContain "distance"
    }

    @Test
    fun `a key this build does not know, at the root and in a provenance, is ignored and the garden is read in full`() {
        val accepted = launch {
            select(CropId("tomatoes"))
            val suggestion = suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)!!
            acceptSuggestion(suggestion)
            suggestion
        }
        writeWithUnknownKeys()

        launch {
            garden().map { it.id.value } shouldContainExactly listOf("tomatoes")
            state.lastFrost shouldBe accepted.lastFrost
            state.firstFrost shouldBe accepted.firstFrost
            gardenWasReset shouldBe false
            select(CropId("garlic"))
        }
        file.readText() shouldNotContain "addedByALaterBuild"
    }

    private fun writeWithUnknownKeys() {
        fun JsonObject.plusUnknown() = JsonObject(this + ("addedByALaterBuild" to JsonPrimitive(true)))
        fun JsonObject.withProvenanceKey() = JsonObject(
            this + ("provenance" to this["provenance"]!!.jsonObject.plusUnknown()),
        )
        val root = Json.parseToJsonElement(file.readText()).jsonObject
        val edited = root.plusUnknown().let {
            JsonObject(it + ("lastFrost" to root["lastFrost"]!!.jsonObject.withProvenanceKey()))
        }
        file.writeText(edited.toString())
    }

    private fun gardenId(from: File = file): String = Json.parseToJsonElement(from.readText()).jsonObject["gardenId"]!!.jsonPrimitive.content

    private fun allKeys(element: JsonElement): List<String> = when (element) {
        is JsonObject -> element.keys.toList() + element.values.flatMap(::allKeys)
        is JsonArray -> element.flatMap(::allKeys)
        else -> emptyList()
    }

    private companion object {
        const val SEASON = 2026
        val COORDINATE_KEYS = setOf("lat", "lon", "lng", "latitude", "longitude")
    }
}
