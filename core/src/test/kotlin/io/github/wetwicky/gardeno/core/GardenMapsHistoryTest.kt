package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GardenMapsHistoryTest {
    @Test
    fun `creating a Growing Area cannot replace an existing one and is one undoable edit`() {
        val service = GardenMapsService()
        val map = service.createMap("Placement")
        val area = GardenPolygon.square(4.0)

        service.createGrowingArea(map.id, area)
        runCatching { service.createGrowingArea(map.id, GardenPolygon.square(2.0)) }.isFailure shouldBe true
        service.selectedMap!!.growingArea shouldBe area
        service.undo(map.id) shouldBe true
        service.selectedMap!!.growingArea shouldBe null
        service.redo(map.id) shouldBe true
        service.selectedMap!!.growingArea shouldBe area
    }

    @Test
    fun `undo and redo are isolated per map and a new edit invalidates only its map redo`() {
        val service = GardenMapsService()
        val first = service.createMap("First")
        service.setGrowingArea(GardenPolygon.square(3.0))
        val firstBed = service.addBed("Bed", GardenPolygon.square(1.0, 1.0, 1.0))
        val second = service.createMap("Second")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val secondBed = service.addBed("Bed", GardenPolygon.square(1.0, 1.0, 1.0))

        service.undo(second.id) shouldBe true
        service.maps.single { it.id == second.id }.beds shouldBe emptyList()
        service.maps.single { it.id == first.id }.beds.single() shouldBe firstBed

        service.undo(first.id) shouldBe true
        service.applyMapEdit(first.id) { it.copy(beds = listOf(firstBed)) }
        service.canRedo(first.id) shouldBe false
        service.canRedo(second.id) shouldBe true
        service.redo(second.id) shouldBe true
        service.maps.single { it.id == second.id }.beds.single() shouldBe secondBed

        service.undo(first.id) shouldBe true
        service.maps.single { it.id == first.id }.beds shouldBe emptyList()
    }

    @Test
    fun `history keeps at most one hundred edits per map`() {
        val service = GardenMapsService()
        val map = service.createMap("History")
        service.setGrowingArea(GardenPolygon.square(1.0))

        repeat(101) { index ->
            service.setGrowingArea(GardenPolygon.square(2.0 + index))
        }
        repeat(100) { service.undo(map.id) shouldBe true }

        service.canUndo(map.id) shouldBe false
        service.selectedMap!!.growingArea shouldBe GardenPolygon.square(2.0)
    }

    @Test
    fun `invalid edits leave the map and undo history unchanged`() {
        val service = GardenMapsService()
        val map = service.createMap("Atomic")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(1.0, 2.0, 2.0))

        runCatching {
            service.applyMapEdit(map.id) { it.copy(growingArea = GardenPolygon.square(2.0)) }
        }.isFailure shouldBe true
        service.selectedMap!!.beds.single() shouldBe bed
        service.selectedMap!!.growingArea shouldBe GardenPolygon.square(4.0)

        service.undo(map.id) shouldBe true
        service.selectedMap!!.beds shouldBe emptyList()
        service.selectedMap!!.growingArea shouldBe GardenPolygon.square(4.0)
    }

    @Test
    fun `undo and redo preserve map names and display units`() {
        val service = GardenMapsService()
        val map = service.createMap("Before")
        service.setGrowingArea(GardenPolygon.square(4.0))
        service.addBed("Bed", GardenPolygon.square(1.0, 1.0, 1.0))
        service.renameMap(map.id, "Renamed")
        service.setDisplayUnits(GardenMapUnits.IMPERIAL)

        service.undo(map.id) shouldBe true
        service.selectedMap!!.beds shouldBe emptyList()
        service.selectedMap!!.name shouldBe "Renamed"
        service.selectedMap!!.displayUnits shouldBe GardenMapUnits.IMPERIAL

        service.redo(map.id) shouldBe true
        service.selectedMap!!.beds.size shouldBe 1
        service.selectedMap!!.name shouldBe "Renamed"
        service.selectedMap!!.displayUnits shouldBe GardenMapUnits.IMPERIAL
    }

    @Test
    fun `Group inspector update and member adjustments undo together`() {
        val service = GardenMapsService()
        val map = service.createMap("Group")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0, 0.5, 0.5))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 2, 2, 0.4, null, 0.0, 0.2, 0.2,
        )
        val before = service.selectedMap!!.plantings

        service.updatePlantingGroup(map.id, group.copy(orientationDegrees = 45.0))
        service.selectedMap!!.plantingGroups.single().orientationDegrees shouldBe 45.0
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantingGroups.single().orientationDegrees shouldBe 0.0
        service.selectedMap!!.plantings shouldBe before
    }
}
