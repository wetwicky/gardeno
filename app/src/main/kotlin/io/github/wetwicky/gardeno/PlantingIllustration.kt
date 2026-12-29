package io.github.wetwicky.gardeno

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import io.github.wetwicky.gardeno.core.Planting
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private data class Petal(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val color: Color,
    val angle: Float = 0f,
) {
    fun contains(point: Offset): Boolean {
        val radians = Math.toRadians(angle.toDouble())
        val dx = point.x - x
        val dy = point.y - y
        val localX = dx * cos(radians) + dy * sin(radians)
        val localY = -dx * sin(radians) + dy * cos(radians)
        return (localX / (width / 2)) * (localX / (width / 2)) +
            (localY / (height / 2)) * (localY / (height / 2)) <= 1.0
    }
}

private val stem = Color(0xFF416C39)
private val leaf = Color(0xFF629B50)
private val leafLight = Color(0xFF8FBC6C)

private val foliage = listOf(
    Petal(0f, -0.43f, 0.09f, 0.87f, stem),
    Petal(-0.19f, -0.56f, 0.36f, 0.17f, leaf, 35f),
    Petal(0.19f, -0.67f, 0.36f, 0.17f, leaf, -35f),
    Petal(-0.17f, -0.29f, 0.34f, 0.16f, leafLight, 30f),
    Petal(0.18f, -0.34f, 0.34f, 0.16f, leaf, -30f),
)

private val tomato = foliage + listOf(
    Petal(-0.21f, -0.33f, 0.29f, 0.27f, Color(0xFFB44E37)),
    Petal(-0.21f, -0.34f, 0.25f, 0.23f, Color(0xFFDD5943)),
    Petal(0.20f, -0.21f, 0.32f, 0.30f, Color(0xFFB44E37)),
    Petal(0.20f, -0.22f, 0.28f, 0.26f, Color(0xFFE86C50)),
    Petal(0f, -0.58f, 0.25f, 0.24f, Color(0xFFB44E37)),
    Petal(0f, -0.59f, 0.21f, 0.20f, Color(0xFFF0805F)),
    Petal(-0.25f, -0.39f, 0.06f, 0.04f, Color(0xFFFFBFA0), -25f),
    Petal(0.15f, -0.28f, 0.07f, 0.04f, Color(0xFFFFBFA0), -25f),
)

private val carrot = listOf(
    Petal(0f, -0.66f, 0.07f, 0.65f, stem),
    Petal(-0.13f, -0.70f, 0.25f, 0.18f, leaf, 50f),
    Petal(0.14f, -0.75f, 0.25f, 0.18f, leaf, -50f),
    Petal(0f, -0.84f, 0.16f, 0.26f, leafLight),
    Petal(0f, -0.31f, 0.44f, 0.60f, Color(0xFFB96537)),
    Petal(0f, -0.34f, 0.38f, 0.53f, Color(0xFFEA914E)),
    Petal(0f, -0.07f, 0.16f, 0.20f, Color(0xFFEA914E)),
    Petal(-0.08f, -0.38f, 0.11f, 0.025f, Color(0xFFB96537), 15f),
    Petal(0.08f, -0.25f, 0.10f, 0.025f, Color(0xFFB96537), -15f),
)

private val lettuce = listOf(
    Petal(0f, -0.36f, 0.83f, 0.61f, Color(0xFF51874A)),
    Petal(-0.22f, -0.43f, 0.34f, 0.49f, leaf, -25f),
    Petal(0.22f, -0.43f, 0.34f, 0.49f, leaf, 25f),
    Petal(0f, -0.50f, 0.39f, 0.55f, leafLight),
    Petal(-0.11f, -0.39f, 0.22f, 0.38f, Color(0xFFB5D78C), -28f),
    Petal(0.11f, -0.39f, 0.22f, 0.38f, Color(0xFFB5D78C), 28f),
    Petal(0f, -0.29f, 0.10f, 0.34f, Color(0xFF709D5C)),
)

