package io.github.wetwicky.gardeno

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import io.github.wetwicky.gardeno.core.CropId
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

private val eggplant = foliage + listOf(
    Petal(0f, -0.31f, 0.43f, 0.55f, Color(0xFF59335F), 15f),
    Petal(-0.02f, -0.34f, 0.34f, 0.47f, Color(0xFF804A88), 15f),
    Petal(-0.10f, -0.42f, 0.07f, 0.16f, Color(0xFFB988B4), 20f),
    Petal(0f, -0.57f, 0.28f, 0.11f, stem),
)

private val pumpkin = foliage + listOf(
    Petal(0f, -0.29f, 0.72f, 0.49f, Color(0xFFB9682D)),
    Petal(-0.19f, -0.29f, 0.31f, 0.43f, Color(0xFFE78431)),
    Petal(0.19f, -0.29f, 0.31f, 0.43f, Color(0xFFE78431)),
    Petal(0f, -0.29f, 0.31f, 0.46f, Color(0xFFF29B3A)),
    Petal(0f, -0.55f, 0.10f, 0.17f, stem, 15f),
)

private fun root(color: Color, highlight: Color) = foliage + listOf(
    Petal(0f, -0.28f, 0.47f, 0.48f, color),
    Petal(-0.04f, -0.32f, 0.36f, 0.39f, highlight),
    Petal(0f, -0.06f, 0.08f, 0.15f, color),
)

private val beet = root(Color(0xFF843C4E), Color(0xFFB05A68))
private val turnip = root(Color(0xFFB18A9B), Color(0xFFF0E3D4)) + listOf(
    Petal(0f, -0.43f, 0.38f, 0.16f, Color(0xFFAA7C9C)),
)
private val radish = root(Color(0xFFA53F50), Color(0xFFD95C69)) + listOf(
    Petal(0f, -0.08f, 0.10f, 0.12f, Color(0xFFF2DDD4)),
)

private val garlic = listOf(
    Petal(-0.12f, -0.66f, 0.13f, 0.58f, leaf, -18f),
    Petal(0.10f, -0.67f, 0.13f, 0.60f, leafLight, 18f),
    Petal(0f, -0.29f, 0.55f, 0.48f, Color(0xFFBDAD98)),
    Petal(-0.15f, -0.29f, 0.23f, 0.42f, Color(0xFFF2E9D5)),
    Petal(0.15f, -0.29f, 0.23f, 0.42f, Color(0xFFF2E9D5)),
    Petal(0f, -0.29f, 0.22f, 0.46f, Color(0xFFFFF5DF)),
)
private val onion = listOf(
    Petal(-0.10f, -0.66f, 0.10f, 0.58f, leaf, -16f),
    Petal(0.10f, -0.67f, 0.10f, 0.59f, leafLight, 16f),
    Petal(0f, -0.27f, 0.53f, 0.47f, Color(0xFFAD7C43)),
    Petal(0f, -0.29f, 0.44f, 0.40f, Color(0xFFD7A45C)),
    Petal(-0.10f, -0.31f, 0.08f, 0.25f, Color(0xFFEAC98D), 12f),
)
private val leek = listOf(
    Petal(-0.20f, -0.66f, 0.16f, 0.55f, Color(0xFF518575), -35f),
    Petal(0.20f, -0.66f, 0.16f, 0.55f, Color(0xFF609586), 35f),
    Petal(0f, -0.69f, 0.18f, 0.58f, Color(0xFF78A895)),
    Petal(0f, -0.27f, 0.25f, 0.50f, Color(0xFFD9E4C4)),
    Petal(-0.04f, -0.27f, 0.08f, 0.42f, Color(0xFFF4F1D9)),
)
private val spinach = listOf(
    Petal(0f, -0.28f, 0.09f, 0.52f, stem),
    Petal(-0.22f, -0.41f, 0.31f, 0.48f, Color(0xFF4F8851), -42f),
    Petal(0.22f, -0.41f, 0.31f, 0.48f, Color(0xFF568F53), 42f),
    Petal(0f, -0.55f, 0.32f, 0.50f, Color(0xFF70A95F)),
    Petal(0f, -0.52f, 0.04f, 0.35f, Color(0xFFA7CC85)),
)

