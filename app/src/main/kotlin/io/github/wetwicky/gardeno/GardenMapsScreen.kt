package io.github.wetwicky.gardeno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenMapUnits
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.GardenPolygon
import io.github.wetwicky.gardeno.core.GardenSegment
import io.github.wetwicky.gardeno.core.toMeters
import io.github.wetwicky.gardeno.core.formatMeters
import io.github.wetwicky.gardeno.core.toDisplay
import java.util.UUID

@Composable
fun GardenMapsScreen(
    maps: List<GardenMap>,
    selectedMapId: UUID?,
    onCreateMap: (String) -> Unit,
    onSelectMap: (UUID) -> Unit,
    onUnitsChanged: (GardenMapUnits) -> Unit,
    onGrowingAreaChanged: (GardenPolygon) -> Unit,
    onBedAdded: (String, GardenPolygon) -> Unit,
    onBedChanged: (UUID, GardenPolygon) -> Unit,
) {
    var mapName by rememberSaveable { mutableStateOf("") }
    val selectedMap = maps.firstOrNull { it.id == selectedMapId }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag("screen:garden-maps").padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.garden_maps_title), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = mapName,
            onValueChange = { mapName = it },
            label = { Text(stringResource(R.string.garden_map_name)) },
            modifier = Modifier.fillMaxWidth().testTag("field:map-name"),
            singleLine = true,
        )
        Button(
            onClick = {
                onCreateMap(mapName)
                mapName = ""
            },
            enabled = mapName.isNotBlank(),
            modifier = Modifier.testTag("action:create-map"),
        ) { Text(stringResource(R.string.garden_map_create)) }

        Text(stringResource(R.string.garden_maps_saved), style = MaterialTheme.typography.titleMedium)
        if (maps.isEmpty()) {
            Text(stringResource(R.string.garden_maps_empty))
        } else {
            maps.forEach { map ->
                val isSelected = map.id == selectedMapId
                Card(
                    onClick = { onSelectMap(map.id) },
                    modifier = Modifier.fillMaxWidth().testTag("map:item:${map.name}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(map.name, style = MaterialTheme.typography.titleMedium)
                        if (isSelected) Text(stringResource(R.string.garden_map_selected))
                    }
                }
            }
        }

        selectedMap?.let { map ->
            var geometryError by rememberSaveable(map.id) { mutableStateOf(false) }
            Text(
                stringResource(R.string.garden_map_selected_named, map.name),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("map:selected"),
            )
            Text(stringResource(R.string.garden_map_display_units))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GardenMapUnits.entries.forEach { units ->
                    Button(
                        onClick = { onUnitsChanged(units) },
                        enabled = map.displayUnits != units,
                        modifier = Modifier.testTag("map:unit:$units"),
                    ) {
                        Text(stringResource(if (units == GardenMapUnits.METRIC) R.string.garden_map_metric else R.string.garden_map_imperial))
                    }
                }
            }
            if (geometryError) {
                Text(
                    stringResource(R.string.garden_map_invalid_geometry),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("message:map-geometry-error"),
                )
            }
            map.growingArea?.let { area ->
                GardenMapPreview(map, Modifier.fillMaxWidth().height(220.dp).testTag("map:geometry-preview"))
                Text(stringResource(R.string.garden_map_growing_area), style = MaterialTheme.typography.titleMedium)
                area.edges.forEachIndexed { index, edge ->
                    EdgeEditor(
                        key = "area:$index",
                        index = index,
                        edge = edge,
                        units = map.displayUnits,
                        onApply = { length, direction ->
                            attemptGeometryChange({ geometryError = it }) {
                                onGrowingAreaChanged(area.withEdge(index, map.displayUnits.toMeters(length), direction))
                            }
                        },
                    )
                }
                Button(
                    onClick = {
                        attemptGeometryChange({ geometryError = it }) { onGrowingAreaChanged(area.withAddedSegment()) }
                    },
                    modifier = Modifier.testTag("action:add-area-segment"),
                ) { Text(stringResource(R.string.garden_map_add_segment)) }
            } ?: GrowingAreaCreator(map.displayUnits, onGrowingAreaChanged) { geometryError = it }

            if (map.growingArea != null) {
                BedsEditor(map, onBedAdded, onBedChanged) { geometryError = it }
            }
        }
    }
}

