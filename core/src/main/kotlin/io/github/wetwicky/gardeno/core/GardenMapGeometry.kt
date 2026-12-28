package io.github.wetwicky.gardeno.core

import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Serializable
data class GardenPoint(val xMeters: Double, val yMeters: Double) {
    init {
        require(xMeters.isFinite() && yMeters.isFinite())
    }
}

@Serializable
data class GardenSegment(
    val start: GardenPoint,
    val end: GardenPoint,
    val lengthMeters: Double,
    val directionDegrees: Double,
)

/** A simple, implicitly closed polygon whose coordinates are stored in physical metres. */
@Serializable
data class GardenPolygon(val vertices: List<GardenPoint>) {
    init {
        require(vertices.size >= MINIMUM_VERTEX_COUNT)
        require(vertices.indices.all { index -> vertices[index] != vertices[(index + 1) % vertices.size] })
        require(abs(signedArea(vertices)) > MINIMUM_AREA_SQUARE_METERS)
        require(isSimple(vertices))
    }

    val edges: List<GardenSegment>
        get() = vertices.indices.map { index ->
            val start = vertices[index]
            val end = vertices[(index + 1) % vertices.size]
            val dx = end.xMeters - start.xMeters
            val dy = end.yMeters - start.yMeters
            GardenSegment(start, end, hypot(dx, dy), normalizeDegrees(Math.toDegrees(atan2(dy, dx))))
        }

    val areaSquareMeters: Double
        get() = abs(signedArea(vertices))

    fun moveEdge(index: Int, dx: Double, dy: Double): GardenPolygon {
        require(index in vertices.indices && dx.isFinite() && dy.isFinite())
        val next = (index + 1) % vertices.size
        return GardenPolygon(vertices.mapIndexed { i, point ->
            if (i == index || i == next) GardenPoint(point.xMeters + dx, point.yMeters + dy) else point
        })
    }

    fun withEdge(index: Int, lengthMeters: Double, directionDegrees: Double): GardenPolygon {
        require(index in edges.indices)
        require(lengthMeters.isFinite() && lengthMeters > 0.0)
        require(directionDegrees.isFinite())
        val radians = Math.toRadians(directionDegrees)
        val dx = zeroIfTiny(lengthMeters * cos(radians))
        val dy = zeroIfTiny(lengthMeters * sin(radians))
        val updated = vertices.toMutableList()
        if (index == vertices.lastIndex) {
            val fixedEnd = vertices.first()
            updated[index] = GardenPoint(fixedEnd.xMeters - dx, fixedEnd.yMeters - dy)
        } else {
            val oldEnd = vertices[index + 1]
            val shiftX = vertices[index].xMeters + dx - oldEnd.xMeters
            val shiftY = vertices[index].yMeters + dy - oldEnd.yMeters
            for (vertexIndex in index + 1 until vertices.size) {
                val point = vertices[vertexIndex]
                updated[vertexIndex] = GardenPoint(point.xMeters + shiftX, point.yMeters + shiftY)
            }
        }
        return GardenPolygon(updated)
    }

    /** Adds a connected corner by splitting the longest edge without changing the existing outline. */
    fun withAddedSegment(): GardenPolygon {
        val splitIndex = edges.indices.maxBy { edges[it].lengthMeters }
        val edge = edges[splitIndex]
        val midpoint = GardenPoint(
            (edge.start.xMeters + edge.end.xMeters) / 2.0,
            (edge.start.yMeters + edge.end.yMeters) / 2.0,
        )
        return GardenPolygon(vertices.toMutableList().apply { add(splitIndex + 1, midpoint) })
    }

    fun contains(other: GardenPolygon): Boolean =
        other.vertices.all(::contains) &&
            other.edges.none { candidate -> edges.any { boundary -> properlyIntersects(candidate.start, candidate.end, boundary.start, boundary.end) } }

    fun contains(point: GardenPoint): Boolean {
        var inside = false
        for (index in vertices.indices) {
            val start = vertices[index]
            val end = vertices[(index + 1) % vertices.size]
            if (isOnSegment(point, start, end)) return true
            val crosses = (start.yMeters > point.yMeters) != (end.yMeters > point.yMeters) &&
                point.xMeters < (end.xMeters - start.xMeters) * (point.yMeters - start.yMeters) /
                (end.yMeters - start.yMeters) + start.xMeters
            if (crosses) inside = !inside
        }
        return inside
    }

