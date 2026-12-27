package io.github.wetwicky.gardeno.core

import kotlin.math.abs

private val Planting.left get() = center.xMeters - widthMeters / 2
private val Planting.right get() = center.xMeters + widthMeters / 2
private val Planting.bottom get() = center.yMeters - heightMeters / 2
private val Planting.top get() = center.yMeters + heightMeters / 2

internal fun Planting.overlaps(other: Planting): Boolean =
    left < other.right && right > other.left && bottom < other.top && top > other.bottom

internal fun GardenPolygon.containsFootprint(planting: Planting): Boolean {
    val corners = listOf(
        GardenPoint(planting.left, planting.bottom), GardenPoint(planting.right, planting.bottom),
        GardenPoint(planting.right, planting.top), GardenPoint(planting.left, planting.top),
    )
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
