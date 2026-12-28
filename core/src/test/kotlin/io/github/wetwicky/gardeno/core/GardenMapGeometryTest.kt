package io.github.wetwicky.gardeno.core

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.util.Locale

class GardenMapGeometryTest {
    @Test
    fun `moving a polygon edge preserves the other vertices`() {
        val polygon = GardenPolygon.square(4.0)

        polygon.moveEdge(1, 1.0, 0.5).vertices shouldBe listOf(
            GardenPoint(0.0, 0.0),
            GardenPoint(5.0, 0.5),
            GardenPoint(5.0, 4.5),
            GardenPoint(0.0, 4.0),
        )
    }
    @Test
    fun `editing an edge changes its length and direction while every edge stays connected`() {
        val outline = GardenPolygon.rectangle(widthMeters = 4.0, heightMeters = 3.0)
            .withEdge(index = 0, lengthMeters = 5.0, directionDegrees = 0.0)

        outline.vertices shouldContainExactly listOf(
            GardenPoint(0.0, 0.0),
            GardenPoint(5.0, 0.0),
            GardenPoint(5.0, 3.0),
            GardenPoint(1.0, 3.0),
        )
        outline.edges.map { it.lengthMeters } shouldContainExactly listOf(5.0, 3.0, 4.0, kotlin.math.sqrt(10.0))
        outline.edges.last().end shouldBe outline.edges.first().start
    }

    @Test
    fun `a shape shortcut and appended segment produce a closed straight-sided outline`() {
        val outline = GardenPolygon.square(sideMeters = 2.0).withAddedSegment()

        outline.vertices.size shouldBe 5
        outline.edges.size shouldBe 5
        outline.edges.last().end shouldBe outline.edges.first().start
        outline.areaSquareMeters shouldBe 4.0
    }

    @Test
    fun `editing a segment direction moves connected corners without opening the outline`() {
        val outline = GardenPolygon.rectangle(4.0, 3.0).withEdge(0, 5.0, 90.0)

        outline.vertices shouldContainExactly listOf(
            GardenPoint(0.0, 0.0),
            GardenPoint(0.0, 5.0),
            GardenPoint(0.0, 8.0),
            GardenPoint(-4.0, 8.0),
        )
        outline.edges.first().directionDegrees shouldBe 90.0
        outline.edges.last().end shouldBe outline.edges.first().start
    }

    @Test
    fun `editing the closing segment preserves its connection to the first corner`() {
        val outline = GardenPolygon.rectangle(4.0, 3.0).withEdge(3, 5.0, 270.0)

        outline.vertices.last() shouldBe GardenPoint(0.0, 5.0)
        outline.edges.last().lengthMeters shouldBe 5.0
        outline.edges.last().end shouldBe outline.vertices.first()
    }

    @Test
    fun `bed outline cannot cross a concave growing area notch`() {
        val growingArea = GardenPolygon(
            listOf(
                GardenPoint(0.0, 0.0),
                GardenPoint(5.0, 0.0),
                GardenPoint(5.0, 5.0),
                GardenPoint(4.0, 5.0),
                GardenPoint(4.0, 1.0),
                GardenPoint(1.0, 1.0),
                GardenPoint(1.0, 5.0),
                GardenPoint(0.0, 5.0),
            ),
        )
        val bedAcrossNotch = GardenPolygon.rectangle(4.0, 1.0, 0.5, 2.5)

        growingArea.contains(bedAcrossNotch) shouldBe false
    }

    @Test
    fun `unit display formats known distances and converts them back to metres`() {
        val physicalLengthMeters = 4.0
        val imperialDisplay = GardenMapUnits.IMPERIAL.formatMeters(physicalLengthMeters)

        imperialDisplay shouldBe "13.12 ft"
        GardenMapUnits.METRIC.formatMeters(physicalLengthMeters) shouldBe "4.00 m"
        GardenMapUnits.METRIC.formatMeters(3.5, Locale.CANADA_FRENCH) shouldBe "3,50 m"
        GardenMapUnits.IMPERIAL.toMeters(GardenMapUnits.IMPERIAL.toDisplay(physicalLengthMeters)) shouldBe physicalLengthMeters
    }

    @Test
    fun `polygon factories reject nonphysical dimensions`() {
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            GardenPolygon.rectangle(widthMeters = 0.0, heightMeters = 2.0)
        }
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            GardenPolygon(listOf(GardenPoint(0.0, 0.0), GardenPoint(2.0, 2.0), GardenPoint(0.0, 2.0), GardenPoint(2.0, 0.0)))
        }
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            GardenPolygon(listOf(GardenPoint(0.0, 0.0), GardenPoint(2.0, 0.0), GardenPoint(1.0, 0.0), GardenPoint(1.0, 2.0)))
        }
    }

    @Test
    fun `selected map keeps separate beds inside its growing area`() {
        val service = GardenMapsService()
        service.createMap("Back yard")
        val area = GardenPolygon.rectangle(widthMeters = 6.0, heightMeters = 4.0)
        service.setGrowingArea(area)
        service.addBed("North", GardenPolygon.rectangle(1.0, 1.0, 1.0, 1.0))
        service.addBed("South", GardenPolygon.rectangle(1.0, 1.0, 3.0, 1.0))

        service.selectedMap?.beds?.map { it.name } shouldContainExactly listOf("North", "South")
        service.selectedMap?.growingArea shouldBe area
        val north = service.selectedMap!!.beds.first()
        val editedNorth = north.polygon.withEdge(0, 1.5, 0.0)
        service.updateBedGeometry(north.id, editedNorth)
        service.selectedMap?.beds?.first()?.polygon shouldBe editedNorth
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            service.addBed("Outside", GardenPolygon.rectangle(1.0, 1.0, 6.0, 1.0))
        }
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            service.setGrowingArea(GardenPolygon.square(1.0))
        }
        service.selectedMap?.growingArea shouldBe area
    }
}