private val cabbage = listOf(
    Petal(0f, -0.37f, 0.84f, 0.65f, Color(0xFF507D69)),
    Petal(-0.21f, -0.38f, 0.38f, 0.52f, Color(0xFF75A48B), -25f),
    Petal(0.21f, -0.38f, 0.38f, 0.52f, Color(0xFF75A48B), 25f),
    Petal(0f, -0.38f, 0.49f, 0.50f, Color(0xFFAACFA9)),
    Petal(0f, -0.37f, 0.30f, 0.36f, Color(0xFF83B99A)),
    Petal(0f, -0.40f, 0.15f, 0.24f, Color(0xFFD1E6BE)),
)

private val pepper = foliage + listOf(
    Petal(0f, -0.29f, 0.55f, 0.55f, Color(0xFFB18032)),
    Petal(-0.13f, -0.29f, 0.26f, 0.48f, Color(0xFFE6B84D)),
    Petal(0.13f, -0.29f, 0.26f, 0.48f, Color(0xFFE6B84D)),
    Petal(0f, -0.30f, 0.22f, 0.49f, Color(0xFFF2C85D)),
    Petal(-0.11f, -0.42f, 0.06f, 0.11f, Color(0xFFFFE6A0), 25f),
)

private val strawberry = foliage + listOf(
    Petal(-0.17f, -0.23f, 0.27f, 0.33f, Color(0xFFB54539), -12f),
    Petal(-0.17f, -0.24f, 0.23f, 0.28f, Color(0xFFE56755), -12f),
    Petal(0.18f, -0.20f, 0.28f, 0.34f, Color(0xFFB54539), 12f),
    Petal(0.18f, -0.21f, 0.24f, 0.29f, Color(0xFFE56755), 12f),
    Petal(-0.18f, -0.24f, 0.025f, 0.035f, Color(0xFFFFE2A3)),
    Petal(0.17f, -0.21f, 0.025f, 0.035f, Color(0xFFFFE2A3)),
)

private fun illustratedPlant(crop: String): List<Petal> = when (crop) {
    "tomatoes", "cherry-tomatoes" -> tomato
    "carrots" -> carrot
    "lettuce" -> lettuce
    "cabbage" -> cabbage
    "peppers" -> pepper
    "strawberries" -> strawberry
    else -> foliage
}

internal fun Planting.artworkWidth(viewport: GardenMapCanvasViewport, size: Size): Float =
    (max(widthMeters, heightMeters) * viewport.pixelsPerMeter(size)).toFloat()

internal fun Planting.artworkContains(
    point: Offset,
    viewport: GardenMapCanvasViewport,
    size: Size,
    density: Float,
): Boolean {
    val center = viewport.worldToCanvas(center, size)
    val width = artworkWidth(viewport, size)
    if (width < 48f * density) return (point - center).getDistance() <= 24f * density
    val normalized = (point - center) / width
    return illustratedPlant(cropId.value).any { it.contains(normalized) }
}

internal fun DrawScope.drawPlantingIllustration(
    planting: Planting,
    viewport: GardenMapCanvasViewport,
    size: Size,
    density: Float,
    cropCue: String,
) {
    val center = viewport.worldToCanvas(planting.center, size)
    val width = planting.artworkWidth(viewport, size)
    if (width < 48f * density) {
        drawCircle(Color.White, radius = 24f * density, center = center)
        drawCircle(stem, radius = 24f * density, center = center, style = Stroke(width = 1.5f * density))
    }
    val drawnWidth = if (width < 48f * density) 28f * density else width
    val anchor = if (width < 48f * density) center + Offset(0f, 8f * density) else center
    illustratedPlant(planting.cropId.value).forEach { petal ->
        val middle = anchor + Offset(petal.x * drawnWidth, petal.y * drawnWidth)
        rotate(petal.angle, middle) {
            drawOval(
                petal.color,
                middle - Offset(petal.width * drawnWidth / 2, petal.height * drawnWidth / 2),
                Size(petal.width * drawnWidth, petal.height * drawnWidth),
            )
        }
    }
    if (width < 48f * density) {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(35, 54, 35)
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 10f * density
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        drawContext.canvas.nativeCanvas.drawText(cropCue, center.x, center.y + 19f * density, paint)
    }
}

internal fun List<Planting>.inGroundDepthOrder(): List<Planting> =
    sortedByDescending { it.center.yMeters }