private fun florets(head: Color, light: Color) = listOf(
    Petal(0f, -0.26f, 0.22f, 0.46f, Color(0xFF78A16C)),
    Petal(-0.22f, -0.53f, 0.30f, 0.29f, head),
    Petal(0.22f, -0.53f, 0.30f, 0.29f, head),
    Petal(-0.11f, -0.68f, 0.31f, 0.31f, light),
    Petal(0.13f, -0.68f, 0.31f, 0.31f, light),
    Petal(0f, -0.52f, 0.35f, 0.32f, light),
    Petal(-0.25f, -0.27f, 0.32f, 0.16f, leaf, 30f),
    Petal(0.25f, -0.27f, 0.32f, 0.16f, leaf, -30f),
)
private val broccoli = florets(Color(0xFF386F48), Color(0xFF568C54))
private val cauliflower = florets(Color(0xFFD4D5B8), Color(0xFFF3EDD5))
private val brusselsSprouts = foliage + listOf(
    Petal(0f, -0.48f, 0.12f, 0.70f, stem),
    Petal(-0.10f, -0.25f, 0.20f, 0.20f, leafLight),
    Petal(0.10f, -0.35f, 0.20f, 0.20f, leaf),
    Petal(-0.10f, -0.47f, 0.20f, 0.20f, leafLight),
    Petal(0.10f, -0.59f, 0.20f, 0.20f, leaf),
    Petal(0f, -0.76f, 0.31f, 0.23f, leafLight),
)

private fun longFruit(dark: Color, light: Color) = foliage + listOf(
    Petal(0f, -0.30f, 0.32f, 0.60f, dark, 20f),
    Petal(-0.02f, -0.32f, 0.24f, 0.52f, light, 20f),
    Petal(-0.07f, -0.38f, 0.035f, 0.30f, Color(0xFFA4C580), 20f),
)
private val cucumber = longFruit(Color(0xFF396C47), Color(0xFF5C9B60))
private val zucchini = longFruit(Color(0xFF315C3A), Color(0xFF477E48)) + listOf(
    Petal(0.04f, -0.25f, 0.025f, 0.28f, Color(0xFF86A96A), 20f),
)
private val winterSquash = foliage + listOf(
    Petal(0f, -0.26f, 0.48f, 0.43f, Color(0xFF638268)),
    Petal(0f, -0.48f, 0.29f, 0.37f, Color(0xFF78987B)),
    Petal(-0.08f, -0.30f, 0.07f, 0.24f, Color(0xFFA7BE93), 10f),
    Petal(0f, -0.68f, 0.09f, 0.13f, stem),
)
private val corn = listOf(
    Petal(0f, -0.38f, 0.10f, 0.72f, stem),
    Petal(-0.20f, -0.34f, 0.20f, 0.53f, leaf, -38f),
    Petal(0.20f, -0.34f, 0.20f, 0.53f, leaf, 38f),
    Petal(0f, -0.53f, 0.30f, 0.55f, Color(0xFFC8983C)),
    Petal(0f, -0.53f, 0.24f, 0.49f, Color(0xFFF0CE67)),
    Petal(0f, -0.75f, 0.22f, 0.10f, Color(0xFFD7B165)),
    Petal(0f, -0.63f, 0.21f, 0.025f, Color(0xFFC8983C)),
    Petal(0f, -0.53f, 0.23f, 0.025f, Color(0xFFC8983C)),
    Petal(0f, -0.43f, 0.21f, 0.025f, Color(0xFFC8983C)),
)

