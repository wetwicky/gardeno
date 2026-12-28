package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GardenMapsHistoryTest {
    @Test
    fun `duplicate creates independent identities and undo restores only the copied map`() {
        val service = GardenMapsService()
        val original = service.createMap("Original")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 3, 3, 0.4, null, 30.0, 0.2, 0.4,
        )
        service.removeGroupMember(original.id, group.memberIds[1])
        service.updatePlantingGroupGuidance(group.id, PlantingGuidance(0.7, 0.9, "rows", "mature", "guide"))
        service.applyMapEdit(original.id) { map ->
            map.copy(plantings = map.plantings.mapIndexed { index, planting ->
                planting.copy(
                    center = if (index == 0) GardenPoint(1.2, 1.1) else planting.center,
                    widthMeters = 0.3, orientationDegrees = 45.0, guidanceOffsetDegrees = 15.0,
                )
            })
        }
        service.applyMapEdit(original.id) { it.rotatePlantingGroup(group.id, 60.0) }
        service.setDisplayUnits(GardenMapUnits.IMPERIAL)
        val before = service.selectedMap!!
        runCatching { service.duplicateMap(original.id, " ") }.isFailure shouldBe true
        runCatching { service.duplicateMap(original.id, "original") }.isFailure shouldBe true
        service.maps shouldBe listOf(before)
        val copy = service.duplicateMap(original.id, "Copy")

        (copy.id != before.id) shouldBe true
        copy.growingArea shouldBe before.growingArea
        copy.displayUnits shouldBe GardenMapUnits.IMPERIAL
        (copy.beds.single().id != bed.id) shouldBe true
        copy.plantings.map { it.id }.intersect(before.plantings.map { it.id }.toSet()) shouldBe emptySet()
        copy.plantings.map { it.bedId }.distinct() shouldBe listOf(copy.beds.single().id)
        copy.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
        copy.plantingGroups.single().memberIds shouldBe copy.plantings.map { it.id }
        copy.beds.single().copy(id = bed.id) shouldBe before.beds.single()
        copy.plantings.zip(before.plantings).forEach { (actual, source) ->
            actual.copy(id = source.id, bedId = source.bedId) shouldBe source
        }
        copy.plantingGroups.single().copy(
            id = group.id, bedId = bed.id, memberIds = before.plantingGroups.single().memberIds,
        ) shouldBe before.plantingGroups.single()
        copy.plantings.map { it.orientationDegrees } shouldBe listOf(75.0, 75.0)
        copy.plantings.map { it.guidanceOffsetDegrees } shouldBe listOf(15.0, 15.0)
        (copy.plantingGroups.single().id != group.id) shouldBe true
        service.applyMapEdit(copy.id) { it.copy(growingArea = GardenPolygon.square(6.0)) }
        service.maps.single { it.id == before.id } shouldBe before
        service.undo(copy.id) shouldBe true
        service.selectedMap shouldBe copy
        service.undo(copy.id) shouldBe true
        service.maps shouldBe listOf(before)
        service.redoableCopies(before.id) shouldBe listOf(copy)
        service.redo(copy.id) shouldBe true
        service.redoableCopies(before.id) shouldBe emptyList()
        service.maps.single { it.id == copy.id } shouldBe copy
        service.redo(copy.id) shouldBe true
        service.maps.single { it.id == copy.id }.growingArea shouldBe GardenPolygon.square(6.0)
        service.maps.single { it.id == before.id } shouldBe before
        val editedCopy = service.maps.single { it.id == copy.id }
        service.applyMapEdit(copy.id) { it.deleteSelection(setOf(GardenMapMoveTarget.GrowingArea)) }
        service.selectedMap!!.growingArea shouldBe null
        service.maps.single { it.id == before.id } shouldBe before
        service.undo(copy.id) shouldBe true
        service.selectedMap shouldBe editedCopy
        service.undo(before.id) shouldBe true
        service.maps.single { it.id == copy.id }.growingArea shouldBe GardenPolygon.square(6.0)
    }

    @Test
    fun `rotating a grid preserves vacancies and adjustments across later spacing edits`() {
        val service = GardenMapsService()
        val map = service.createMap("Grid")
        service.setGrowingArea(GardenPolygon.square(8.0))
        val bed = service.addBed("Bed", GardenPolygon.square(8.0))
        val group = service.addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(3.0, 3.0), 4, 2, 1.0, 1.0, 0.0, 0.2, 0.4)
        service.removeGroupMember(map.id, group.memberIds[1])
        service.updatePlanting(group.memberIds[3], PlantingPlacement(GardenPoint(4.0, 4.5), 0.3, 0.4))
        val before = service.selectedMap!!
        service.updatePlantingGroup(map.id, before.plantingGroups.single().copy(orientationDegrees = 90.0))
        val rotated = service.selectedMap!!
        val member = rotated.plantings.single { it.id == group.memberIds[3] }
        (kotlin.math.abs(member.center.xMeters - 1.5) < 1e-9) shouldBe true
        (kotlin.math.abs(member.center.yMeters - 4.0) < 1e-9) shouldBe true
        member.orientationDegrees shouldBe 90.0
        val editedGroup = rotated.plantingGroups.single()
        editedGroup.memberPositions shouldBe listOf(0, 2, 3)
        service.updatePlantingGroup(map.id, editedGroup.copy(inRowMeters = 2.0))
        val updated = service.selectedMap!!
        updated.plantingGroups.single().memberPositions shouldBe listOf(0, 2, 3)
        updated.plantings.map { it.id }.toSet() shouldBe rotated.plantings.map { it.id }.toSet()
        val moved = updated.plantings.single { it.id == group.memberIds[3] }
        (kotlin.math.abs(moved.center.xMeters - 1.5) < 1e-9) shouldBe true
        (kotlin.math.abs(moved.center.yMeters - 5.0) < 1e-9) shouldBe true
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe rotated
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
    }

    @Test
    fun `group rotation preview carries adjusted members and vacancies without changing the map`() {
        val service = GardenMapsService()
        val map = service.createMap("Group rotation")
        service.setGrowingArea(GardenPolygon.square(8.0))
        val bed = service.addBed("Bed", GardenPolygon.square(8.0))
        val group = service.addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(2.0, 2.0), 3, 3, 1.0, null, 0.0, 0.2, 0.4)
        service.removeGroupMember(map.id, group.memberIds[1])
        service.updatePlanting(group.memberIds[2], PlantingPlacement(GardenPoint(4.0, 2.5), 0.3, 0.4))
        service.applyMapEdit(map.id) { m -> m.copy(plantings = m.plantings.map {
            if (it.id == group.memberIds[2]) it.copy(orientationDegrees = 15.0, guidanceOffsetDegrees = 20.0) else it
        }) }
        val before = service.selectedMap!!
        val preview = before.rotatePlantingGroup(group.id, 90.0)
        val rotated = preview.plantings.first { it.id == group.memberIds[2] }
        kotlin.math.abs(rotated.center.xMeters - 1.5).let { (it < 1e-9) shouldBe true }
        kotlin.math.abs(rotated.center.yMeters - 4.0).let { (it < 1e-9) shouldBe true }
        rotated.orientationDegrees shouldBe 105.0
        rotated.guidanceOffsetDegrees shouldBe 20.0
        rotated.widthMeters shouldBe 0.3
        rotated.heightMeters shouldBe 0.4
        rotated.cropId shouldBe CropId("tomatoes")
        preview.plantingGroups.single().inRowMeters shouldBe 1.0
        preview.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
        service.selectedMap shouldBe before
        service.applyMapEdit(map.id) { preview }
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe preview
    }

    @Test
    fun `duplicating a member retains its Group and preserves vacancies`() {
        val service = GardenMapsService()
        val map = service.createMap("Member copies")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val bed = service.addBed("Bed", GardenPolygon.square(4.0))
        val group = service.addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 3, 3,
            0.4, null, 0.0, 0.2, 0.2)
        service.removeGroupMember(map.id, group.memberIds[1])
        val before = service.selectedMap!!
        service.applyMapEdit(map.id) {
            it.duplicateSelection(setOf(GardenMapMoveTarget.Planting(group.memberIds[0])), 1.0, 1.0)
        }
        val after = service.selectedMap!!
        val updatedGroup = after.plantingGroups.single()
        updatedGroup.memberPositions shouldBe listOf(0, 2, 3)
        updatedGroup.count shouldBe 4
        val copiedMember = after.plantings.last()
        updatedGroup.memberIds.last() shouldBe copiedMember.id
        copiedMember.center shouldBe GardenPoint(2.0, 2.0)
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe after
    }

    @Test
    fun `invalid and Growing Area copies do not modify map or history`() {
        val service = GardenMapsService()
        val map = service.createMap("Invalid copies")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0))
        val planting = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.0, 1.0), 0.2, 0.2))
        val before = service.selectedMap!!
        val targets = setOf(GardenMapMoveTarget.Bed(bed.id), GardenMapMoveTarget.Planting(planting.id))
        runCatching { service.applyMapEdit(map.id) { it.duplicateSelection(targets, 5.0, 0.0) } }.isFailure shouldBe true
        runCatching {
            service.applyMapEdit(map.id) {
                it.duplicateSelection(targets + GardenMapMoveTarget.GrowingArea, 0.0, 0.0)
            }
        }.isFailure shouldBe true
        service.selectedMap shouldBe before
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantings shouldBe emptyList()
    }

    @Test
    fun `duplicating a bed with selected descendants copies them once and undoes together`() {
        val service = GardenMapsService()
        val map = service.createMap("Copies")
        service.setGrowingArea(GardenPolygon.square(10.0))
        val bed = service.addBed("North", GardenPolygon.square(3.0, 1.0, 1.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(2.0, 2.0), 2, 2, 0.4, null, 30.0, 0.2, 0.3,
        )
        val before = service.selectedMap!!
        service.applyMapEdit(map.id) {
            it.duplicateSelection(
                setOf(GardenMapMoveTarget.Bed(bed.id), GardenMapMoveTarget.Group(group.id),
                    GardenMapMoveTarget.Planting(group.memberIds.first())),
                4.0, 0.0,
            )
        }
        val after = service.selectedMap!!
        val copiedBed = after.beds.last()
        val copiedGroup = after.plantingGroups.last()
        (copiedBed.id == bed.id) shouldBe false
        (copiedBed.name == bed.name) shouldBe false
        copiedBed.polygon shouldBe GardenPolygon.square(3.0, 5.0, 1.0)
        copiedGroup.bedId shouldBe copiedBed.id
        copiedGroup.memberPositions shouldBe group.memberPositions
        copiedGroup.memberIds.intersect(group.memberIds.toSet()) shouldBe emptySet()
        after.plantings.size shouldBe 4
        after.plantings.takeLast(2).map { it.bedId } shouldBe listOf(copiedBed.id, copiedBed.id)
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe after
    }

    @Test
    fun `deleting nested selection removes entire bed graph in one undoable edit`() {
        val service = GardenMapsService()
        val map = service.createMap("Deletion")
        service.setGrowingArea(GardenPolygon.square(8.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0, 1.0, 1.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(2.0, 2.0), 2, 2, 0.4, null, 30.0, 0.2, 0.2,
        )
        val before = service.selectedMap!!
        val targets = setOf(
            GardenMapMoveTarget.Bed(bed.id),
            GardenMapMoveTarget.Group(group.id),
            GardenMapMoveTarget.Planting(group.memberIds.first()),
        )
        val affected = before.deletionSelection(targets)
        affected.bedIds shouldBe setOf(bed.id)
        affected.groupIds shouldBe setOf(group.id)
        affected.plantingIds shouldBe group.memberIds.toSet()

        service.applyMapEdit(map.id) { it.deleteSelection(targets) }
        val after = service.selectedMap!!
        after.beds shouldBe emptyList()
        after.plantings shouldBe emptyList()
        after.plantingGroups shouldBe emptyList()
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe after
    }

    @Test
    fun `deleting a growing area removes all descendants and undo restores them`() {
        val service = GardenMapsService()
        val map = service.createMap("Area deletion")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0))
        val planting = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.0, 1.0), 0.2, 0.3))
        val before = service.selectedMap!!
        val targets = setOf(GardenMapMoveTarget.GrowingArea, GardenMapMoveTarget.Planting(planting.id))
        service.applyMapEdit(map.id) { it.deleteSelection(targets) }
        service.selectedMap shouldBe before.copy(growingArea = null, beds = emptyList(), plantings = emptyList())
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
    }

    @Test
    fun `deleting one group leaves another group and standalone planting unchanged`() {
        val service = GardenMapsService()
        val map = service.createMap("Group deletion")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val bed = service.addBed("Bed", GardenPolygon.square(4.0))
        val first = service.addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 2, 2, 0.4, null, 0.0, 0.2, 0.2)
        val second = service.addPlantingGroup(bed.id, CropId("lettuce"), GardenPoint(2.0, 2.0), 2, 2, 0.4, null, 0.0, 0.2, 0.2)
        val standalone = service.addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(3.0, 3.0), 0.2, 0.2))
        val before = service.selectedMap!!
        service.applyMapEdit(map.id) { it.deleteSelection(setOf(GardenMapMoveTarget.Group(first.id))) }
        service.selectedMap!!.plantingGroups shouldBe listOf(second)
        service.selectedMap!!.plantings.map { it.id } shouldBe second.memberIds + standalone.id
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
    }

    @Test
    fun `detached member transfer leaves a gap and invalid destinations are rejected`() {
        val service = GardenMapsService()
        val map = service.createMap("Detach")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val source = service.addBed("Source", GardenPolygon.square(2.0))
        val destination = service.addBed("Destination", GardenPolygon.square(2.0, 3.0, 0.0))
        service.addPlanting(destination.id, CropId("lettuce"), PlantingPlacement(GardenPoint(3.2, 0.5), 0.3, 0.3))
        val group = service.addPlantingGroup(source.id, CropId("tomatoes"), GardenPoint(0.5, 0.5), 3, 3, 0.4, null, 0.0, 0.3, 0.3)
        val member = group.memberIds[1]
        val original = service.selectedMap!!
        runCatching { original.transferToBed(GardenMapMoveTarget.Planting(member), destination.id, GardenPoint(4.0, 1.0)) }.isFailure shouldBe true
        service.detachGroupMember(map.id, member)
        val detached = service.selectedMap!!
        detached.plantingGroups.single().memberPositions shouldBe listOf(0, 2)
        val invalid = detached.transferToBed(GardenMapMoveTarget.Planting(member), destination.id, GardenPoint(5.5, 1.0))
        service.isValidMapEdit(map.id, invalid) shouldBe false
        runCatching { service.applyMapEdit(map.id) { invalid } }.isFailure shouldBe true
        service.selectedMap shouldBe detached
        val moved = detached.transferToBed(GardenMapMoveTarget.Planting(member), destination.id, GardenPoint(3.1, 0.5))
        service.isValidMapEdit(map.id, moved) shouldBe true
        moved.plantingWarnings(member).contains(PlantingWarning.OUTSIDE_BED) shouldBe true
        moved.plantingWarnings(member).contains(PlantingWarning.OVERLAP) shouldBe true
        service.applyMapEdit(map.id) { moved }
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe detached
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe original
    }

    @Test
    fun `transfer of an independent planting is previewed then committed and undone atomically`() {
        val service = GardenMapsService()
        val map = service.createMap("Transfer")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val source = service.addBed("Source", GardenPolygon.square(2.0))
        val destination = service.addBed("Destination", GardenPolygon.square(2.0, 3.0, 0.0))
        val planting = service.addPlanting(source.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.0, 1.0), 0.4, 0.3))
        val before = service.selectedMap!!
        val preview = before.transferToBed(GardenMapMoveTarget.Planting(planting.id), destination.id, GardenPoint(4.0, 1.0))

        service.selectedMap shouldBe before
        service.isValidMapEdit(map.id, preview) shouldBe true
        service.applyMapEdit(map.id) { preview }
        service.selectedMap!!.plantings.single() shouldBe planting.copy(bedId = destination.id, center = GardenPoint(4.0, 1.0))
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe preview
    }

    @Test
    fun `rotated canopy warnings reflect visible footprint`() {
        val service = GardenMapsService()
        val map = service.createMap("Footprint")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0))
        val planting = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(0.3, 1.0), 0.4, 1.0))
        service.selectedMap!!.plantingWarnings(planting.id) shouldBe emptySet()
        service.applyMapEdit(map.id) { m -> m.copy(plantings = m.plantings.map { it.copy(orientationDegrees = 90.0) }) }
        service.selectedMap!!.plantingWarnings(planting.id) shouldBe setOf(PlantingWarning.OUTSIDE_BED)
    }

    @Test
    fun `group rotation carries individual orientation without changing its adjustment`() {
        val service = GardenMapsService()
        val map = service.createMap("Group orientation")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0))
        val group = service.addPlantingGroup(bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 1, 1, 0.4, null, 30.0, 0.2, 0.4)
        service.applyMapEdit(map.id) { m -> m.copy(plantings = m.plantings.map { it.copy(orientationDegrees = 15.0) }) }
        val before = service.selectedMap!!
        service.updatePlantingGroup(map.id, group.copy(orientationDegrees = 75.0))
        service.selectedMap!!.plantings.single().orientationDegrees shouldBe 60.0
        service.selectedMap!!.plantings.single().guidanceOffsetDegrees shouldBe 30.0
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
    }

    @Test
    fun `planting orientation and size edit is one undoable action`() {
        val service = GardenMapsService()
        val map = service.createMap("Orientation")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0))
        val planting = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.0, 1.0), 0.2, 0.4))
        service.updatePlantingGuidance(planting.id, PlantingGuidance(0.7, 0.9))
        val before = service.selectedMap!!
        service.applyMapEdit(map.id) { current ->
            current.copy(plantings = current.plantings.map {
                if (it.id == planting.id) it.copy(widthMeters = 0.5, heightMeters = 0.8, orientationDegrees = 45.0) else it
            })
        }
        val after = service.selectedMap!!
        val edited = after.plantings.single()
        edited.orientationDegrees shouldBe 45.0
        edited.guidance shouldBe before.plantings.single().guidance
        edited.center shouldBe planting.center
        edited.cropId shouldBe planting.cropId
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe after
    }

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
    fun `bulk movement carries selected descendants only once and undoes together`() {
        val service = GardenMapsService()
        val map = service.createMap("Bulk")
        service.setGrowingArea(GardenPolygon.square(8.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0, 1.0, 1.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(2.0, 2.0), 2, 2, 0.4, null, 0.0, 0.2, 0.2,
        )
        val before = service.selectedMap!!
        service.applyMapEdit(map.id) {
            it.translate(
                setOf(
                    GardenMapMoveTarget.Bed(bed.id),
                    GardenMapMoveTarget.Group(group.id),
                    GardenMapMoveTarget.Planting(group.memberIds.first()),
                ),
                1.0, 1.0,
            )
        }
        val moved = service.selectedMap!!
        moved.beds.single().polygon shouldBe GardenPolygon.square(3.0, 2.0, 2.0)
        moved.plantingGroups.single().origin shouldBe GardenPoint(3.0, 3.0)
        moved.plantings.map { it.center } shouldBe listOf(GardenPoint(3.0, 3.0), GardenPoint(3.4, 3.0))
        moved.plantings.map { it.bedId } shouldBe before.plantings.map { it.bedId }
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe moved
    }

    @Test
    fun `selected Group and member move only once without their Bed`() {
        val service = GardenMapsService()
        val map = service.createMap("Group and member")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val bed = service.addBed("Bed", GardenPolygon.square(4.0, 1.0, 1.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(2.0, 2.0), 2, 2, 0.5, null, 0.0, 0.2, 0.2,
        )
        service.applyMapEdit(map.id) {
            it.translate(setOf(GardenMapMoveTarget.Group(group.id), GardenMapMoveTarget.Planting(group.memberIds[1])), 1.0, 0.0)
        }
        val moved = service.selectedMap!!
        moved.beds.single() shouldBe bed
        moved.plantingGroups.single().origin shouldBe GardenPoint(3.0, 2.0)
        moved.plantings.map { it.center } shouldBe listOf(GardenPoint(3.0, 2.0), GardenPoint(3.5, 2.0))
        moved.plantingGroups.single().memberIds shouldBe group.memberIds
    }

    @Test
    fun `moving a bed carries adjusted members and undoes as one edit`() {
        val service = GardenMapsService()
        val map = service.createMap("Movement")
        service.setGrowingArea(GardenPolygon.square(8.0))
        val bed = service.addBed("Bed", GardenPolygon.square(3.0, 1.0, 1.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(2.0, 2.0), 2, 2, 0.4, null, 0.0, 0.2, 0.2,
        )
        service.updatePlanting(group.memberIds.first(), PlantingPlacement(GardenPoint(2.2, 2.1), 0.2, 0.2))
        val before = service.selectedMap!!

        service.applyMapEdit(map.id) { it.translate(GardenMapMoveTarget.Bed(bed.id), 1.0, 2.0) }
        val moved = service.selectedMap!!
        moved.beds.single().polygon shouldBe GardenPolygon.square(3.0, 2.0, 3.0)
        moved.plantingGroups.single().origin shouldBe GardenPoint(3.0, 4.0)
        moved.plantings.first().center shouldBe GardenPoint(3.2, 4.1)
        moved.plantings.map { it.bedId } shouldBe before.plantings.map { it.bedId }
        service.undo(map.id) shouldBe true
        service.selectedMap shouldBe before
        service.redo(map.id) shouldBe true
        service.selectedMap shouldBe moved
    }

    @Test
    fun `group movement preserves adjusted positions and ownership across bed boundaries`() {
        val service = GardenMapsService()
        val map = service.createMap("Groups")
        service.setGrowingArea(GardenPolygon.square(6.0))
        val bed = service.addBed("First", GardenPolygon.square(2.0))
        service.addBed("Second", GardenPolygon.square(2.0, 3.0, 0.0))
        val group = service.addPlantingGroup(
            bed.id, CropId("tomatoes"), GardenPoint(1.0, 1.0), 2, 2, 0.5, null, 0.0, 0.2, 0.2,
        )
        service.updatePlanting(group.memberIds[1], PlantingPlacement(GardenPoint(1.75, 1.25), 0.2, 0.2))
        service.applyMapEdit(map.id) { it.translate(GardenMapMoveTarget.Group(group.id), 3.0, 0.0) }
        val moved = service.selectedMap!!
        moved.plantingGroups.single().origin shouldBe GardenPoint(4.0, 1.0)
        moved.plantings.map { it.center } shouldBe listOf(GardenPoint(4.0, 1.0), GardenPoint(4.75, 1.25))
        moved.plantings.map { it.bedId } shouldBe listOf(bed.id, bed.id)
        moved.plantingWarnings(group.memberIds.first()).contains(PlantingWarning.OUTSIDE_BED) shouldBe true
    }

    @Test
    fun `invalid standalone move rejects the whole edit without a history entry`() {
        val service = GardenMapsService()
        val map = service.createMap("Invalid")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0))
        val planting = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.0, 1.0), 0.2, 0.2))
        val before = service.selectedMap
        runCatching {
            service.applyMapEdit(map.id) { it.translate(GardenMapMoveTarget.Planting(planting.id), 2.0, 0.0) }
        }.isFailure shouldBe true
        service.selectedMap shouldBe before
        service.undo(map.id) shouldBe true
        service.selectedMap!!.plantings shouldBe emptyList()
    }

    @Test
    fun `footprint overlap and outside bed warnings do not prevent movement`() {
        val service = GardenMapsService()
        val map = service.createMap("Warnings")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0))
        val first = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(0.5, 0.5), 1.0, 1.0))
        service.addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(0.9, 0.5), 0.5, 0.5))
        val preview = service.selectedMap!!.translate(GardenMapMoveTarget.Planting(first.id), -0.3, 0.0)
        service.isValidMapEdit(map.id, preview) shouldBe true
        service.applyMapEdit(map.id) { preview }
        service.selectedMap!!.plantingWarnings(first.id) shouldBe setOf(PlantingWarning.OUTSIDE_BED, PlantingWarning.OVERLAP)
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
