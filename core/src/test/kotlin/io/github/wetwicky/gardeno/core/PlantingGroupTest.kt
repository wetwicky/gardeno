package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PlantingGroupTest {
    @Test
    fun `moving a sparse group and editing its spacing preserves adjusted member slots`() {
        val service = GardenMapsService()
        val map = service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(8.0))
        val bed = service.addBed("Bed", GardenPolygon.square(8.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 0.0, 0.2, 0.2)
        val member = group.memberIds.last()
        service.updatePlanting(member, PlantingPlacement(GardenPoint(2.2, 1.1), 0.3, 0.2))
        service.removeGroupMember(map.id, group.memberIds[1])
        service.applyMapEdit(map.id) { it.translate(GardenMapMoveTarget.Group(group.id), 1.0, 1.0) }
        val moved = service.selectedMap!!.plantingGroups.single()
        moved.memberPositions shouldBe listOf(0, 2)
        service.updatePlantingGroup(map.id, moved.copy(inRowMeters = 1.0))
        val survivor = service.selectedMap!!.plantings.single { it.id == member }
        survivor.center shouldBe GardenPoint(4.2, 2.1)
        survivor.widthMeters shouldBe 0.3
        service.selectedMap!!.plantings.size shouldBe 2
        service.undo(map.id) shouldBe true
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
    }

    @Test
    fun `moving a bed carries an outside detached member without changing its vacancy`() {
        val service = GardenMapsService()
        val map = service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(8.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0, 1.0, 1.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(2.9, 2.0), 2, 2, 0.5, null, 0.0, 0.2, 0.2)
        val detached = group.memberIds.last()
        service.detachGroupMember(map.id, detached)
        service.applyMapEdit(map.id) { it.translate(GardenMapMoveTarget.Bed(bed.id), 1.0, 0.0) }
        service.selectedMap!!.plantings.single { it.id == detached }.center shouldBe GardenPoint(4.4, 2.0)
        service.selectedMap!!.plantingGroups.single().memberPositions shouldBe listOf(0)
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantings.single { it.id == detached }.center shouldBe GardenPoint(3.4, 2.0)
    }

    @Test
    fun `vacant slots and adjusted member identities survive layout changes and expansion`() {
        val service = GardenMapsService()
        val map = service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val bed = service.addBed("Bed", GardenPolygon.square(6.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 4, 4, 0.5, null, 0.0, 0.2, 0.2)
        val adjusted = group.memberIds[2]
        service.updatePlanting(adjusted, PlantingPlacement(GardenPoint(2.2, 1.1), 0.3, 0.2))
        service.removeGroupMember(map.id, group.memberIds[1])
        val vacant = service.selectedMap!!.plantingGroups.single()
        service.updatePlantingGroup(map.id, vacant.copy(origin = GardenPoint(2.0, 2.0), columns = 2,
            inRowMeters = 1.0, betweenRowsMeters = 1.0, orientationDegrees = 90.0))
        val afterLayout = service.selectedMap!!.plantingGroups.single()
        afterLayout.memberPositions shouldBe listOf(0, 2, 3)
        val survivor = service.selectedMap!!.plantings.single { it.id == adjusted }
        (kotlin.math.abs(survivor.center.xMeters - 0.9) < 1e-9) shouldBe true
        (kotlin.math.abs(survivor.center.yMeters - 2.2) < 1e-9) shouldBe true
        survivor.widthMeters shouldBe 0.3
        service.updatePlantingGroup(map.id, afterLayout.copy(count = 5))
        service.selectedMap!!.plantingGroups.single().memberPositions shouldBe listOf(0, 2, 3, 4)
        service.selectedMap!!.plantings.any { it.id == group.memberIds[1] } shouldBe false
    }

    @Test
    fun `detaching a member outside its bed preserves its position`() {
        val service = GardenMapsService()
        val map = service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.9, 1.0), 2, 2, 0.5, null, 0.0, 0.2, 0.2)
        val detached = service.selectedMap!!.plantings.last()
        service.detachGroupMember(map.id, detached.id)
        service.selectedMap!!.plantings.single { it.id == detached.id } shouldBe detached
        service.updatePlantingGroup(map.id, service.selectedMap!!.plantingGroups.single().copy(inRowMeters = 1.0))
        service.selectedMap!!.plantings.single { it.id == detached.id } shouldBe detached
        service.undo(map.id) shouldBe true
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantingGroups.single() shouldBe group
    }

    @Test
    fun `detachment and reset are independent undoable edits`() {
        val service = GardenMapsService()
        val map = service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(5.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 0.0, 0.2, 0.2)
        val detached = service.selectedMap!!.plantings[1]
        service.detachGroupMember(map.id, detached.id)
        service.selectedMap!!.plantings.single { it.id == detached.id } shouldBe detached
        service.selectedMap!!.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
        val beforeReset = service.selectedMap!!
        service.resetGroupLayout(map.id, group.id)
        service.selectedMap!!.plantings.size shouldBe 4
        service.selectedMap!!.plantingGroups.single().memberPositions shouldBe listOf(0, 1, 2)
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe beforeReset
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantingGroups.single() shouldBe group
    }

    @Test
    fun `capacity reduction requires confirmation for occupied positions`() {
        val service = GardenMapsService()
        val map = service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(5.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 0.0, 0.2, 0.2)
        val reduced = group.copy(count = 2, columns = 2)
        assertThrows<IllegalArgumentException> { service.updatePlantingGroup(map.id, reduced) }
        service.selectedMap!!.plantingGroups.single() shouldBe group
        service.updatePlantingGroup(map.id, reduced, confirmOccupiedRemoval = true)
        service.selectedMap!!.plantings.map { it.id } shouldBe group.memberIds.take(2)
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantingGroups.single() shouldBe group
    }

    @Test
    fun `removing a member leaves surviving positions unchanged through a spacing edit and undo`() {
        val service = GardenMapsService()
        val map = service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(5.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 3, 3, 0.5, null, 0.0, 0.2, 0.2)
        val removed = group.memberIds[1]
        val survivor = group.memberIds[2]
        service.removeGroupMember(map.id, removed)
        service.selectedMap!!.plantings.single { it.id == survivor }.center shouldBe GardenPoint(2.0, 1.0)
        val remaining = service.selectedMap!!.plantingGroups.single()
        service.updatePlantingGroup(map.id, remaining.copy(inRowMeters = 1.0))
        service.selectedMap!!.plantings.single { it.id == survivor }.center shouldBe GardenPoint(3.0, 1.0)
        service.selectedMap!!.plantings.any { it.id == removed } shouldBe false
        service.undo(map.id) shouldBe true
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantingGroups.single() shouldBe group
        service.selectedMap!!.plantings.size shouldBe 3
    }

    @Test
    fun `a rotated grid places its members at the requested distances`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(10.0))
        val bed = service.addBed("Bed", GardenPolygon.square(10.0))
        service.addPlantingGroup(
            bed.id, CropId("lettuce"), GardenPoint(3.0, 3.0),
            4, 2, 0.5, 1.0, 90.0, 0.2, 0.2,
        )
        val centers = service.selectedMap!!.plantings.map { it.center }
        centers.size shouldBe 4
        centers[0].xMeters shouldBe 3.0
        centers[0].yMeters shouldBe 3.0
        (kotlin.math.abs(centers[1].xMeters - 3.0) < 1e-9) shouldBe true
        (kotlin.math.abs(centers[1].yMeters - 3.5) < 1e-9) shouldBe true
        (kotlin.math.abs(centers[2].xMeters - 2.0) < 1e-9) shouldBe true
        (kotlin.math.abs(centers[2].yMeters - 3.0) < 1e-9) shouldBe true
    }

    @Test
    fun `moving a group preserves an individual adjustment and physical warnings`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("lettuce"), GardenPoint(0.5, 0.5), 2, 2, 0.5, 1.0, 0.0, 0.6, 0.6,
        )
        val member = service.selectedMap!!.plantings[1]
        service.updatePlanting(member.id, PlantingPlacement(GardenPoint(1.1, 0.5), 0.6, 0.6))
        service.updatePlantingGroup(group.copy(origin = GardenPoint(2.0, 2.8)))
        val map = service.selectedMap!!
        map.plantings[1].center shouldBe GardenPoint(2.6, 2.8)
        map.plantingWarnings(member.id) shouldBe setOf(PlantingWarning.OUTSIDE_BED)
        map.plantingWarnings(map.plantings[0].id) shouldBe setOf(PlantingWarning.OUTSIDE_BED)
    }

    @Test
    fun `group guidance applies to existing and newly added members without affecting warnings`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(5.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 2, 2, 1.0, null, 0.0, 0.2, 0.2)
        val guidance = PlantingGuidance(3.0, null, "wide bed", "leaf", "source")
        service.updatePlantingGroupGuidance(group.id, guidance)
        val saved = service.selectedMap!!.plantingGroups.single()
        service.updatePlantingGroup(saved.copy(count = 3, columns = 3))
        service.selectedMap!!.plantings.map { it.guidance } shouldBe listOf(guidance, guidance, guidance)
        service.selectedMap!!.plantingWarnings(group.memberIds.first()) shouldBe emptySet()
    }

    @Test
    fun `group members outside the bed remain editable and may overlap`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.9, 1.0), 2, 2, 0.1, null, 0.0, 0.4, 0.4)
        val id = group.memberIds.last()
        service.updatePlanting(id, PlantingPlacement(GardenPoint(2.1, 1.0), 0.4, 0.4))
        service.selectedMap!!.plantingWarnings(id) shouldBe setOf(PlantingWarning.OUTSIDE_BED, PlantingWarning.OVERLAP)
    }

    @Test
    fun `rotating and resizing a group keeps member adjustments and identity`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(5.0))
        val group = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 2, 2, 0.5, null, 0.0, 0.4, 0.4)
        val id = group.memberIds.last()
        service.updatePlanting(id, PlantingPlacement(GardenPoint(1.6, 1.2), 0.5, 0.4))
        service.updatePlantingGroup(group.copy(origin = GardenPoint(2.0, 2.0), count = 3, columns = 3,
            inRowMeters = 1.0, orientationDegrees = 90.0, widthMeters = 0.8))
        val member = service.selectedMap!!.plantings.single { it.id == id }
        (kotlin.math.abs(member.center.xMeters - 1.8) < 1e-9) shouldBe true
        (kotlin.math.abs(member.center.yMeters - 3.1) < 1e-9) shouldBe true
        member.widthMeters shouldBe 1.0
        service.selectedMap!!.plantings.size shouldBe 3
    }

    @Test
    fun `grid requires positive spacing on both axes and invalid creation leaves the map unchanged`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(4.0))
        assertThrows<IllegalArgumentException> {
            service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(1.0, 1.0), 4, 2, 0.5, null, 0.0, 0.2, 0.2)
        }
        service.selectedMap!!.plantings shouldBe emptyList()
    }
}
