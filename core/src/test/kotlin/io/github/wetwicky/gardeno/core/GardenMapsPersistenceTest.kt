package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.UUID

class GardenMapsPersistenceTest {
    @TempDir
    lateinit var dir: File

    private val file get() = File(dir, "datastore/garden-maps.json")

    private fun <T> launch(block: GardenMapsService.() -> T): T =
        DataStoreGardenMapsRepository(file).use { repository -> GardenMapsService(repository).block() }

    @Test
    fun `multiple named maps and their display units survive reopening independently`() {
        val initial = launch {
            createMap("Back yard")
            createMap("Greenhouse")
            state
        }

        initial.maps.map { it.name } shouldContainExactly listOf("Back yard", "Greenhouse")
        initial.selectedMap?.name shouldBe "Greenhouse"

        launch {
            val savedBackYard = maps.single { it.name == "Back yard" }
            selectMap(savedBackYard.id)
            setDisplayUnits(GardenMapUnits.IMPERIAL)
        }

        launch {
            maps.map { it.name } shouldContainExactly listOf("Back yard", "Greenhouse")
            selectedMap?.name shouldBe "Back yard"
            selectedMap?.displayUnits shouldBe GardenMapUnits.IMPERIAL
            maps.single { it.name == "Greenhouse" }.displayUnits shouldBe GardenMapUnits.METRIC
        }

        Json.parseToJsonElement(file.readText()).jsonObject["schemaVersion"]!!.jsonPrimitive.content shouldBe "2"
    }

    @Test
    fun `saving garden maps does not change the separately persisted calendar garden`() {
        val gardenFile = File(dir, "datastore/garden.json")
        DataStoreGardenRepository(gardenFile).use { repository ->
            GardenService(repository = repository).apply {
                select(CropId("tomatoes"))
                setManualFrost(java.time.MonthDay.of(4, 29), java.time.MonthDay.of(10, 14))
                flush()
            }
        }

        launch { createMap("Kitchen garden") }

        DataStoreGardenRepository(gardenFile).use { repository ->
            val garden = GardenService(repository = repository)
            garden.garden().map { it.id.value } shouldContainExactly listOf("tomatoes")
            garden.state.lastFrost shouldBe FrostDate.Manual(java.time.MonthDay.of(4, 29))
            garden.state.firstFrost shouldBe FrostDate.Manual(java.time.MonthDay.of(10, 14))
        }
    }

    @Test
    fun `growing area and separate bed outlines survive reopening in physical metres`() {
        val area = GardenPolygon.rectangle(widthMeters = 5.0, heightMeters = 4.0)
        val northBed = GardenPolygon.rectangle(widthMeters = 1.5, heightMeters = 1.0, xMeters = 0.5, yMeters = 0.5)
        val southBed = GardenPolygon.triangle(widthMeters = 1.0, heightMeters = 1.5, xMeters = 3.0, yMeters = 1.0)
        launch {
            createMap("Kitchen garden")
            setGrowingArea(area)
            addBed("North", northBed)
            addBed("South", southBed)
            setDisplayUnits(GardenMapUnits.IMPERIAL)
            createMap("Side garden")
            setGrowingArea(GardenPolygon.square(2.0))
            addBed("Herb bed", GardenPolygon.rectangle(0.75, 0.5, 0.25, 0.25))
        }

        launch {
            selectedMap?.name shouldBe "Side garden"
            val kitchen = maps.single { it.name == "Kitchen garden" }
            kitchen.growingArea shouldBe area
            kitchen.beds.map { it.name } shouldContainExactly listOf("North", "South")
            kitchen.beds.map { it.polygon } shouldContainExactly listOf(northBed, southBed)
            kitchen.displayUnits shouldBe GardenMapUnits.IMPERIAL
            val sideGarden = maps.single { it.name == "Side garden" }
            sideGarden.growingArea shouldBe GardenPolygon.square(2.0)
            sideGarden.beds.single().polygon shouldBe GardenPolygon.rectangle(0.75, 0.5, 0.25, 0.25)
            sideGarden.displayUnits shouldBe GardenMapUnits.METRIC
        }

        Json.parseToJsonElement(file.readText()).jsonObject["schemaVersion"]!!.jsonPrimitive.content shouldBe "2"
    }

    @Test
    fun `version one named maps reopen without geometry`() {
        val id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
        file.parentFile.mkdirs()
        file.writeText(
            """{"schemaVersion":1,"maps":[{"id":"$id","name":"Old map","displayUnits":"METRIC"}],"selectedMapId":"$id"}""",
        )

        DataStoreGardenMapsRepository(file).use { repository ->
            val map = GardenMapsService(repository).selectedMap

            map?.name shouldBe "Old map"
            map?.growingArea shouldBe null
            map?.beds shouldBe emptyList()
        }
    }
}