@Composable
private fun GrowingAreaCreator(
    units: GardenMapUnits,
    onAreaChanged: (GardenPolygon) -> Unit,
    onErrorChanged: (Boolean) -> Unit,
) {
    var width by rememberSaveable { mutableStateOf("4") }
    var height by rememberSaveable { mutableStateOf("3") }
    Text(stringResource(R.string.garden_map_growing_area), style = MaterialTheme.typography.titleMedium)
    DimensionInputs(width, { width = it }, height, { height = it }, units, "area")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AreaShortcutButton(R.string.garden_map_rectangle, "rectangle") {
            createShortcut(width, height, units, { w, h -> GardenPolygon.rectangle(w, h) }, onAreaChanged, onErrorChanged)
        }
        AreaShortcutButton(R.string.garden_map_square, "square") {
            val side = parseNumber(width)
            if (side == null) {
                onErrorChanged(true)
            } else {
                attemptGeometryChange(onErrorChanged) { onAreaChanged(GardenPolygon.square(units.toMeters(side))) }
            }
        }
        AreaShortcutButton(R.string.garden_map_triangle, "triangle") {
            createShortcut(width, height, units, { w, h -> GardenPolygon.triangle(w, h) }, onAreaChanged, onErrorChanged)
        }
    }
}

@Composable
private fun BedsEditor(
    map: GardenMap,
    onBedAdded: (String, GardenPolygon) -> Unit,
    onBedChanged: (UUID, GardenPolygon) -> Unit,
    onErrorChanged: (Boolean) -> Unit,
) {
    var name by rememberSaveable(map.id) { mutableStateOf("") }
    var width by rememberSaveable(map.id) { mutableStateOf("1") }
    var height by rememberSaveable(map.id) { mutableStateOf("1") }
    val units = map.displayUnits
    Text(
        stringResource(R.string.garden_map_beds, map.beds.size),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.testTag("map:bed-count"),
    )
    map.beds.forEach { bed ->
        Text(
            stringResource(R.string.garden_map_bed_named, bed.name),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.testTag("map:bed:${bed.name}"),
        )
        bed.polygon.edges.forEachIndexed { index, edge ->
            EdgeEditor(
                key = "bed:${bed.name}:$index",
                index = index,
                edge = edge,
                units = units,
                onApply = { length, direction ->
                    attemptGeometryChange(onErrorChanged) {
                        onBedChanged(bed.id, bed.polygon.withEdge(index, units.toMeters(length), direction))
                    }
                },
            )
        }
        Button(
            onClick = { attemptGeometryChange(onErrorChanged) { onBedChanged(bed.id, bed.polygon.withAddedSegment()) } },
            modifier = Modifier.testTag("action:add-bed-segment:${bed.name}"),
        ) { Text(stringResource(R.string.garden_map_add_segment)) }
    }
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.garden_map_bed_name)) },
        modifier = Modifier.fillMaxWidth().testTag("field:bed-name"),
        singleLine = true,
    )
    DimensionInputs(width, { width = it }, height, { height = it }, units, "bed")
    Button(
        onClick = {
            val w = parseNumber(width)
            val h = parseNumber(height)
            if (name.isNotBlank() && w != null && h != null) {
                val x = map.beds.lastOrNull()?.polygon?.vertices?.maxOf { it.xMeters }?.plus(units.toMeters(0.25)) ?: units.toMeters(0.25)
                val y = units.toMeters(0.25)
                if (attemptGeometryChange(onErrorChanged) {
                    onBedAdded(name, GardenPolygon.rectangle(units.toMeters(w), units.toMeters(h), x, y))
                }) name = ""
            }
        },
        enabled = name.isNotBlank() && parseNumber(width)?.let { it > 0.0 } == true &&
            parseNumber(height)?.let { it > 0.0 } == true,
        modifier = Modifier.testTag("action:add-bed"),
    ) { Text(stringResource(R.string.garden_map_add_bed)) }
}

