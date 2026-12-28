package io.github.wetwicky.gardeno.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun Planting.canopyCorners(): List<GardenPoint> {
    val angle = Math.toRadians(orientationDegrees)
    val c = cos(angle)
    val s = sin(angle)
    return listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1).map { (sx, sy) ->
        val x = sx * widthMeters / 2
        val y = sy * heightMeters / 2
        GardenPoint(center.xMeters + x * c - y * s, center.yMeters + x * s + y * c)
    }
}

internal fun Planting.overlaps(other: Planting): Boolean {
    val a = canopyCorners()
    val b = other.canopyCorners()
    return listOf(a, b).all { rectangle ->
        (0..1).all { i ->
            val start = rectangle[i]
            val end = rectangle[i + 1]
            val nx = -(end.yMeters - start.yMeters)
            val ny = end.xMeters - start.xMeters
            val first = a.map { it.xMeters * nx + it.yMeters * ny }
            val second = b.map { it.xMeters * nx + it.yMeters * ny }
            first.min() < second.max() && first.max() > second.min()
        }
    }
}

internal fun GardenPolygon.containsFootprint(planting: Planting): Boolean {
    val corners = planting.canopyCorners()
    if (!corners.all(::contains)) return false
    // Test every interval split by a boundary intersection, including crossings through a concave vertex.
    return corners.indices.all { i ->
        val a = corners[i]
        val b = corners[(i + 1) % corners.size]
        val dx = b.xMeters - a.xMeters
        val dy = b.yMeters - a.yMeters
        val cuts = mutableListOf(0.0, 1.0)
        edges.forEach { edge ->
            val c = edge.start
            val ex = edge.end.xMeters - c.xMeters
            val ey = edge.end.yMeters - c.yMeters
            val cross = dx * ey - dy * ex
            if (abs(cross) > 1e-12) {
                val cx = c.xMeters - a.xMeters
                val cy = c.yMeters - a.yMeters
                val t = (cx * ey - cy * ex) / cross
                val u = (cx * dy - cy * dx) / cross
                if (t in 0.0..1.0 && u in 0.0..1.0) cuts.add(t)
            } else if (abs((c.xMeters - a.xMeters) * dy - (c.yMeters - a.yMeters) * dx) < 1e-12) {
                val denominator = dx * dx + dy * dy
                listOf(edge.start, edge.end).forEach { p ->
                    val t = ((p.xMeters - a.xMeters) * dx + (p.yMeters - a.yMeters) * dy) / denominator
                    if (t in 0.0..1.0) cuts.add(t)
                }
            }
        }
        cuts.sorted().zipWithNext().all { (start, end) ->
            val t = (start + end) / 2
            contains(GardenPoint(a.xMeters + dx * t, a.yMeters + dy * t))
        }
    }
}
