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
    fun `snapped group translation preserves adjusted members through undo redo and reopening`() {
        val saved = launch {
            val map = createMap("Snapped group")
            setGrowingArea(GardenPolygon.square(6.0))
            val bed = addBed("Main", GardenPolygon.square(4.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.13, 1.27), 2, 2, 0.5, null, 0.0, 0.2, 0.2)
            updatePlanting(group.memberIds[1], PlantingPlacement(GardenPoint(1.87, 1.37), 0.2, 0.2))
            val before = selectedMap!!
            val preview = before.translate(GardenMapMoveTarget.Group(group.id), 0.37, -0.02)
            selectedMap shouldBe before
            isValidMapEdit(map.id, preview) shouldBe true
            applyMapEdit(map.id) { preview }
            val moved = selectedMap!!
            org.junit.jupiter.api.Assertions.assertEquals(1.5, moved.plantingGroups.single().origin.xMeters, 1e-9)
            org.junit.jupiter.api.Assertions.assertEquals(2.24, moved.plantings[1].center.xMeters, 1e-9)
            org.junit.jupiter.api.Assertions.assertEquals(1.35, moved.plantings[1].center.yMeters, 1e-9)
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            redo(map.id) shouldBe true
            selectedMap shouldBe moved
            flush()
            moved
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `duplicate and its undo redo persist without changing the source or calendar`() {
        val calendar = File(dir, "datastore/garden.json")
        DataStoreGardenRepository(calendar).use { repository ->
            GardenService(repository = repository).apply { select(CropId("tomatoes")); flush() }
        }
        val calendarBytes = calendar.readBytes().toList()
        val (original, copy) = launch {
            val map = createMap("Original")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(3.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 3, 3, 0.4, null, 30.0, 0.2, 0.4)
            removeGroupMember(map.id, group.memberIds[1])
            applyMapEdit(map.id) { m ->
                m.copy(plantings = m.plantings.map { it.copy(orientationDegrees = 45.0, guidanceOffsetDegrees = 20.0) })
            }
            val source = selectedMap!!
            val duplicate = duplicateMap(source.id, "Copy")
            undo(duplicate.id) shouldBe true
            flush()
            file.readText().contains(duplicate.id.toString()) shouldBe false
            redo(duplicate.id) shouldBe true
            flush()
            source to duplicate
        }
        launch {
            maps shouldBe listOf(original, copy)
            canUndo(copy.id) shouldBe false
            applyMapEdit(copy.id) { it.copy(growingArea = GardenPolygon.square(6.0)) }
            maps.single { it.id == original.id } shouldBe original
            flush()
        }
        launch {
            maps.single { it.id == original.id } shouldBe original
            maps.single { it.id == copy.id }.growingArea shouldBe GardenPolygon.square(6.0)
        }
        calendar.readBytes().toList() shouldBe calendarBytes
    }

    @Test
    fun `undoing a duplicate remains removed after reopening`() {
        val source = launch {
            val map = createMap("Original")
            setGrowingArea(GardenPolygon.square(4.0))
            val before = selectedMap!!
            val copy = duplicateMap(map.id, "Copy")
            undo(copy.id) shouldBe true
            flush()
            before
        }
        launch {
            maps shouldBe listOf(source)
            selectedMap shouldBe source
        }
    }

    @Test
    fun `group rotation and redo persist adjusted members guidance and vacancies`() {
        val saved = launch {
            val map = createMap("Rotated group")
            setGrowingArea(GardenPolygon.square(6.0))
            val bed = addBed("Bed", GardenPolygon.square(6.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(2.0, 2.0), 3, 3, 1.0, null, 0.0, 0.2, 0.4)
            updatePlantingGroupGuidance(group.id, PlantingGuidance(0.6, 0.8))
            removeGroupMember(map.id, group.memberIds[1])
            updatePlanting(group.memberIds[2], PlantingPlacement(GardenPoint(4.0, 2.5), 0.3, 0.4))
            applyMapEdit(map.id) { m -> m.copy(plantings = m.plantings.map {
                if (it.id == group.memberIds[2]) it.copy(orientationDegrees = 15.0, guidanceOffsetDegrees = 20.0) else it
            }) }
            val before = selectedMap!!
            applyMapEdit(map.id) { it.rotatePlantingGroup(group.id, 90.0) }
            val rotated = selectedMap!!
            val member = rotated.plantings.single { it.id == group.memberIds[2] }
            member.orientationDegrees shouldBe 105.0
            member.guidanceOffsetDegrees shouldBe 20.0
            member.guidance shouldBe PlantingGuidance(0.6, 0.8)
            rotated.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            redo(map.id) shouldBe true
            flush()
            rotated
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `duplicate preview and rejected copy do not save while redo survives reopening`() {
        val saved = launch {
            val map = createMap("Duplicate")
            setGrowingArea(GardenPolygon.square(8.0))
            val bed = addBed("Bed", GardenPolygon.square(2.0, 1.0, 1.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.5, 1.5), 3, 3,
                0.3, null, 25.0, 0.2, 0.4)
            removeGroupMember(map.id, group.memberIds[1])
            updatePlanting(group.memberIds[2], PlantingPlacement(GardenPoint(2.1, 1.8), 0.3, 0.4))
            updatePlantingGuidance(group.memberIds[2], PlantingGuidance(0.5, 0.8, source = "Guide"))
            applyMapEdit(map.id) { current -> current.copy(plantings = current.plantings.map {
                if (it.id == group.memberIds[2]) it.copy(orientationDegrees = 37.0) else it
            }) }
            val before = selectedMap!!
            val targets = setOf(GardenMapMoveTarget.Bed(bed.id), GardenMapMoveTarget.Group(group.id))
            val preview = before.duplicateSelection(targets, 3.0, 0.0)
            isValidMapEdit(map.id, preview) shouldBe true
            selectedMap shouldBe before
            runCatching { applyMapEdit(map.id) { it.duplicateSelection(targets, 20.0, 0.0) } }.isFailure shouldBe true
            selectedMap shouldBe before
            applyMapEdit(map.id) { it.duplicateSelection(targets, 3.0, 0.0) }
            val after = selectedMap!!
            val copy = after.plantingGroups.last()
            copy.memberPositions shouldBe listOf(0, 2)
            copy.memberIds.intersect(group.memberIds.toSet()) shouldBe emptySet()
            val adjusted = after.plantings.single { it.id == copy.memberIds.last() }
            adjusted.center shouldBe GardenPoint(5.1, 1.8)
            adjusted.orientationDegrees shouldBe 37.0
            adjusted.guidance!!.source shouldBe "Guide"
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            redo(map.id) shouldBe true
            flush()
            after
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `member deletion leaves its slot vacant without moving survivors and persists undo and redo`() {
        val saved = launch {
            val map = createMap("Delete member")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(4.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 3, 3, 0.4, null, 30.0, 0.2, 0.3)
            applyMapEdit(map.id) { m ->
                m.copy(plantings = m.plantings.map {
                    if (it.id == group.memberIds.last()) it.copy(orientationDegrees = 43.0) else it
                })
            }
            val before = selectedMap!!
            val targets = setOf(GardenMapMoveTarget.Planting(group.memberIds[1]))
            applyMapEdit(map.id) { it.deleteSelection(targets) }
            val deleted = selectedMap!!
            deleted.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
            deleted.plantings shouldBe before.plantings.filterNot { it.id == group.memberIds[1] }
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            flush()
            redo(map.id) shouldBe true
            selectedMap shouldBe deleted
            flush()
            deleted
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `group transfer preserves vacancies adjustments and guidance through undo redo and reopening`() {
        val saved = launch {
            val map = createMap("Transfer")
            setGrowingArea(GardenPolygon.square(8.0))
            val source = addBed("Source", GardenPolygon.square(3.0))
            val destination = addBed("Destination", GardenPolygon.square(3.0, 4.0, 0.0))
            val group = addPlantingGroup(source.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 30.0, 0.2, 0.3)
            updatePlanting(group.memberIds.last(), PlantingPlacement(GardenPoint(2.0, 1.5), 0.4, 0.3))
            updatePlantingGroupGuidance(group.id, PlantingGuidance(0.5, null, "row"))
            applyMapEdit(map.id) { current ->
                current.copy(plantings = current.plantings.map {
                    if (it.id == group.memberIds.last()) it.copy(orientationDegrees = 75.0, guidanceOffsetDegrees = 20.0) else it
                })
            }
            detachGroupMember(map.id, group.memberIds[1])
            val before = selectedMap!!
            runCatching { before.transferToBed(GardenMapMoveTarget.Planting(group.memberIds.first()), destination.id, GardenPoint(5.0, 1.0)) }.isFailure shouldBe true
            val preview = before.transferToBed(GardenMapMoveTarget.Group(group.id), destination.id, GardenPoint(5.0, 1.0))
            selectedMap shouldBe before
            applyMapEdit(map.id) { preview }
            val moved = selectedMap!!
            moved.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
            moved.plantingGroups.single().guidance shouldBe before.plantingGroups.single().guidance
            moved.plantings.single { it.id == group.memberIds.last() }.center shouldBe GardenPoint(6.0, 1.5)
            moved.plantings.single { it.id == group.memberIds.last() }.orientationDegrees shouldBe 75.0
            moved.plantings.single { it.id == group.memberIds.last() }.guidanceOffsetDegrees shouldBe 20.0
            moved.plantings.single { it.id == group.memberIds[1] } shouldBe before.plantings.single { it.id == group.memberIds[1] }
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            redo(map.id) shouldBe true
            selectedMap shouldBe moved
            flush()
            moved
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `undo of cascading deletion persists the complete graph`() {
        val restored = launch {
            val map = createMap("Undo deletion")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(4.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 3, 3, 0.4, null, 30.0, 0.2, 0.3)
            removeGroupMember(map.id, group.memberIds[1])
            applyMapEdit(map.id) { m ->
                m.copy(plantings = m.plantings.map { it.copy(orientationDegrees = 37.0) })
            }
            val before = selectedMap!!
            applyMapEdit(map.id) { it.deleteSelection(setOf(GardenMapMoveTarget.GrowingArea)) }
            flush()
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            flush()
            before
        }
        launch { selectedMap shouldBe restored }
    }

    @Test
    fun `boundary reshape leaves contents and vacancies fixed through undo redo and reopening`() {
        val saved = launch {
            val map = createMap("Boundary")
            setGrowingArea(GardenPolygon.square(6.0))
            val bed = addBed("Main", GardenPolygon.square(2.0, 1.0, 1.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.5, 1.5), 3, 3, 0.3, null, 15.0, 0.2, 0.2)
            removeGroupMember(map.id, group.memberIds[1])
            val before = selectedMap!!
            val reshaped = before.copy(beds = before.beds.map { it.copy(polygon = it.polygon.moveEdge(1, 1.0, 0.0)) })

            isValidMapEdit(map.id, reshaped) shouldBe true
            selectedMap shouldBe before
            applyMapEdit(map.id) { reshaped }
            selectedMap!!.plantings shouldBe before.plantings
            selectedMap!!.plantingGroups shouldBe before.plantingGroups
            val invalid = reshaped.copy(growingArea = GardenPolygon.square(2.0))
            isValidMapEdit(map.id, invalid) shouldBe false
            runCatching { applyMapEdit(map.id) { invalid } }.isFailure shouldBe true
            selectedMap shouldBe reshaped
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            redo(map.id) shouldBe true
            selectedMap shouldBe reshaped
            flush()
            reshaped
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `orientation survives reopening without altering calendar data`() {
        val calendar = File(dir, "datastore/garden.json")
        DataStoreGardenRepository(calendar).use { repository ->
            GardenService(repository = repository).apply { select(CropId("tomatoes")); flush() }
        }
        val originalCalendar = calendar.readBytes()
        val edited = launch {
            val map = createMap("Orientation")
            setGrowingArea(GardenPolygon.square(4.0))
            val bed = addBed("Bed", GardenPolygon.square(3.0))
            val planting = addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.0, 1.0), 0.4, 0.7))
            updatePlantingGuidance(planting.id, PlantingGuidance(0.5, 0.8))
            applyMapEdit(map.id) { it.copy(plantings = it.plantings.map { p -> p.copy(orientationDegrees = 37.0) }) }
            flush()
            selectedMap!!
        }
        launch { selectedMap shouldBe edited }
        calendar.readBytes().toList() shouldBe originalCalendar.toList()
    }

    @Test
    fun `version five group preserves axis aligned canopy and rotated guidance`() {
        val mapId = "123e4567-e89b-12d3-a456-426614174000"
        val bedId = "123e4567-e89b-12d3-a456-426614174001"
        val plantingId = "123e4567-e89b-12d3-a456-426614174002"
        val groupId = "123e4567-e89b-12d3-a456-426614174003"
        val polygon = """{"vertices":[{"xMeters":0.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":2.0},{"xMeters":0.0,"yMeters":2.0}]}"""
        file.parentFile.mkdirs()
        file.writeText(
            """{"schemaVersion":5,"maps":[{"id":"$mapId","name":"Old map","displayUnits":"METRIC","growingArea":$polygon,"beds":[{"id":"$bedId","name":"Bed","polygon":$polygon}],"plantings":[{"id":"$plantingId","bedId":"$bedId","cropId":"tomatoes","center":{"xMeters":1.0,"yMeters":1.0},"widthMeters":0.4,"heightMeters":0.5,"guidance":{"inRowMeters":0.6,"betweenRowsMeters":0.8}}],"plantingGroups":[{"id":"$groupId","bedId":"$bedId","cropId":"tomatoes","origin":{"xMeters":1.0,"yMeters":1.0},"count":1,"columns":1,"inRowMeters":0.6,"betweenRowsMeters":null,"orientationDegrees":45.0,"widthMeters":0.4,"heightMeters":0.5,"memberIds":["$plantingId"]}]}],"selectedMapId":"$mapId"}""",
        )
        launch {
            val planting = selectedMap!!.plantings.single()
            planting.orientationDegrees shouldBe 0.0
            planting.guidanceOffsetDegrees shouldBe 45.0
            applyMapEdit(UUID.fromString(mapId)) { map ->
                map.copy(plantings = map.plantings.map { it.copy(orientationDegrees = 30.0) })
            }
            flush()
        }
        launch {
            selectedMap!!.plantings.single().orientationDegrees shouldBe 30.0
            selectedMap!!.plantings.single().guidanceOffsetDegrees shouldBe 45.0
        }
    }

    @Test
    fun `complete group addition is atomic undoable and persists after redo`() {
        val saved = launch {
            val map = createMap("Placed group")
            createGrowingArea(map.id, GardenPolygon.square(4.0))
            val bed = addBed("Main", GardenPolygon.square(2.0))
            val ids = List(3) { UUID.randomUUID() }
            val group = PlantingGroup(
                UUID.randomUUID(), bed.id, CropId("tomatoes"), GardenPoint(0.5, 0.5),
                3, 2, 0.3, 0.4, 0.0, 0.2, 0.2, ids,
            )
            val members = ids.mapIndexed { index, id ->
                Planting(id, bed.id, group.cropId, group.position(index), group.widthMeters, group.heightMeters)
            }
            applyMapEdit(map.id) { it.copy(plantingGroups = it.plantingGroups + group, plantings = it.plantings + members) }
            val after = selectedMap!!
            runCatching {
                applyMapEdit(map.id) {
                    it.copy(plantings = it.plantings + Planting(
                        UUID.randomUUID(), bed.id, group.cropId, GardenPoint(10.0, 10.0), 0.2, 0.2,
                    ))
                }
            }.isFailure shouldBe true
            selectedMap shouldBe after
            undo(map.id) shouldBe true
            selectedMap!!.plantingGroups shouldBe emptyList()
            selectedMap!!.plantings shouldBe emptyList()
            redo(map.id) shouldBe true
            flush()
            after
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `bulk previews do not persist and rejected moves leave saved state and history intact`() {
        val before = launch {
            val map = createMap("Bulk")
            setGrowingArea(GardenPolygon.square(6.0))
            val bed = addBed("Bed", GardenPolygon.square(2.0))
            val first = addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(0.5, 0.5), 0.2, 0.2))
            val second = addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(1.9, 0.5), 0.2, 0.2))
            val original = selectedMap!!
            val targets = setOf(GardenMapMoveTarget.Planting(first.id), GardenMapMoveTarget.Planting(second.id))
            val preview = original.translate(targets, 0.2, 0.0)
            isValidMapEdit(map.id, preview) shouldBe false
            runCatching { applyMapEdit(map.id) { preview } }.isFailure shouldBe true
            selectedMap shouldBe original
            undo(map.id) shouldBe true
            selectedMap!!.plantings.map { it.id } shouldBe listOf(first.id)
            redo(map.id) shouldBe true
            selectedMap shouldBe original
            flush()
            original
        }
        launch { selectedMap shouldBe before }
    }

    @Test
    fun `bulk movement preserves vacant positions and persists undo and redo`() {
        val moved = launch {
            val map = createMap("Bulk vacancy")
            setGrowingArea(GardenPolygon.square(6.0))
            val bed = addBed("Bed", GardenPolygon.square(3.0, 1.0, 1.0))
            val group = addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(2.0, 2.0), 3, 3, 0.3, null, 0.0, 0.2, 0.2)
            removeGroupMember(map.id, group.memberIds[1])
            applyMapEdit(map.id) { current ->
                current.copy(plantings = current.plantings.map {
                    if (it.id == group.memberIds.first()) it.copy(orientationDegrees = 33.0, guidanceOffsetDegrees = 15.0) else it
                })
            }
            val before = selectedMap!!
            applyMapEdit(map.id) {
                it.translate(setOf(GardenMapMoveTarget.Bed(bed.id), GardenMapMoveTarget.Group(group.id),
                    GardenMapMoveTarget.Planting(group.memberIds.first())), 0.5, 0.0)
            }
            val result = selectedMap!!
            result.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
            result.plantings.first().center shouldBe GardenPoint(2.5, 2.0)
            result.plantings.first().orientationDegrees shouldBe 33.0
            result.plantings.first().guidanceOffsetDegrees shouldBe 15.0
            undo(map.id) shouldBe true
            selectedMap shouldBe before
            redo(map.id) shouldBe true
            flush()
            result
        }
        launch { selectedMap shouldBe moved }
    }

    @Test
    fun `detached member and vacancy survive reopen and reset undo is persisted`() {
        val saved = launch {
            val map = createMap("Garden")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(5.0))
            val group = addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 2, 2, 0.5, null, 0.0, 0.2, 0.2)
            detachGroupMember(map.id, group.memberIds.last())
            flush()
            selectedMap!!
        }
        launch {
            selectedMap shouldBe saved
            val group = selectedMap!!.plantingGroups.single()
            group.memberPositions shouldBe listOf(0)
            resetGroupLayout(saved.id, group.id)
            selectedMap!!.plantings.size shouldBe 3
            undo(saved.id) shouldBe true
            selectedMap shouldBe saved
            flush()
        }
        launch { selectedMap shouldBe saved }
    }

    @Test
    fun `version five fully occupied groups migrate without moving members`() {
        val original = launch {
            createMap("Legacy")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(5.0))
            val group = addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 0.0, 0.2, 0.2)
            updatePlanting(group.memberIds[1], PlantingPlacement(GardenPoint(1.6, 1.1), 0.3, 0.2))
            flush()
            selectedMap!!
        }
        file.writeText(file.readText().replace("\"schemaVersion\":7", "\"schemaVersion\":5")
            .replace(Regex(",\"memberPositions\":\\[[^]]*]"), "")
            .replace(Regex(",\"guidanceOffsetDegrees\":[^,}]+"), "")
            .replace(Regex(",\"orientationDegrees\":0\\.0(?=})"), ""))
        launch {
            selectedMap shouldBe original
            selectedMap!!.plantingGroups.single().memberPositions shouldBe listOf(0, 1, 2)
            val group = selectedMap!!.plantingGroups.single()
            updatePlantingGroup(group.copy(inRowMeters = 1.0))
            selectedMap!!.plantings.single { it.id == group.memberIds[1] }.center shouldBe GardenPoint(2.1, 1.1)
            selectedMap!!.plantings.size shouldBe 3
            flush()
        }
        Json.parseToJsonElement(file.readText()).jsonObject["schemaVersion"]!!.jsonPrimitive.content shouldBe "7"
    }

    @Test
    fun `vacancies and surviving layout positions reopen without regeneration`() {
        val group = launch {
            val map = createMap("Garden")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(5.0))
            val created = addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 0.0, 0.2, 0.2)
            removeGroupMember(map.id, created.memberIds[1])
            flush()
            selectedMap!!.plantingGroups.single()
        }
        launch {
            selectedMap!!.plantingGroups.single() shouldBe group
            updatePlantingGroup(group.copy(inRowMeters = 1.0))
            selectedMap!!.plantings.single { it.id == group.memberIds.last() }.center shouldBe GardenPoint(3.0, 1.0)
            selectedMap!!.plantings.size shouldBe 2
        }
    }

    @Test
    fun `version six vacancies and guidance survive orientation edit and group rotation`() {
        val saved = launch {
            val map = createMap("Legacy vacancies")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(5.0))
            val group = addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 45.0, 0.2, 0.4)
            updatePlantingGroupGuidance(group.id, PlantingGuidance(0.6, 0.8))
            removeGroupMember(map.id, group.memberIds[1])
            flush()
            selectedMap!!
        }
        file.writeText(file.readText().replace("\"schemaVersion\":7", "\"schemaVersion\":6")
            .replace(Regex(",\"orientationDegrees\":[^,}]+,\"guidanceOffsetDegrees\":[^,}]+"), ""))
        val changed = launch {
            selectedMap shouldBe saved
            val group = selectedMap!!.plantingGroups.single()
            group.memberPositions shouldBe listOf(0, 2)
            val id = group.memberIds.last()
            applyMapEdit(saved.id) { map ->
                map.copy(plantings = map.plantings.map { if (it.id == id) it.copy(orientationDegrees = 30.0) else it })
            }
            updatePlantingGroup(group.copy(orientationDegrees = 90.0))
            val member = selectedMap!!.plantings.single { it.id == id }
            member.orientationDegrees shouldBe 75.0
            member.guidanceOffsetDegrees shouldBe 45.0
            selectedMap!!.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
            flush()
            selectedMap!!
        }
        launch { selectedMap shouldBe changed }
    }

    @Test
    fun `moving a growing area persists all descendants and redo after reopening`() {
        val moved = launch {
            val map = createMap("Move")
            setGrowingArea(GardenPolygon.square(5.0))
            val bed = addBed("Bed", GardenPolygon.square(2.0, 1.0, 1.0))
            val group = addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.5, 1.5), 2, 2, 0.5, null, 0.0, 0.2, 0.2)
            updatePlanting(group.memberIds[1], PlantingPlacement(GardenPoint(2.1, 1.6), 0.2, 0.2))
            val preview = selectedMap!!.translate(GardenMapMoveTarget.GrowingArea, 2.0, -1.0)
            selectedMap!!.growingArea shouldBe GardenPolygon.square(5.0)
            applyMapEdit(map.id) { preview }
            val result = selectedMap!!
            undo(map.id) shouldBe true
            redo(map.id) shouldBe true
            flush()
            result
        }
        launch {
            selectedMap shouldBe moved
            selectedMap!!.plantings.last().center shouldBe GardenPoint(4.1, 0.6000000000000001)
            selectedMap!!.plantings.all { it.bedId == moved.beds.single().id } shouldBe true
        }
    }

    @Test
    fun `renaming a map preserves its contents selection and separate calendar state after reopening`() {
        val gardenFile = File(dir, "datastore/garden.json")
        DataStoreGardenRepository(gardenFile).use { repository ->
            GardenService(repository = repository).apply {
                select(CropId("tomatoes"))
                setManualFrost(java.time.MonthDay.of(4, 29), java.time.MonthDay.of(10, 14))
                flush()
            }
        }

        val mapId = launch {
            val kitchen = createMap("Kitchen")
            setGrowingArea(GardenPolygon.square(4.0))
            val bed = addBed("Main", GardenPolygon.square(2.0, 1.0, 1.0))
            addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(1.5, 1.5), 0.4, 0.5))
            createMap("Greenhouse")
            selectMap(kitchen.id)
            kitchen.id
        }

        launch {
            renameMap(mapId, "Kitchen garden")
            state.selectedMapId shouldBe mapId
            selectedMap!!.name shouldBe "Kitchen garden"
        }

        launch {
            state.selectedMapId shouldBe mapId
            val renamed = selectedMap!!
            renamed.name shouldBe "Kitchen garden"
            renamed.growingArea shouldBe GardenPolygon.square(4.0)
            renamed.beds.single().name shouldBe "Main"
            renamed.plantings.single().cropId shouldBe CropId("lettuce")
            renamed.plantings.single().center shouldBe GardenPoint(1.5, 1.5)
            renamed.plantings.single().widthMeters shouldBe 0.4
            renamed.plantings.single().heightMeters shouldBe 0.5
            maps.single { it.name == "Greenhouse" }.name shouldBe "Greenhouse"
        }

        DataStoreGardenRepository(gardenFile).use { repository ->
            val garden = GardenService(repository = repository)
            garden.garden().map { it.id.value } shouldContainExactly listOf("tomatoes")
            garden.state.lastFrost shouldBe FrostDate.Manual(java.time.MonthDay.of(4, 29))
            garden.state.firstFrost shouldBe FrostDate.Manual(java.time.MonthDay.of(10, 14))
        }
    }

    @Test
    fun `group and member adjustments survive reopening`() {
        val group = launch {
            createMap("Kitchen")
            setGrowingArea(GardenPolygon.square(4.0))
            val bed = addBed("Main", GardenPolygon.square(4.0))
            val group = addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 2, 2, 0.5, null, 0.0, 0.3, 0.3)
            updatePlantingGroupGuidance(group.id, PlantingGuidance(0.5, null, "row", "", "group source"))
            updatePlanting(group.memberIds[1], PlantingPlacement(GardenPoint(1.7, 1.0), 0.4, 0.3))
            updatePlantingGuidance(group.memberIds[1], PlantingGuidance(0.7, null, "bed", "leaf", "source"))
            selectedMap!!.plantingGroups.single()
        }
        launch {
            selectedMap!!.plantingGroups.single() shouldBe group
            val member = selectedMap!!.plantings.single { it.id == group.memberIds[1] }
            member.center shouldBe GardenPoint(1.7, 1.0)
            member.widthMeters shouldBe 0.4
            member.guidance shouldBe PlantingGuidance(0.7, null, "bed", "leaf", "source")
            selectedMap!!.plantings.first().guidance shouldBe PlantingGuidance(0.5, null, "row", "", "group source")
        }
    }

    @Test
    fun `custom contextual guidance persists without creating footprint warnings`() {
        val id = launch {
            createMap("Kitchen")
            setGrowingArea(GardenPolygon.square(2.0))
            val bed = addBed("Main", GardenPolygon.square(2.0))
            val planting = addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(0.2, 0.2), 0.2, 0.2))
            updatePlantingGuidance(planting.id, PlantingGuidance(1.0, 1.5, "staked", "ripe", "Example source"))
            selectedMap!!.plantingWarnings(planting.id) shouldBe emptySet()
            planting.id
        }
        launch {
            val planting = selectedMap!!.plantings.single()
            planting.id shouldBe id
            planting.guidance shouldBe PlantingGuidance(1.0, 1.5, "staked", "ripe", "Example source")
            selectedMap!!.plantingWarnings(id) shouldBe emptySet()
            updatePlantingGuidance(id, PlantingGuidance(0.5, null, "", "", ""))
        }
        launch {
            selectedMap!!.plantings.single().guidance shouldBe PlantingGuidance(0.5, null, "", "", "")
            updatePlantingGuidance(id, null)
        }
        launch {
            selectedMap!!.plantings.single().guidance shouldBe null
        }
    }

    @Test
    fun `undo and redo persist their committed map state while history stays session local`() {
        val mapId = DataStoreGardenMapsRepository(file).use { repository ->
            GardenMapsService(repository).let { service ->
                val map = service.createMap("History")
                service.setGrowingArea(GardenPolygon.square(3.0))
                service.setGrowingArea(GardenPolygon.square(4.0))
                service.undo(map.id) shouldBe true
                service.selectedMap!!.growingArea shouldBe GardenPolygon.square(3.0)
                service.flush()
                map.id
            }
        }

        DataStoreGardenMapsRepository(file).use { repository ->
            GardenMapsService(repository).apply {
                selectedMap!!.id shouldBe mapId
                selectedMap!!.growingArea shouldBe GardenPolygon.square(3.0)
                canUndo(mapId) shouldBe false
                canRedo(mapId) shouldBe false
                applyMapEdit(mapId) { it.copy(growingArea = GardenPolygon.square(5.0)) }
                undo(mapId) shouldBe true
                redo(mapId) shouldBe true
                flush()
            }
        }

        DataStoreGardenMapsRepository(file).use { repository ->
            GardenMapsService(repository).selectedMap!!.growingArea shouldBe GardenPolygon.square(5.0)
        }
    }

    @Test
    fun `version three plantings reopen without invented guidance`() {
        val mapId = "123e4567-e89b-12d3-a456-426614174000"
        val bedId = "123e4567-e89b-12d3-a456-426614174001"
        val plantingId = "123e4567-e89b-12d3-a456-426614174002"
        val polygon = """{"vertices":[{"xMeters":0.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":2.0},{"xMeters":0.0,"yMeters":2.0}]}"""
        file.parentFile.mkdirs()
        file.writeText(
            """{"schemaVersion":3,"maps":[{"id":"$mapId","name":"Old map","displayUnits":"METRIC","growingArea":$polygon,"beds":[{"id":"$bedId","name":"Bed","polygon":$polygon}],"plantings":[{"id":"$plantingId","bedId":"$bedId","cropId":"tomatoes","center":{"xMeters":1.0,"yMeters":1.0},"widthMeters":0.4,"heightMeters":0.5}]}],"selectedMapId":"$mapId"}""",
        )
        launch {
            val planting = selectedMap!!.plantings.single()
            planting.widthMeters shouldBe 0.4
            planting.guidance shouldBe null
        }
    }

    @Test
    fun `plantings and custom footprint edits survive reopening`() {
        launch {
            createMap("Kitchen")
            setGrowingArea(GardenPolygon.square(4.0))
            val bed = addBed("Main", GardenPolygon.square(2.0, 1.0, 1.0))
            val planting = addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.1, 1.1), 0.8, 0.7))
            updatePlanting(planting.id, PlantingPlacement(GardenPoint(1.2, 1.2), 1.2, 0.9))
        }
        launch {
            val saved = selectedMap!!.plantings.single()
            saved.cropId shouldBe CropId("tomatoes")
            saved.center shouldBe GardenPoint(1.2, 1.2)
            saved.widthMeters shouldBe 1.2
            saved.heightMeters shouldBe 0.9
            selectedMap!!.plantingWarnings(saved.id) shouldBe setOf(PlantingWarning.OUTSIDE_BED)
        }
    }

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

        Json.parseToJsonElement(file.readText()).jsonObject["schemaVersion"]!!.jsonPrimitive.content shouldBe "7"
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

        launch {
            createMap("Kitchen garden")
            setGrowingArea(GardenPolygon.square(3.0))
            val bed = addBed("Main", GardenPolygon.square(2.0))
            val planting = addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(0.5, 0.5), 1.5, 1.5))
            updatePlanting(planting.id, PlantingPlacement(GardenPoint(1.0, 1.0), 0.8, 0.7))
        }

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

        Json.parseToJsonElement(file.readText()).jsonObject["schemaVersion"]!!.jsonPrimitive.content shouldBe "7"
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

        @Test
        fun `version two geometry reopens without plantings`() {
            val id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
            val bedId = UUID.fromString("123e4567-e89b-12d3-a456-426614174001")
            val polygon = """{"vertices":[{"xMeters":0.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":0.0},{"xMeters":2.0,"yMeters":2.0},{"xMeters":0.0,"yMeters":2.0}]}"""
            file.parentFile.mkdirs()
            file.writeText(
                """{"schemaVersion":2,"maps":[{"id":"$id","name":"Old map","displayUnits":"METRIC","growingArea":$polygon,"beds":[{"id":"$bedId","name":"Bed","polygon":$polygon}]}],"selectedMapId":"$id"}""",
            )
            launch {
                selectedMap!!.beds.single().name shouldBe "Bed"
                selectedMap!!.plantings shouldBe emptyList()
            }
        }
    }
}
