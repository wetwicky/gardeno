package io.github.wetwicky.gardeno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.CropCatalog
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.Planting
import io.github.wetwicky.gardeno.core.PlantingGuidance
import io.github.wetwicky.gardeno.core.PlantingGroup
import io.github.wetwicky.gardeno.core.PlantingPlacement
import io.github.wetwicky.gardeno.core.PlantingWarning
import io.github.wetwicky.gardeno.core.GardenMapUnits
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.GardenPolygon
import io.github.wetwicky.gardeno.core.GardenSegment
import io.github.wetwicky.gardeno.core.toMeters
import io.github.wetwicky.gardeno.core.formatMeters
import io.github.wetwicky.gardeno.core.toDisplay
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GardenMapsScreen(
    maps: List<GardenMap>,
    selectedMapId: UUID?,
    viewportSession: SnapshotStateMap<UUID, GardenMapCanvasViewport>,
    onCreateMap: (String) -> Unit,
    onRenameMap: (UUID, String) -> Unit,
    onSelectMap: (UUID) -> Unit,
    onUnitsChanged: (GardenMapUnits) -> Unit,
    onGrowingAreaChanged: (GardenPolygon) -> Unit,
    onBedAdded: (String, GardenPolygon) -> Unit,
    onBedChanged: (UUID, GardenPolygon) -> Unit,
    onPlantingAdded: (UUID, CropId, PlantingPlacement) -> Unit,
    onPlantingChanged: (UUID, PlantingPlacement) -> Unit,
    onGuidanceChanged: (UUID, PlantingGuidance?) -> Unit,
    onGroupAdded: (PlantingGroup) -> Unit,
    onGroupChanged: (PlantingGroup) -> Unit,
    onGroupGuidanceChanged: (UUID, PlantingGuidance?) -> Unit,
) {
    var mapName by rememberSaveable { mutableStateOf("") }
    val density = LocalDensity.current.density
    val selectedMap = maps.firstOrNull { it.id == selectedMapId }
    val viewports = viewportSession
    var selectedObjectKey by rememberSaveable(selectedMapId) { mutableStateOf("") }
    var overlappingCandidates by remember(selectedMapId) { mutableStateOf(emptyList<GardenMapObjectReference>()) }
    var chooserExpanded by rememberSaveable(selectedMapId) { mutableStateOf(false) }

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
            var renamedMapName by rememberSaveable(map.id, map.name) { mutableStateOf(map.name) }
            val selectableObjects = map.selectableObjects()
            val selectedObject = selectableObjects.firstOrNull { it.key == selectedObjectKey }
            val currentBounds = map.canvasBounds()
            val viewport = currentBounds?.let { viewports[map.id] ?: GardenMapCanvasViewport(it) }
            var canvasSize by remember { mutableStateOf(Size.Zero) }
            SideEffect {
                if (currentBounds != null) viewports.putIfAbsent(map.id, GardenMapCanvasViewport(currentBounds))
            }
            Text(
                stringResource(R.string.garden_map_selected_named, map.name),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("map:selected"),
            )
            OutlinedTextField(
                value = renamedMapName,
                onValueChange = { renamedMapName = it },
                label = { Text(stringResource(R.string.garden_map_rename)) },
                modifier = Modifier.fillMaxWidth().testTag("field:map-rename"),
                singleLine = true,
            )
            Button(
                onClick = { onRenameMap(map.id, renamedMapName) },
                enabled = renamedMapName.isNotBlank() && renamedMapName.trim() != map.name,
                modifier = Modifier.testTag("action:rename-map"),
            ) { Text(stringResource(R.string.garden_map_rename_action)) }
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
                GardenMapPreview(
                    map = map,
                    viewport = requireNotNull(viewport),
                    selectedObject = selectedObject,
                    onCanvasSizeChanged = { canvasSize = it },
                    onTap = { position, size ->
                        val hits = requireNotNull(viewport).hitTest(map, position, size, density)
                        selectedObjectKey = hits.firstOrNull()?.key.orEmpty()
                        overlappingCandidates = hits
                        chooserExpanded = false
                    },
                    onViewportChanged = { viewports[map.id] = it },
                    modifier = Modifier.fillMaxWidth().height(220.dp).testTag("map:geometry-preview"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewports[map.id] = requireNotNull(viewport).fit(requireNotNull(map.canvasBounds())) },
                        modifier = Modifier.testTag("action:fit-map"),
                    ) { Text(stringResource(R.string.garden_map_fit)) }
                    Button(
                        onClick = {
                            val bounds = selectedObject?.let(map::boundsForSelection)
                            if (bounds != null) viewports[map.id] = requireNotNull(viewport).focus(bounds, canvasSize)
                        },
                        enabled = selectedObject != null && canvasSize != Size.Zero,
                        modifier = Modifier.testTag("action:focus-selection"),
                    ) { Text(stringResource(R.string.garden_map_focus)) }
                }
                Text(
                    stringResource(R.string.garden_map_viewport_zoom, (requireNotNull(viewport).zoom * 100).toInt()),
                    modifier = Modifier.testTag("map:viewport-zoom"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val size = canvasSize
                            viewports[map.id] = requireNotNull(viewport).zoomBy(1.25f, Offset(size.width / 2, size.height / 2), size)
                        },
                        modifier = Modifier.testTag("action:zoom-in"),
                    ) { Text(stringResource(R.string.garden_map_zoom_in)) }
                    Button(
                        onClick = {
                            val size = canvasSize
                            viewports[map.id] = requireNotNull(viewport).zoomBy(0.8f, Offset(size.width / 2, size.height / 2), size)
                        },
                        modifier = Modifier.testTag("action:zoom-out"),
                    ) { Text(stringResource(R.string.garden_map_zoom_out)) }
                }
                val panControls = listOf(
                    "left" to (Offset(-32f, 0f) to R.string.garden_map_pan_left),
                    "right" to (Offset(32f, 0f) to R.string.garden_map_pan_right),
                    "up" to (Offset(0f, -32f) to R.string.garden_map_pan_up),
                    "down" to (Offset(0f, 32f) to R.string.garden_map_pan_down),
                )
                panControls.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (direction, control) ->
                            Button(
                                onClick = { viewports[map.id] = requireNotNull(viewport).panBy(control.first) },
                                modifier = Modifier.weight(1f).testTag("action:pan-$direction"),
                            ) { Text(stringResource(control.second)) }
                        }
                    }
                }
                selectedObject?.let {
                    Text(
                        stringResource(R.string.garden_map_selection, gardenMapObjectLabel(map, it)),
                        modifier = Modifier.testTag("map:selection"),
                    )
                }
                if (overlappingCandidates.size > 1) {
                    Box {
                        Button(
                            onClick = { chooserExpanded = true },
                            modifier = Modifier.testTag("action:select-object"),
                        ) { Text(stringResource(R.string.garden_map_select_object)) }
                        DropdownMenu(expanded = chooserExpanded, onDismissRequest = { chooserExpanded = false }) {
                            overlappingCandidates.forEach { candidate ->
                                DropdownMenuItem(
                                    text = { Text(gardenMapObjectLabel(map, candidate)) },
                                    onClick = {
                                        selectedObjectKey = candidate.key
                                        chooserExpanded = false
                                    },
                                    modifier = Modifier.testTag(
                                        "map:choose-object:${gardenMapObjectTestTag(map, candidate).removePrefix("map:object:")}",
                                    ),
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("map:objects"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(stringResource(R.string.garden_map_objects), style = MaterialTheme.typography.titleSmall)
                    selectableObjects.forEach { item ->
                        val isSelected = item.key == selectedObjectKey
                        Button(
                            onClick = {
                                selectedObjectKey = item.key
                                overlappingCandidates = emptyList()
                                chooserExpanded = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.fillMaxWidth()
                                .testTag(gardenMapObjectTestTag(map, item))
                                .semantics { selected = isSelected },
                        ) { Text(gardenMapObjectLabel(map, item)) }
                    }
                }
                if (map.plantings.any { it.guidance != null }) {
                    Text(stringResource(R.string.guidance_legend), modifier = Modifier.testTag("map:guidance-legend"))
                }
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
            if (map.beds.isNotEmpty()) {
                PlantingsEditor(map, onPlantingAdded, onPlantingChanged, onGuidanceChanged, onGroupAdded, onGroupChanged, onGroupGuidanceChanged)
            }
        }
    }
}

@Composable
private fun PlantingsEditor(
    map: GardenMap,
    onAdd: (UUID, CropId, PlantingPlacement) -> Unit,
    onChange: (UUID, PlantingPlacement) -> Unit,
    onGuidanceChange: (UUID, PlantingGuidance?) -> Unit,
    onGroupAdd: (PlantingGroup) -> Unit,
    onGroupChange: (PlantingGroup) -> Unit,
    onGroupGuidance: (UUID, PlantingGuidance?) -> Unit,
) {
    var bedId by rememberSaveable(map.id) { mutableStateOf(map.beds.first().id.toString()) }
    var cropId by rememberSaveable(map.id) { mutableStateOf("") }
    var bedsExpanded by rememberSaveable { mutableStateOf(false) }
    var cropsExpanded by rememberSaveable { mutableStateOf(false) }
    val bed = map.beds.firstOrNull { it.id.toString() == bedId } ?: map.beds.first()
    Text(stringResource(R.string.plantings_title), style = MaterialTheme.typography.titleMedium)
    Box {
        Button(onClick = { bedsExpanded = true }, modifier = Modifier.testTag("action:choose-bed")) {
            Text(stringResource(R.string.planting_bed, bed.name))
        }
        DropdownMenu(expanded = bedsExpanded, onDismissRequest = { bedsExpanded = false }) {
            map.beds.forEach { choice ->
                DropdownMenuItem(text = { Text(choice.name) }, onClick = {
                    bedId = choice.id.toString()
                    bedsExpanded = false
                })
            }
        }
    }
    Box {
        Button(onClick = { cropsExpanded = true }, modifier = Modifier.testTag("action:choose-crop")) {
            Text(if (cropId.isEmpty()) stringResource(R.string.planting_choose_crop) else stringResource(cropNameRes(CropId(cropId))))
        }
        DropdownMenu(expanded = cropsExpanded, onDismissRequest = { cropsExpanded = false }, modifier = Modifier.testTag("menu:crops")) {
            CropCatalog.crops.forEach { crop ->
                DropdownMenuItem(
                    text = { Text(stringResource(cropNameRes(crop.id))) },
                    onClick = { cropId = crop.id.value; cropsExpanded = false },
                    modifier = Modifier.testTag("crop:${crop.id.value}"),
                )
            }
        }
    }
    Text(stringResource(R.string.planting_custom))
    Text(stringResource(R.string.planting_coordinates))
    Text(stringResource(R.string.planting_autosave))
    PlantingFields("planting", map.id, map.displayUnits, null, cropId.isNotEmpty(), R.string.planting_add) { placement ->
        attemptGeometryChange({}) { onAdd(bed.id, CropId(cropId), placement) }
    }
    Text(stringResource(R.string.group_create), style = MaterialTheme.typography.titleMedium)
    GroupFields("group-new", map, null, bed.id, cropId) { onGroupAdd(it) }
    map.plantingGroups.forEachIndexed { index, group ->
        Text(stringResource(R.string.group_named, index + 1, stringResource(cropNameRes(group.cropId)), map.beds.first { it.id == group.bedId }.name))
        GroupFields("group-$index", map, group, group.bedId, group.cropId.value) { onGroupChange(it) }
        val example = map.plantings.first { it.id == group.memberIds.first() }.copy(id = group.id, guidance = group.guidance)
        Text(stringResource(R.string.group_guidance_overwrite))
        GuidanceEditor(example, "group-$index", map.displayUnits) { onGroupGuidance(group.id, it) }
    }
    map.plantings.forEachIndexed { index, planting ->
        val name = stringResource(cropNameRes(planting.cropId))
        Text(stringResource(R.string.planting_named, name, map.beds.first { it.id == planting.bedId }.name))
        val groupIndex = map.plantingGroups.indexOfFirst { planting.id in it.memberIds }
        if (groupIndex >= 0) Text(stringResource(R.string.group_member, groupIndex + 1))
        Text(stringResource(R.string.planting_custom))
        val warnings = map.plantingWarnings(planting.id)
        if (PlantingWarning.OUTSIDE_BED in warnings) {
            Text(stringResource(R.string.planting_outside), modifier = Modifier.testTag("message:planting-outside"))
        }
        if (PlantingWarning.OVERLAP in warnings) {
            Text(stringResource(R.string.planting_overlap), modifier = Modifier.testTag("message:planting-overlap"))
        }
        PlantingFields("planting-edit:$index", map.id, map.displayUnits, planting, true, R.string.garden_map_apply) { placement ->
            attemptGeometryChange({}) { onChange(planting.id, placement) }
        }
        GuidanceEditor(planting, index.toString(), map.displayUnits) { onGuidanceChange(planting.id, it) }
    }
}

@Composable
private fun GroupFields(
    tag: String,
    map: GardenMap,
    group: PlantingGroup?,
    bedId: UUID,
    cropId: String,
    onApply: (PlantingGroup) -> Unit,
) {
    val units = map.displayUnits
    val locale = currentLocale()
    var grid by rememberSaveable(map.id, tag, group) { mutableStateOf(group != null && group.columns < group.count) }
    var x by rememberSaveable(map.id, tag, group, units) { mutableStateOf(formatMapNumber(group?.origin?.xMeters, units, locale)) }
    var y by rememberSaveable(map.id, tag, group, units) { mutableStateOf(formatMapNumber(group?.origin?.yMeters, units, locale)) }
    var count by rememberSaveable(map.id, tag, group) { mutableStateOf(group?.count?.toString() ?: "") }
    var columns by rememberSaveable(map.id, tag, group) { mutableStateOf(group?.columns?.toString() ?: "") }
    var spacing by rememberSaveable(map.id, tag, group, units) { mutableStateOf(formatMapNumber(group?.inRowMeters, units, locale)) }
    var rows by rememberSaveable(map.id, tag, group, units) { mutableStateOf(formatMapNumber(group?.betweenRowsMeters, units, locale)) }
    var orientation by rememberSaveable(map.id, tag, group) { mutableStateOf(group?.orientationDegrees?.toString() ?: "") }
    var width by rememberSaveable(map.id, tag, group, units) { mutableStateOf(formatMapNumber(group?.widthMeters, units, locale)) }
    var height by rememberSaveable(map.id, tag, group, units) { mutableStateOf(formatMapNumber(group?.heightMeters, units, locale)) }
    var error by rememberSaveable(map.id, tag) { mutableStateOf(false) }
    Text(stringResource(R.string.group_coordinates))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { grid = false }, enabled = grid, modifier = Modifier.testTag("action:$tag:row")) { Text(stringResource(R.string.group_row)) }
        Button(onClick = { grid = true }, enabled = !grid, modifier = Modifier.testTag("action:$tag:grid")) { Text(stringResource(R.string.group_grid)) }
    }
    @Composable fun Field(value: String, onChange: (String) -> Unit, label: String, key: String) {
        OutlinedTextField(value, onChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth().testTag("field:$tag:$key"), singleLine = true)
    }
    Field(x, { x = it }, stringResource(R.string.planting_x, units.unitLabel()), "x")
    Field(y, { y = it }, stringResource(R.string.planting_y, units.unitLabel()), "y")
    Field(count, { count = it }, stringResource(R.string.group_count), "count")
    if (grid) Field(columns, { columns = it }, stringResource(R.string.group_columns), "columns")
    Field(spacing, { spacing = it }, stringResource(R.string.guidance_in_row, units.unitLabel()), "in-row")
    if (grid) Field(rows, { rows = it }, stringResource(R.string.guidance_between_rows, units.unitLabel()), "between-rows")
    Field(orientation, { orientation = it }, stringResource(R.string.group_orientation), "orientation")
    Field(width, { width = it }, stringResource(R.string.group_width, units.unitLabel()), "width")
    Field(height, { height = it }, stringResource(R.string.group_height, units.unitLabel()), "height")
    val n = count.toIntOrNull()
    val cols = if (grid) columns.toIntOrNull() else n
    val px = parseNumber(x)
    val py = parseNumber(y)
    val inRowSpacing = parseNumber(spacing)
    val betweenRowSpacing = if (grid) parseNumber(rows) else null
    val angle = parseNumber(orientation)
    val w = parseNumber(width)
    val h = parseNumber(height)
    val valid = cropId.isNotBlank() && n != null && n in 1..1000 && cols != null && cols in 1..n &&
        (!grid || (cols < n && betweenRowSpacing != null && betweenRowSpacing > 0.0)) &&
        px != null && py != null && inRowSpacing != null && inRowSpacing > 0.0 && angle != null &&
        w != null && w > 0.0 && h != null && h > 0.0
    Button(enabled = valid, modifier = Modifier.testTag("action:$tag:apply"), onClick = {
        error = !attemptGeometryChange({}) {
            val draft = PlantingGroup(
                group?.id ?: UUID.randomUUID(), bedId, CropId(cropId),
                GardenPoint(units.toMeters(px!!), units.toMeters(py!!)), n!!, cols!!,
                units.toMeters(inRowSpacing!!), betweenRowSpacing?.let(units::toMeters), angle!!,
                units.toMeters(w!!), units.toMeters(h!!), group?.memberIds ?: emptyList(), group?.guidance,
            )
            onApply(draft)
        }
    }) { Text(stringResource(if (group == null) R.string.group_add else R.string.garden_map_apply)) }
    if (error) Text(stringResource(R.string.group_invalid), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun GuidanceEditor(planting: Planting, index: String, units: GardenMapUnits, onApply: (PlantingGuidance?) -> Unit) {
    val locale = currentLocale()
    val saved = planting.guidance
    var inRow by rememberSaveable(planting.id, units, saved) { mutableStateOf(formatMapNumber(saved?.inRowMeters, units, locale)) }
    var betweenRows by rememberSaveable(planting.id, units, saved) { mutableStateOf(formatMapNumber(saved?.betweenRowsMeters, units, locale)) }
    var method by rememberSaveable(planting.id, saved) { mutableStateOf(saved?.growingMethod ?: "") }
    var harvest by rememberSaveable(planting.id, saved) { mutableStateOf(saved?.harvestStage ?: "") }
    var source by rememberSaveable(planting.id, saved) { mutableStateOf(saved?.source ?: "") }
    Text(stringResource(R.string.guidance_title), style = MaterialTheme.typography.titleSmall)
    if (saved != null) {
        Text(stringResource(if (saved.source.isBlank()) R.string.guidance_custom_unsourced else R.string.guidance_custom_source),
            modifier = Modifier.testTag("guidance:$index:status"))
    } else {
        Text(stringResource(R.string.guidance_missing))
    }
    OutlinedTextField(inRow, { inRow = it }, label = { Text(stringResource(R.string.guidance_in_row, units.unitLabel())) },
        modifier = Modifier.fillMaxWidth().testTag("field:guidance:$index:in-row"), singleLine = true)
    OutlinedTextField(betweenRows, { betweenRows = it }, label = { Text(stringResource(R.string.guidance_between_rows, units.unitLabel())) },
        modifier = Modifier.fillMaxWidth().testTag("field:guidance:$index:between-rows"), singleLine = true)
    OutlinedTextField(method, { method = it }, label = { Text(stringResource(R.string.guidance_method)) },
        modifier = Modifier.fillMaxWidth().testTag("field:guidance:$index:method"), singleLine = true)
    OutlinedTextField(harvest, { harvest = it }, label = { Text(stringResource(R.string.guidance_harvest)) },
        modifier = Modifier.fillMaxWidth().testTag("field:guidance:$index:harvest"), singleLine = true)
    OutlinedTextField(source, { source = it }, label = { Text(stringResource(R.string.guidance_source)) },
        modifier = Modifier.fillMaxWidth().testTag("field:guidance:$index:source"), singleLine = true)
    val inRowSpacing = parseNumber(inRow)
    val betweenRowSpacing = parseNumber(betweenRows)
    val valid = (inRow.isBlank() || inRowSpacing?.let { it > 0.0 && units.toMeters(it).isFinite() } == true) &&
        (betweenRows.isBlank() || betweenRowSpacing?.let { it > 0.0 && units.toMeters(it).isFinite() } == true)
    Button(
        enabled = valid,
        onClick = {
            onApply(if (inRowSpacing == null && betweenRowSpacing == null) null else PlantingGuidance(
                inRowSpacing?.let(units::toMeters), betweenRowSpacing?.let(units::toMeters), method.trim(), harvest.trim(), source.trim(),
            ))
        },
        modifier = Modifier.testTag("action:guidance:$index:apply"),
    ) { Text(stringResource(R.string.guidance_apply)) }
}

@Composable
private fun PlantingFields(
    tag: String,
    mapId: UUID,
    units: GardenMapUnits,
    planting: Planting?,
    cropChosen: Boolean,
    buttonText: Int,
    onApply: (PlantingPlacement) -> Boolean,
) {
    val locale = currentLocale()
    var x by rememberSaveable(mapId, tag, planting?.id, planting?.center, units) { mutableStateOf(formatMapNumber(planting?.center?.xMeters, units, locale)) }
    var y by rememberSaveable(mapId, tag, planting?.id, planting?.center, units) { mutableStateOf(formatMapNumber(planting?.center?.yMeters, units, locale)) }
    var width by rememberSaveable(mapId, tag, planting?.id, planting?.widthMeters, units) { mutableStateOf(formatMapNumber(planting?.widthMeters, units, locale)) }
    var height by rememberSaveable(mapId, tag, planting?.id, planting?.heightMeters, units) { mutableStateOf(formatMapNumber(planting?.heightMeters, units, locale)) }
    var error by rememberSaveable(mapId, tag, planting?.id) { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(x, { x = it }, label = { Text(stringResource(R.string.planting_x, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:$tag-x"), singleLine = true)
        OutlinedTextField(y, { y = it }, label = { Text(stringResource(R.string.planting_y, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:$tag-y"), singleLine = true)
    }
    DimensionInputs(width, { width = it }, height, { height = it }, units, tag)
    val px = parseNumber(x)
    val py = parseNumber(y)
    val w = parseNumber(width)
    val h = parseNumber(height)
    Button(
        enabled = cropChosen && px != null && py != null && w != null && w > 0 && h != null && h > 0,
        onClick = {
            if (px != null && py != null && w != null && h != null) {
                error = !onApply(
                    PlantingPlacement(
                        GardenPoint(units.toMeters(px), units.toMeters(py)),
                        units.toMeters(w),
                        units.toMeters(h),
                    ),
                )
            }
        },
        modifier = Modifier.testTag(if (planting == null) "action:add-planting" else "action:$tag:apply"),
    ) { Text(stringResource(buttonText)) }
    if (error) {
        Text(stringResource(R.string.planting_invalid), color = MaterialTheme.colorScheme.error)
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
private fun GardenMapPreview(
    map: GardenMap,
    viewport: GardenMapCanvasViewport,
    selectedObject: GardenMapObjectReference?,
    onCanvasSizeChanged: (Size) -> Unit,
    onTap: (Offset, Size) -> Unit,
    onViewportChanged: (GardenMapCanvasViewport) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zoomDescription = stringResource(R.string.garden_map_canvas_description, map.name, (viewport.zoom * 100).toInt())
    val labels = map.plantings.associate { it.id to stringResource(cropNameRes(it.cropId)) }
    val latestViewport by rememberUpdatedState(viewport)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnViewportChanged by rememberUpdatedState(onViewportChanged)
    val latestOnCanvasSizeChanged by rememberUpdatedState(onCanvasSizeChanged)
    Canvas(
        modifier
            .semantics { contentDescription = zoomDescription }
            .onSizeChanged { latestOnCanvasSizeChanged(Size(it.width.toFloat(), it.height.toFloat())) }
            .pointerInput(map.id) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    var changed = false
                    var accumulatedPan = Offset.Zero
                    var gestureViewport = latestViewport
                    do {
                        val event = awaitPointerEvent()
                        val active = event.changes.filter { it.pressed || it.previousPressed }
                        if (active.isNotEmpty()) {
                            val previousCentroid = active.pointerCentroid(previous = true)
                            val centroid = active.pointerCentroid(previous = false)
                            val pan = centroid - previousCentroid
                            accumulatedPan += pan
                            val zoom = if (active.size > 1) {
                                active.pointerSpread(previousCentroid, previous = true).let { before ->
                                    if (before > 0f) active.pointerSpread(centroid, previous = false) / before else 1f
                                }
                            } else {
                                1f
                            }
                            val canvasSizeInPx = Size(size.width.toFloat(), size.height.toFloat())
                            if (changed) {
                                gestureViewport = gestureViewport.zoomBy(zoom, centroid, canvasSizeInPx).panBy(pan)
                                latestOnViewportChanged(gestureViewport)
                            } else if (active.size > 1 && (zoom != 1f || pan != Offset.Zero)) {
                                changed = true
                                gestureViewport = gestureViewport.zoomBy(zoom, centroid, canvasSizeInPx).panBy(pan)
                                latestOnViewportChanged(gestureViewport)
                            } else if (accumulatedPan.getDistance() > viewConfiguration.touchSlop) {
                                changed = true
                                gestureViewport = gestureViewport.panBy(accumulatedPan)
                                latestOnViewportChanged(gestureViewport)
                                accumulatedPan = Offset.Zero
                            }
                            if (changed) event.changes.forEach { it.consume() }
                        }
                    }
                    while (event.changes.any { it.pressed })
                    if (!changed) latestOnTap(firstDown.position, Size(size.width.toFloat(), size.height.toFloat()))
                }
            },
    ) {
        val area = map.growingArea ?: return@Canvas
        val canvasSize = Size(size.width, size.height)
        val areaPath = area.toPath(viewport, canvasSize)
        drawPath(areaPath, Color(0xFFB7D7A8), style = Fill)
        drawPath(areaPath, Color(0xFF345D32), style = Stroke(width = 3f))
        map.beds.forEachIndexed { index, bed ->
            val path = bed.polygon.toPath(viewport, canvasSize)
            val colors = listOf(Color(0xFF9DCCF0), Color(0xFFEAC37C), Color(0xFFD6A5D8), Color(0xFFF19B86))
            drawPath(path, colors[index % colors.size], style = Fill)
            drawPath(path, Color(0xFF34495E), style = Stroke(width = 2f))
        }

        map.plantings.forEach { planting ->
            val center = viewport.worldToCanvas(planting.center, canvasSize)
            val width = (planting.widthMeters * viewport.pixelsPerMeter(canvasSize)).toFloat()
            val height = (planting.heightMeters * viewport.pixelsPerMeter(canvasSize)).toFloat()
            drawRect(Color(0x6641852D), Offset(center.x - width / 2, center.y - height / 2), androidx.compose.ui.geometry.Size(width, height))
            drawRect(Color(0xFF245A1A), Offset(center.x - width / 2, center.y - height / 2), androidx.compose.ui.geometry.Size(width, height), style = Stroke(width = 2f))
            drawCircle(Color.White, radius = 16f, center = center)
            drawContext.canvas.nativeCanvas.drawText(
                cropSymbol(planting.cropId), center.x - 12f, center.y + 9f,
                android.graphics.Paint().apply { textSize = 26f; isAntiAlias = true },
            )
            drawContext.canvas.nativeCanvas.drawText(
                labels.getValue(planting.id), center.x + 17f, center.y,
                android.graphics.Paint().apply { color = android.graphics.Color.BLACK; textSize = 24f; isAntiAlias = true },
            )
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
            val angle = Math.toRadians(map.plantingGroups.firstOrNull { planting.id in it.memberIds }?.orientationDegrees ?: 0.0)
            planting.guidance?.inRowMeters?.let {
                val half = (it * viewport.pixelsPerMeter(canvasSize) / 2).toFloat()
                val dx = (half * cos(angle)).toFloat()
                val dy = (half * sin(angle)).toFloat()
                drawLine(Color(0xFF6826A3), Offset(center.x - dx, center.y + dy), Offset(center.x + dx, center.y - dy),
                    strokeWidth = 4f, pathEffect = dash)
            }
            planting.guidance?.betweenRowsMeters?.let {
                val half = (it * viewport.pixelsPerMeter(canvasSize) / 2).toFloat()
                val dx = (half * sin(angle)).toFloat()
                val dy = (half * cos(angle)).toFloat()
                drawLine(Color(0xFF6826A3), Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy),
                    strokeWidth = 4f, pathEffect = dash)
            }
        }
        map.plantingGroups.forEach { group ->
            val bounds = map.boundsForSelection(GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, group.id))
            if (bounds != null) {
                val topLeft = viewport.worldToCanvas(GardenPoint(bounds.minX, bounds.maxY), canvasSize)
                val bottomRight = viewport.worldToCanvas(GardenPoint(bounds.maxX, bounds.minY), canvasSize)
                drawRect(
                    Color(0x6634495E),
                    topLeft,
                    androidx.compose.ui.geometry.Size(bottomRight.x - topLeft.x, bottomRight.y - topLeft.y),
                    style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))),
                )
            }
        }
        selectedObject?.let { selection ->
            when (selection.kind) {
                GardenMapObjectKind.GROWING_AREA -> {
                    map.growingArea?.let { drawPath(it.toPath(viewport, canvasSize), Color(0xFF1565C0), style = Stroke(width = 6f)) }
                }
                GardenMapObjectKind.BED -> {
                    map.beds.firstOrNull { it.id == selection.id }?.let {
                        drawPath(it.polygon.toPath(viewport, canvasSize), Color(0xFF1565C0), style = Stroke(width = 6f))
                    }
                }
                GardenMapObjectKind.PLANTING -> {
                    map.plantings.firstOrNull { it.id == selection.id }?.let {
                        val center = viewport.worldToCanvas(it.center, canvasSize)
                        val halfWidth = maxOf((it.widthMeters * viewport.pixelsPerMeter(canvasSize) / 2).toFloat(), 18f)
                        val halfHeight = maxOf((it.heightMeters * viewport.pixelsPerMeter(canvasSize) / 2).toFloat(), 18f)
                        drawRect(
                            Color(0xFF1565C0),
                            Offset(center.x - halfWidth, center.y - halfHeight),
                            androidx.compose.ui.geometry.Size(halfWidth * 2, halfHeight * 2),
                            style = Stroke(width = 5f),
                        )
                    }
                }
                GardenMapObjectKind.PLANTING_GROUP -> {
                    val group = map.plantingGroups.firstOrNull { it.id == selection.id }
                    val members = map.plantings.filter { group != null && it.id in group.memberIds }
                    val centers = members.map { viewport.worldToCanvas(it.center, canvasSize) }
                    if (centers.isNotEmpty()) {
                        val width = members.maxOf { it.widthMeters.toFloat() * viewport.pixelsPerMeter(canvasSize) }
                        val height = members.maxOf { it.heightMeters.toFloat() * viewport.pixelsPerMeter(canvasSize) }
                        val left = centers.minOf { it.x } - width / 2 - 5f
                        val right = centers.maxOf { it.x } + width / 2 + 5f
                        val top = centers.minOf { it.y } - height / 2 - 5f
                        val bottom = centers.maxOf { it.y } + height / 2 + 5f
                        drawRect(Color(0xFF1565C0), Offset(left, top), androidx.compose.ui.geometry.Size(right - left, bottom - top), style = Stroke(width = 5f))
                    }
                }
            }
        }
    }
}

private fun List<androidx.compose.ui.input.pointer.PointerInputChange>.pointerCentroid(previous: Boolean): Offset =
    Offset(
        map { if (previous) it.previousPosition.x else it.position.x }.average().toFloat(),
        map { if (previous) it.previousPosition.y else it.position.y }.average().toFloat(),
    )

private fun List<androidx.compose.ui.input.pointer.PointerInputChange>.pointerSpread(
    center: Offset,
    previous: Boolean,
): Float = map { if (previous) it.previousPosition else it.position }
    .map { (it - center).getDistance() }
    .average()
    .toFloat()

@Composable
private fun gardenMapObjectLabel(map: GardenMap, item: GardenMapObjectReference): String = when (item.kind) {
    GardenMapObjectKind.GROWING_AREA -> stringResource(R.string.garden_map_growing_area)
    GardenMapObjectKind.BED -> {
        val index = map.beds.indexOfFirst { it.id == item.id }
        stringResource(R.string.garden_map_object_bed, index + 1, map.beds[index].name)
    }
    GardenMapObjectKind.PLANTING_GROUP -> {
        val index = map.plantingGroups.indexOfFirst { it.id == item.id }
        val group = map.plantingGroups[index]
        stringResource(
            R.string.garden_map_object_planting_group,
            index + 1,
            stringResource(cropNameRes(group.cropId)),
            map.beds.first { it.id == group.bedId }.name,
        )
    }
    GardenMapObjectKind.PLANTING -> {
        val index = map.plantings.indexOfFirst { it.id == item.id }
        val planting = map.plantings.first { it.id == item.id }
        stringResource(
            R.string.garden_map_object_planting,
            index + 1,
            stringResource(cropNameRes(planting.cropId)),
            map.beds.first { it.id == planting.bedId }.name,
        )
    }
}

private fun gardenMapObjectTestTag(map: GardenMap, item: GardenMapObjectReference): String = when (item.kind) {
    GardenMapObjectKind.GROWING_AREA -> "map:object:area"
    GardenMapObjectKind.BED -> {
        val index = map.beds.indexOfFirst { it.id == item.id }
        val name = map.beds[index].name
        val suffix = if (map.beds.count { it.name == name } > 1) ":${index + 1}" else ""
        "map:object:bed:$name$suffix"
    }
    GardenMapObjectKind.PLANTING_GROUP -> "map:object:group:${map.plantingGroups.indexOfFirst { it.id == item.id }}"
    GardenMapObjectKind.PLANTING -> "map:object:planting:${map.plantings.indexOfFirst { it.id == item.id }}"
}

private fun cropSymbol(id: CropId): String = when (id.value) {
    "tomatoes", "cherry-tomatoes" -> "🍅"
    "carrots" -> "🥕"
    "eggplants" -> "🍆"
    "broccoli" -> "🥦"
    "lettuce", "cabbage", "spinach", "brussels-sprouts" -> "🥬"
    "pumpkins", "winter-squash" -> "🎃"
    "cucumbers", "zucchini" -> "🥒"
    "strawberries" -> "🍓"
    "corn" -> "🌽"
    "garlic" -> "🧄"
    "onions", "leeks" -> "🧅"
    "potatoes" -> "🥔"
    "peppers" -> "🫑"
    "green-beans", "fava-beans", "peas" -> "🫛"
    else -> "🌱"
}

private fun GardenPolygon.toPath(viewport: GardenMapCanvasViewport, size: Size) =
    Path().apply {
        vertices.forEachIndexed { index, point ->
            val position = viewport.worldToCanvas(point, size)
            if (index == 0) moveTo(position.x, position.y) else lineTo(position.x, position.y)
        }
        close()
    }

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

private fun parseNumber(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

private fun formatMapNumber(value: Double?, units: GardenMapUnits, locale: Locale): String =
    value?.let { "%.4f".format(locale, units.toDisplay(it)).trimEnd('0').trimEnd('.', ',') } ?: ""

private inline fun attemptGeometryChange(onErrorChanged: (Boolean) -> Unit, action: () -> Unit): Boolean =
    try {
        action()
        onErrorChanged(false)
        true
    } catch (_: IllegalArgumentException) {
        onErrorChanged(true)
        false
    }
