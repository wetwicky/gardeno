package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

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

        Json.parseToJsonElement(file.readText()).jsonObject["schemaVersion"]!!.jsonPrimitive.content shouldBe "1"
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
}
