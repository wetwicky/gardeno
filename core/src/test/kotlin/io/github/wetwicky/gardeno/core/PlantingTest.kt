package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PlantingTest {
    @Test
    fun `plantings report physical overlap and crossing without preventing saving`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0, 1.0, 1.0))
        val first = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.2, 1.2), 1.0, 1.0))
        val second = service.addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(1.6, 1.6), 0.4, 0.4))

        service.selectedMap!!.plantingWarnings(first.id) shouldBe setOf(PlantingWarning.OUTSIDE_BED, PlantingWarning.OVERLAP)
        service.selectedMap!!.plantingWarnings(second.id) shouldBe setOf(PlantingWarning.OVERLAP)
        service.updatePlanting(first.id, PlantingPlacement(GardenPoint(2.5, 2.5), 1.0, 1.0))
        service.selectedMap!!.plantingWarnings(first.id) shouldBe emptySet()
        service.selectedMap!!.plantings.size shouldBe 2
    }

    @Test
    fun `touching footprints and a footprint on the bed boundary do not warn`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(4.0))
        val bed = service.addBed("Bed", GardenPolygon.square(2.0, 1.0, 1.0))
        val left = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(1.5, 1.5), 1.0, 1.0))
        val right = service.addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(2.5, 1.5), 1.0, 1.0))
        service.selectedMap!!.plantingWarnings(left.id) shouldBe emptySet()
        service.selectedMap!!.plantingWarnings(right.id) shouldBe emptySet()
    }

    @Test
    fun `concave bed notch crossing warns even when footprint corners are inside`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(5.0))
        val bed = service.addBed("Notch", GardenPolygon(listOf(
            GardenPoint(0.0, 0.0), GardenPoint(5.0, 0.0), GardenPoint(5.0, 5.0),
            GardenPoint(3.0, 5.0), GardenPoint(2.5, 3.0), GardenPoint(2.0, 5.0), GardenPoint(0.0, 5.0),
        )))
        val planting = service.addPlanting(bed.id, CropId("tomatoes"), PlantingPlacement(GardenPoint(2.5, 2.5), 3.0, 2.0))
        service.selectedMap!!.plantingWarnings(planting.id) shouldBe setOf(PlantingWarning.OUTSIDE_BED)
    }

    @Test
    fun `planting requires a valid crop center and positive custom dimensions`() {
        val service = GardenMapsService()
        service.createMap("Garden")
        service.setGrowingArea(GardenPolygon.square(3.0))
        val bed = service.addBed("Bed", GardenPolygon.square(1.0))
        assertThrows<IllegalArgumentException> { service.addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(2.0, 2.0), 1.0, 1.0)) }
        assertThrows<IllegalArgumentException> { service.addPlanting(bed.id, CropId("lettuce"), PlantingPlacement(GardenPoint(0.5, 0.5), 0.0, 1.0)) }
        assertThrows<IllegalArgumentException> { service.addPlanting(bed.id, CropId("unknown"), PlantingPlacement(GardenPoint(0.5, 0.5), 1.0, 1.0)) }
        service.selectedMap!!.plantings shouldBe emptyList()
    }
}