private fun pods(pod: Color, width: Float) = foliage + listOf(
    Petal(-0.17f, -0.33f, width, 0.43f, pod, -35f),
    Petal(0.15f, -0.43f, width, 0.47f, pod, 30f),
    Petal(-0.17f, -0.33f, width * 0.22f, 0.28f, leafLight, -35f),
    Petal(0.15f, -0.43f, width * 0.22f, 0.30f, leafLight, 30f),
)
private val greenBeans = pods(Color(0xFF548B4C), 0.10f)
private val favaBeans = pods(Color(0xFF67985C), 0.20f)
private val peas = pods(Color(0xFF78A75D), 0.18f) + listOf(
    Petal(0.10f, -0.52f, 0.08f, 0.08f, Color(0xFFB8D38B)),
    Petal(0.15f, -0.43f, 0.08f, 0.08f, Color(0xFFB8D38B)),
    Petal(0.20f, -0.34f, 0.08f, 0.08f, Color(0xFFB8D38B)),
)
private val potato = foliage + listOf(
    Petal(-0.17f, -0.20f, 0.32f, 0.23f, Color(0xFFAC855B), -15f),
    Petal(0.16f, -0.18f, 0.33f, 0.25f, Color(0xFFC5A16D), 15f),
    Petal(-0.19f, -0.22f, 0.035f, 0.025f, Color(0xFF806443)),
    Petal(0.17f, -0.20f, 0.035f, 0.025f, Color(0xFF806443)),
)
private val rhubarb = listOf(
    Petal(-0.10f, -0.33f, 0.09f, 0.59f, Color(0xFFAA5C58), -18f),
    Petal(0.10f, -0.33f, 0.09f, 0.59f, Color(0xFFBE7066), 18f),
    Petal(-0.22f, -0.65f, 0.43f, 0.36f, leaf, -25f),
    Petal(0.22f, -0.65f, 0.43f, 0.36f, leafLight, 25f),
    Petal(0f, -0.75f, 0.36f, 0.34f, Color(0xFF79AA63)),
)
private val groundCherry = foliage + listOf(
    Petal(-0.15f, -0.29f, 0.29f, 0.34f, Color(0xFFBA8D53), -15f),
    Petal(0.16f, -0.25f, 0.29f, 0.34f, Color(0xFFD3AA68), 15f),
    Petal(-0.15f, -0.28f, 0.16f, 0.17f, Color(0xFFF1C75D)),
    Petal(0.16f, -0.24f, 0.16f, 0.17f, Color(0xFFF1C75D)),
)
private val raspberry = foliage + listOf(
    Petal(-0.15f, -0.27f, 0.27f, 0.30f, Color(0xFF9F4057)),
    Petal(0.16f, -0.25f, 0.27f, 0.30f, Color(0xFFB74E63)),
    Petal(-0.19f, -0.31f, 0.10f, 0.10f, Color(0xFFD97880)),
    Petal(-0.10f, -0.24f, 0.10f, 0.10f, Color(0xFFD97880)),
    Petal(0.12f, -0.29f, 0.10f, 0.10f, Color(0xFFE08388)),
    Petal(0.20f, -0.22f, 0.10f, 0.10f, Color(0xFFE08388)),
)
private val cherryTomato = foliage + listOf(
    Petal(-0.20f, -0.34f, 0.17f, 0.17f, Color(0xFFE76B50)),
    Petal(-0.11f, -0.21f, 0.17f, 0.17f, Color(0xFFCA513D)),
    Petal(0.17f, -0.31f, 0.17f, 0.17f, Color(0xFFE76B50)),
    Petal(0.08f, -0.18f, 0.17f, 0.17f, Color(0xFFF0805F)),
    Petal(0f, -0.53f, 0.17f, 0.17f, Color(0xFFDD5943)),
)

private fun illustratedPlant(cropId: CropId): List<Petal> = when (cropId) {
    CropId("tomatoes") -> tomato
    CropId("cherry-tomatoes") -> cherryTomato
    CropId("carrots") -> carrot
    CropId("lettuce") -> lettuce
    CropId("cabbage") -> cabbage
    CropId("peppers") -> pepper
    CropId("strawberries") -> strawberry
    CropId("eggplants") -> eggplant
    CropId("pumpkins") -> pumpkin
    CropId("garlic") -> garlic
    CropId("beets") -> beet
    CropId("broccoli") -> broccoli
    CropId("ground-cherries") -> groundCherry
    CropId("cauliflower") -> cauliflower
    CropId("brussels-sprouts") -> brusselsSprouts
    CropId("cucumbers") -> cucumber
    CropId("winter-squash") -> winterSquash
    CropId("zucchini") -> zucchini
    CropId("spinach") -> spinach
    CropId("fava-beans") -> favaBeans
    CropId("raspberries") -> raspberry
    CropId("green-beans") -> greenBeans
    CropId("corn") -> corn
    CropId("turnips") -> turnip
    CropId("onions") -> onion
    CropId("leeks") -> leek
    CropId("peas") -> peas
    CropId("potatoes") -> potato
    CropId("radish") -> radish
    CropId("rhubarb") -> rhubarb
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
    return illustratedPlant(cropId).any { it.contains(normalized) }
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
    illustratedPlant(planting.cropId).forEach { petal ->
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