    companion object {
        fun rectangle(widthMeters: Double, heightMeters: Double, xMeters: Double = 0.0, yMeters: Double = 0.0) =
            fromDimensions(widthMeters, heightMeters, xMeters, yMeters)

        fun square(sideMeters: Double, xMeters: Double = 0.0, yMeters: Double = 0.0) =
            fromDimensions(sideMeters, sideMeters, xMeters, yMeters)

        fun triangle(widthMeters: Double, heightMeters: Double, xMeters: Double = 0.0, yMeters: Double = 0.0) =
            GardenPolygon(
                listOf(
                    GardenPoint(xMeters, yMeters),
                    GardenPoint(xMeters + positive(widthMeters), yMeters),
                    GardenPoint(xMeters, yMeters + positive(heightMeters)),
                ),
            )

        private fun fromDimensions(width: Double, height: Double, x: Double, y: Double): GardenPolygon {
            val validWidth = positive(width)
            val validHeight = positive(height)
            require(x.isFinite() && y.isFinite())
            return GardenPolygon(
                listOf(
                    GardenPoint(x, y),
                    GardenPoint(x + validWidth, y),
                    GardenPoint(x + validWidth, y + validHeight),
                    GardenPoint(x, y + validHeight),
                ),
            )
        }

        private fun positive(value: Double): Double {
            require(value.isFinite() && value > 0.0)
            return value
        }

        private fun zeroIfTiny(value: Double): Double = if (abs(value) < GEOMETRY_EPSILON) 0.0 else value

        private fun signedArea(points: List<GardenPoint>): Double =
            points.indices.sumOf { index ->
                val current = points[index]
                val next = points[(index + 1) % points.size]
                current.xMeters * next.yMeters - next.xMeters * current.yMeters
            } / 2.0

        private fun isSimple(points: List<GardenPoint>): Boolean {
            val edgeCount = points.size
            for (first in 0 until edgeCount) {
                for (second in first + 1 until edgeCount) {
                    if (second == first + 1) {
                        if (adjacentEdgesOverlap(points[first], points[second], points[(second + 1) % edgeCount])) return false
                        continue
                    }
                    if (first == 0 && second == edgeCount - 1) {
                        if (adjacentEdgesOverlap(points[second], points[first], points[(first + 1) % edgeCount])) return false
                        continue
                    }
                    if (segmentsIntersect(
                            points[first],
                            points[(first + 1) % edgeCount],
                            points[second],
                            points[(second + 1) % edgeCount],
                        )
                    ) return false
                }
            }
            return true
        }

        private fun adjacentEdgesOverlap(firstStart: GardenPoint, shared: GardenPoint, secondEnd: GardenPoint): Boolean =
            orientation(firstStart, shared, secondEnd) == 0.0 &&
                (isOnSegment(secondEnd, firstStart, shared) || isOnSegment(firstStart, shared, secondEnd))

        private fun segmentsIntersect(a: GardenPoint, b: GardenPoint, c: GardenPoint, d: GardenPoint): Boolean {
            val abC = orientation(a, b, c)
            val abD = orientation(a, b, d)
            val cdA = orientation(c, d, a)
            val cdB = orientation(c, d, b)
            if (abC == 0.0 && isOnSegment(c, a, b)) return true
            if (abD == 0.0 && isOnSegment(d, a, b)) return true
            if (cdA == 0.0 && isOnSegment(a, c, d)) return true
            if (cdB == 0.0 && isOnSegment(b, c, d)) return true
            return (abC > 0.0) != (abD > 0.0) && (cdA > 0.0) != (cdB > 0.0)
        }

        private fun properlyIntersects(a: GardenPoint, b: GardenPoint, c: GardenPoint, d: GardenPoint): Boolean {
            val abC = orientation(a, b, c)
            val abD = orientation(a, b, d)
            val cdA = orientation(c, d, a)
            val cdB = orientation(c, d, b)
            return oppositeSigns(abC, abD) && oppositeSigns(cdA, cdB)
        }

        private fun oppositeSigns(first: Double, second: Double): Boolean =
            (first > GEOMETRY_EPSILON && second < -GEOMETRY_EPSILON) ||
                (first < -GEOMETRY_EPSILON && second > GEOMETRY_EPSILON)

        private fun orientation(a: GardenPoint, b: GardenPoint, c: GardenPoint): Double =
            (b.xMeters - a.xMeters) * (c.yMeters - a.yMeters) -
                (b.yMeters - a.yMeters) * (c.xMeters - a.xMeters)

        private fun isOnSegment(point: GardenPoint, start: GardenPoint, end: GardenPoint): Boolean =
            abs(orientation(start, end, point)) < GEOMETRY_EPSILON &&
                point.xMeters >= minOf(start.xMeters, end.xMeters) - GEOMETRY_EPSILON &&
                point.xMeters <= maxOf(start.xMeters, end.xMeters) + GEOMETRY_EPSILON &&
                point.yMeters >= minOf(start.yMeters, end.yMeters) - GEOMETRY_EPSILON &&
                point.yMeters <= maxOf(start.yMeters, end.yMeters) + GEOMETRY_EPSILON

        private fun normalizeDegrees(degrees: Double): Double = ((degrees % 360.0) + 360.0) % 360.0

        private const val MINIMUM_VERTEX_COUNT = 3
        private const val MINIMUM_AREA_SQUARE_METERS = 1e-8
        private const val GEOMETRY_EPSILON = 1e-9
    }
}

fun GardenMapUnits.toDisplay(meters: Double): Double {
    require(meters.isFinite())
    return if (this == GardenMapUnits.METRIC) meters else meters * FEET_PER_METER
}

fun GardenMapUnits.toMeters(displayDistance: Double): Double {
    require(displayDistance.isFinite())
    return if (this == GardenMapUnits.METRIC) displayDistance else displayDistance / FEET_PER_METER
}

fun GardenMapUnits.formatMeters(meters: Double, locale: Locale = Locale.ROOT): String =
    String.format(locale, "%.2f %s", toDisplay(meters), if (this == GardenMapUnits.METRIC) "m" else "ft")

private const val FEET_PER_METER = 3.280839895