@Composable
private fun DimensionInputs(
    width: String,
    onWidthChanged: (String) -> Unit,
    height: String,
    onHeightChanged: (String) -> Unit,
    units: GardenMapUnits,
    tagPrefix: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = width,
            onValueChange = onWidthChanged,
            label = { Text(stringResource(R.string.garden_map_width, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:$tagPrefix-width"),
            singleLine = true,
        )
        OutlinedTextField(
            value = height,
            onValueChange = onHeightChanged,
            label = { Text(stringResource(R.string.garden_map_height, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:$tagPrefix-height"),
            singleLine = true,
        )
    }
}

@Composable
private fun AreaShortcutButton(resource: Int, testTag: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.testTag("action:area-$testTag")) {
        Text(stringResource(resource))
    }
}

@Composable
private fun EdgeEditor(
    key: String,
    index: Int,
    edge: GardenSegment,
    units: GardenMapUnits,
    onApply: (Double, Double) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val localeTag = locale.toLanguageTag()
    var length by rememberSaveable(key, units, localeTag) {
        mutableStateOf("%.2f".format(locale, units.toDisplay(edge.lengthMeters)))
    }
    var direction by rememberSaveable(key, units, localeTag) {
        mutableStateOf("%.1f".format(locale, edge.directionDegrees))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(
                R.string.garden_map_segment,
                index + 1,
                units.formatMeters(edge.lengthMeters, locale),
                edge.directionDegrees,
            ),
            modifier = Modifier.testTag("label:$key"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = length,
                onValueChange = { length = it },
                label = { Text(stringResource(R.string.garden_map_length, units.unitLabel())) },
                modifier = Modifier.weight(1f).testTag("field:$key:length"),
                singleLine = true,
            )
            OutlinedTextField(
                value = direction,
                onValueChange = { direction = it },
                label = { Text(stringResource(R.string.garden_map_direction)) },
                modifier = Modifier.weight(1f).testTag("field:$key:direction"),
                singleLine = true,
            )
            Button(
                onClick = {
                    val parsedLength = parseNumber(length)
                    val parsedDirection = parseNumber(direction)
                    if (parsedLength != null && parsedDirection != null && parsedLength > 0.0) {
                        onApply(parsedLength, parsedDirection)
                    }
                },
                enabled = parseNumber(length)?.let { it > 0.0 } == true && parseNumber(direction) != null,
                modifier = Modifier.testTag("action:$key:apply"),
            ) { Text(stringResource(R.string.garden_map_apply)) }
        }
    }
}

@Composable
private fun GardenMapPreview(map: GardenMap, modifier: Modifier = Modifier) {
    val previewDescription = stringResource(R.string.garden_map_preview_description, map.name)
    val shapes = listOfNotNull(map.growingArea) + map.beds.map { it.polygon }
    val points = shapes.flatMap { it.vertices }
    val minX = points.minOf { it.xMeters }
    val maxX = points.maxOf { it.xMeters }
    val minY = points.minOf { it.yMeters }
    val maxY = points.maxOf { it.yMeters }
    Canvas(
        modifier.semantics { contentDescription = previewDescription },
    ) {
        val padding = 18f
        val spanX = (maxX - minX).coerceAtLeast(0.01)
        val spanY = (maxY - minY).coerceAtLeast(0.01)
        val scale = minOf((size.width - padding * 2) / spanX.toFloat(), (size.height - padding * 2) / spanY.toFloat())
        val origin = Offset(padding, size.height - padding)
        val area = map.growingArea ?: return@Canvas
        val areaPath = area.toPath(minX, minY, scale, origin)
        drawPath(areaPath, Color(0xFFB7D7A8), style = Fill)
        drawPath(areaPath, Color(0xFF345D32), style = Stroke(width = 3f))
        map.beds.forEachIndexed { index, bed ->
            val path = bed.polygon.toPath(minX, minY, scale, origin)
            val colors = listOf(Color(0xFF9DCCF0), Color(0xFFEAC37C), Color(0xFFD6A5D8), Color(0xFFF19B86))
            drawPath(path, colors[index % colors.size], style = Fill)
            drawPath(path, Color(0xFF34495E), style = Stroke(width = 2f))
        }
    }
}

private fun GardenPolygon.toPath(minX: Double, minY: Double, scale: Float, origin: Offset) =
    Path().apply {
        vertices.forEachIndexed { index, point ->
            val position = point.toCanvasPoint(minX, minY, scale, origin)
            if (index == 0) moveTo(position.x, position.y) else lineTo(position.x, position.y)
        }
        close()
    }

private fun GardenPoint.toCanvasPoint(minX: Double, minY: Double, scale: Float, origin: Offset) =
    Offset(origin.x + ((xMeters - minX) * scale).toFloat(), origin.y - ((yMeters - minY) * scale).toFloat())

private fun GardenMapUnits.unitLabel() = if (this == GardenMapUnits.METRIC) "m" else "ft"

private fun createShortcut(
    width: String,
    height: String,
    units: GardenMapUnits,
    factory: (Double, Double) -> GardenPolygon,
    onAreaChanged: (GardenPolygon) -> Unit,
    onErrorChanged: (Boolean) -> Unit,
) {
    val w = parseNumber(width)
    val h = parseNumber(height)
    if (w == null || h == null) {
        onErrorChanged(true)
        return
    }
    attemptGeometryChange(onErrorChanged) { onAreaChanged(factory(units.toMeters(w), units.toMeters(h))) }
}

private fun parseNumber(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()

private inline fun attemptGeometryChange(onErrorChanged: (Boolean) -> Unit, action: () -> Unit): Boolean =
    try {
        action()
        onErrorChanged(false)
        true
    } catch (_: IllegalArgumentException) {
        onErrorChanged(true)
        false
    }
