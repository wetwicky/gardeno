package io.github.wetwicky.gardeno

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.verticalScrollAxisRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.BackHandler
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenBed
import io.github.wetwicky.gardeno.core.CropCatalog
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.GardenPoint
import io.github.wetwicky.gardeno.core.Planting
import io.github.wetwicky.gardeno.core.PlantingGuidance
import io.github.wetwicky.gardeno.core.PlantingGroup
import io.github.wetwicky.gardeno.core.rotatePlantingGroup
import io.github.wetwicky.gardeno.core.PlantingPlacement
import io.github.wetwicky.gardeno.core.PlantingWarning
import io.github.wetwicky.gardeno.core.GardenMapUnits
import io.github.wetwicky.gardeno.core.GardenPolygon
import io.github.wetwicky.gardeno.core.GardenSegment
import io.github.wetwicky.gardeno.core.toMeters
import io.github.wetwicky.gardeno.core.formatMeters
import io.github.wetwicky.gardeno.core.toDisplay
import io.github.wetwicky.gardeno.core.translate
import io.github.wetwicky.gardeno.core.duplicateSelection
import io.github.wetwicky.gardeno.core.transferToBed
import io.github.wetwicky.gardeno.core.GardenMapMoveTarget
import io.github.wetwicky.gardeno.core.canopyCorners
import io.github.wetwicky.gardeno.core.deletionSelection
import io.github.wetwicky.gardeno.core.deleteSelection
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private enum class PlacementKind {
    AREA_RECTANGLE, AREA_POLYGON, BED_RECTANGLE, BED_POLYGON, PLANTING, GROUP, DUPLICATE, TRANSFER
}

private fun largestUnobstructedWorkspace(
    workspace: Rect,
    occupied: List<Rect>,
    bounds: GardenMapWorldBounds,
    density: Float,
    minimumMargin: Float = 0f,
): Rect? {
    if (workspace.width <= 0f || workspace.height <= 0f) return null
    val obstacles = occupied.filter { it.width > 0f && it.height > 0f && it.overlaps(workspace) }
    val xs = (listOf(workspace.left, workspace.right) +
        obstacles.flatMap { listOf(it.left.coerceIn(workspace.left, workspace.right), it.right.coerceIn(workspace.left, workspace.right)) })
        .distinct().sorted()
    val ys = (listOf(workspace.top, workspace.bottom) +
        obstacles.flatMap { listOf(it.top.coerceIn(workspace.top, workspace.bottom), it.bottom.coerceIn(workspace.top, workspace.bottom)) })
        .distinct().sorted()
    return xs.indices.flatMap { left ->
        (left + 1 until xs.size).flatMap { right ->
            ys.indices.flatMap { top ->
                (top + 1 until ys.size).mapNotNull { bottom ->
                    Rect(xs[left], ys[top], xs[right], ys[bottom]).takeIf { candidate ->
                        candidate.width >= minimumMargin * 2 && candidate.height >= minimumMargin * 2 &&
                            obstacles.none { it.overlaps(candidate) }
                    }
                }
            }
        }
    }.maxByOrNull {
        val margin = maxOf(fitWorkspaceMargin(it, density), minimumMargin)
        minOf(
            (it.width - 2 * margin).coerceAtLeast(1f) / bounds.width.toFloat(),
            (it.height - 2 * margin).coerceAtLeast(1f) /
                (bounds.height.toFloat() * GardenMapCanvasViewport.GROUND_DEPTH_SCALE),
        )
    }
}

private fun fitWorkspaceMargin(available: Rect, density: Float): Float =
    minOf(56f * density, ((minOf(available.width, available.height) - 48f * density) / 2f).coerceAtLeast(0f))

private class WorkspacePointerOwner {
    var map = false
}

private class WorkspacePlacementCanvas {
    var map by mutableStateOf<GardenMap?>(null)
    var viewport by mutableStateOf<GardenMapCanvasViewport?>(null)
    var selectedObject by mutableStateOf<GardenMapObjectReference?>(null)
    var vertices by mutableStateOf(emptyList<GardenPoint>())
    var highlights by mutableStateOf(emptySet<GardenMapObjectReference>())
    var onTap: (Offset, Size) -> Unit = { _, _ -> }
    var onViewportChanged: (GardenMapCanvasViewport) -> Unit = {}
}

private data class WorkspaceRailItem(
    val menu: String,
    val label: Int,
    val description: Int,
)

private val workspaceRailItems = listOf(
    WorkspaceRailItem("add", R.string.garden_workspace_menu_add, R.string.garden_workspace_rail_add_description),
    WorkspaceRailItem(
        "properties",
        R.string.garden_workspace_menu_properties,
        R.string.garden_workspace_rail_properties_description,
    ),
    WorkspaceRailItem("objects", R.string.garden_workspace_menu_objects, R.string.garden_workspace_rail_objects_description),
    WorkspaceRailItem("plans", R.string.garden_workspace_menu_plans, R.string.garden_workspace_rail_plans_description),
    WorkspaceRailItem(
        "display",
        R.string.garden_workspace_menu_display,
        R.string.garden_workspace_rail_display_description,
    ),
)

@Composable
private fun WorkspaceRailPictogram(menu: String, tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val unit = size.minDimension
        val stroke = unit * 0.09f
        when (menu) {
            "add" -> {
                drawLine(tint, Offset(center.x, unit * 0.16f), Offset(center.x, unit * 0.84f), stroke)
                drawLine(tint, Offset(unit * 0.16f, center.y), Offset(unit * 0.84f, center.y), stroke)
            }
            "properties" -> {
                drawCircle(tint, unit * 0.31f, center, style = Stroke(stroke))
                drawCircle(tint, unit * 0.1f, center)
                for (index in 0 until 8) {
                    val angle = Math.PI * index / 4.0
                    val inner = unit * 0.33f
                    val outer = unit * 0.45f
                    drawLine(
                        tint,
                        Offset(center.x + kotlin.math.cos(angle).toFloat() * inner, center.y + kotlin.math.sin(angle).toFloat() * inner),
                        Offset(center.x + kotlin.math.cos(angle).toFloat() * outer, center.y + kotlin.math.sin(angle).toFloat() * outer),
                        stroke,
                    )
                }
            }
            "objects" -> {
                drawRect(
                    tint,
                    topLeft = Offset(unit * 0.15f, unit * 0.2f),
                    size = Size(unit * 0.48f, unit * 0.55f),
                    style = Stroke(stroke),
                )
                drawRect(
                    tint,
                    topLeft = Offset(unit * 0.38f, unit * 0.34f),
                    size = Size(unit * 0.46f, unit * 0.48f),
                    style = Stroke(stroke),
                )
            }
            "plans" -> {
                val path = Path().apply {
                    moveTo(unit * 0.15f, unit * 0.23f)
                    lineTo(unit * 0.42f, unit * 0.14f)
                    lineTo(unit * 0.61f, unit * 0.24f)
                    lineTo(unit * 0.85f, unit * 0.16f)
                    lineTo(unit * 0.85f, unit * 0.77f)
                    lineTo(unit * 0.61f, unit * 0.86f)
                    lineTo(unit * 0.42f, unit * 0.76f)
                    lineTo(unit * 0.15f, unit * 0.84f)
                    close()
                    moveTo(unit * 0.42f, unit * 0.14f)
                    lineTo(unit * 0.42f, unit * 0.76f)
                    moveTo(unit * 0.61f, unit * 0.24f)
                    lineTo(unit * 0.61f, unit * 0.86f)
                }
                drawPath(path, tint, style = Stroke(stroke))
            }
            else -> {
                val eye = Path().apply {
                    moveTo(unit * 0.1f, center.y)
                    cubicTo(unit * 0.3f, unit * 0.2f, unit * 0.7f, unit * 0.2f, unit * 0.9f, center.y)
                    cubicTo(unit * 0.7f, unit * 0.8f, unit * 0.3f, unit * 0.8f, unit * 0.1f, center.y)
                    close()
                }
                drawPath(eye, tint, style = Stroke(stroke))
                drawCircle(tint, unit * 0.13f, center)
            }
        }
    }
}

@Composable
private fun RegisterPlacementCanvas(
    map: GardenMap,
    viewport: GardenMapCanvasViewport,
    selectedObject: GardenMapObjectReference?,
    vertices: List<GardenPoint> = emptyList(),
    highlights: Set<GardenMapObjectReference> = emptySet(),
    onTap: (Offset, Size) -> Unit,
    onViewportChanged: (GardenMapCanvasViewport) -> Unit,
    onCanvasChanged: (WorkspacePlacementCanvas, Boolean) -> Unit,
) {
    val canvas = remember { WorkspacePlacementCanvas() }
    SideEffect {
        canvas.map = map
        canvas.viewport = viewport
        canvas.selectedObject = selectedObject
        canvas.vertices = vertices
        canvas.highlights = highlights
        canvas.onTap = onTap
        canvas.onViewportChanged = onViewportChanged
        onCanvasChanged(canvas, true)
    }
    DisposableEffect(canvas) {
        onDispose { onCanvasChanged(canvas, false) }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun GardenMapsScreen(
    maps: List<GardenMap>,
    selectedMapId: UUID?,
    viewportSession: SnapshotStateMap<UUID, GardenMapCanvasViewport>,
    canUndoMapEdit: Boolean,
    canRedoMapEdit: Boolean,
    redoableMapCopies: List<GardenMap>,
    onCreateMap: (String) -> Unit,
    onDuplicateMap: (UUID, String) -> Boolean,
    onRenameMap: (UUID, String) -> Unit,
    onSelectMap: (UUID) -> Unit,
    onApplyMapEdit: (UUID, (GardenMap) -> GardenMap) -> Boolean,
    onValidateMapEdit: (UUID, GardenMap) -> Boolean,
    onApplyGroupEdit: (UUID, PlantingGroup, Boolean) -> Boolean,
    onGroupMemberEdit: (UUID, UUID, Boolean) -> Boolean,
    onGroupReset: (UUID, UUID) -> Boolean,
    onUndoMapEdit: (UUID) -> GardenMap?,
    onRedoMapEdit: (UUID) -> GardenMap?,
    onUnitsChanged: (GardenMapUnits) -> Unit,
    onGrowingAreaChanged: (GardenPolygon) -> Unit,
    onBedAdded: (String, GardenPolygon) -> Unit,
    onBedChanged: (UUID, GardenPolygon) -> Unit,
    onPlantingAdded: (UUID, CropId, PlantingPlacement) -> Unit,
    onPlantingChanged: (UUID, PlantingPlacement) -> Unit,
    onGuidanceChanged: (UUID, PlantingGuidance?) -> Unit,
    onGroupAdded: (PlantingGroup) -> Unit,
    onGroupChanged: (PlantingGroup, Boolean) -> Unit,
    onGroupGuidanceChanged: (UUID, PlantingGuidance?) -> Unit,
    onReturn: () -> Unit,
) {
    var mapName by rememberSaveable { mutableStateOf("") }
    val density = LocalDensity.current.density
    val insetDensity = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeGestures = WindowInsets.safeGestures
    val safeLeft = safeGestures.getLeft(insetDensity, layoutDirection).toFloat()
    val safeRight = safeGestures.getRight(insetDensity, layoutDirection).toFloat()
    val safeTop = safeGestures.getTop(insetDensity).toFloat()
    val safeBottom = safeGestures.getBottom(insetDensity).toFloat()
    val selectedMap = maps.firstOrNull { it.id == selectedMapId }
    val viewports = viewportSession
    var selectedObjectKey by rememberSaveable(selectedMapId) { mutableStateOf("") }
    var overlappingCandidates by remember(selectedMapId) { mutableStateOf(emptyList<GardenMapObjectReference>()) }
    var chooserExpanded by rememberSaveable(selectedMapId) { mutableStateOf(false) }
    var inspectorDraft by rememberSaveable(stateSaver = inspectorDraftSaver) { mutableStateOf<InspectorDraft?>(null) }
    var inspectorVisible by rememberSaveable(selectedMapId) { mutableStateOf(false) }
    var pendingSelection by remember { mutableStateOf<PendingSelection?>(null) }
    var pendingCapacity by remember { mutableStateOf<Pair<List<Int>, () -> Unit>?>(null) }
    var movementPreview by remember(selectedMapId) { mutableStateOf<GardenMap?>(null) }
    var invalidCanopyPreview by remember(selectedMapId) { mutableStateOf(false) }
    var multiMode by remember(selectedMapId) { mutableStateOf(false) }
    var multiKeys by remember(selectedMapId) { mutableStateOf(emptySet<String>()) }
    var pendingDeletion by remember(selectedMapId) { mutableStateOf<PendingDeletion?>(null) }
    var geometryError by rememberSaveable(selectedMapId) { mutableStateOf(false) }
    var boundaryPreview by remember(selectedMapId) { mutableStateOf<List<GardenPoint>?>(null) }
    var activeWorkspaceMenu by rememberSaveable { mutableStateOf<String?>(null) }
    var placementKind by remember(selectedMapId) { mutableStateOf<PlacementKind?>(null) }
    var workspaceCanvasSize by remember { mutableStateOf(Size.Zero) }
    var workspaceBounds by remember { mutableStateOf(Rect.Zero) }
    var railBounds by remember { mutableStateOf(Rect.Zero) }
    var returnBounds by remember { mutableStateOf(Rect.Zero) }
    var recoveryBounds by remember { mutableStateOf(Rect.Zero) }
    var panelBounds by remember { mutableStateOf(Rect.Zero) }
    var workspaceRailWidth by remember { mutableStateOf(0) }
    var workspaceRailBounds by remember { mutableStateOf<Rect?>(null) }
    var workspaceReturnBounds by remember { mutableStateOf<Rect?>(null) }
    var workspaceRecoveryBounds by remember { mutableStateOf<Rect?>(null) }
    var workspacePanelBounds by remember { mutableStateOf<Rect?>(null) }
    val pointerOwner = remember { WorkspacePointerOwner() }
    var placementCanvas by remember { mutableStateOf<WorkspacePlacementCanvas?>(null) }
    var selectionPropertiesBounds by remember { mutableStateOf<Rect?>(null) }
    var gridEnabled by rememberSaveable(selectedMapId) { mutableStateOf(false) }
    var gridSpacingMeters by rememberSaveable(selectedMapId) { mutableStateOf(0.25) }
    var gridSpacingText by rememberSaveable(selectedMapId, selectedMap?.displayUnits) {
        mutableStateOf(selectedMap?.displayUnits?.toDisplay(0.25)?.toString() ?: "0.25")
    }
    var interactionActive by remember(selectedMapId) { mutableStateOf(true) }
    var mapManipulating by remember(selectedMapId) { mutableStateOf(false) }
    var gestureCancellation by remember(selectedMapId) { mutableStateOf(0) }
    val railAlpha by animateFloatAsState(
        targetValue = if (mapManipulating) 0.4f else 1f,
        animationSpec = tween(if (mapManipulating) 0 else 200),
        label = "workspace rail opacity",
    )
    var additionalWorkspacePointerDetected by remember(selectedMapId) { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val workspaceMenuScrollState = rememberScrollState()
    var workspaceRailScrollOffset by remember { mutableStateOf(0f) }
    var workspaceRailViewportHeight by remember { mutableStateOf(0) }
    val workspaceRailRowHeight = with(LocalDensity.current) { 56.dp.toPx() }
    val workspaceRailItemSpacing = with(LocalDensity.current) { 4.dp.toPx() }
    val workspaceRailCenterPadding =
        ((workspaceRailViewportHeight - workspaceRailRowHeight) / 2f - workspaceRailItemSpacing).coerceAtLeast(0f)
    val workspaceRailMaxScroll = (
        2f * workspaceRailCenterPadding +
            workspaceRailItems.size * workspaceRailRowHeight +
            (workspaceRailItems.size + 1) * workspaceRailItemSpacing -
            workspaceRailViewportHeight
        ).coerceAtLeast(0f)
    LaunchedEffect(activeWorkspaceMenu) { workspaceMenuScrollState.scrollTo(0) }
    LaunchedEffect(selectedMapId, selectedObjectKey, multiMode, multiKeys, inspectorVisible, mapManipulating) {
        if (selectedMapId == null || (if (multiMode) multiKeys.isEmpty() else selectedObjectKey.isEmpty()) ||
            inspectorVisible || mapManipulating
        ) {
            selectionPropertiesBounds = null
        }
    }
    val latestSelectionPropertiesBounds by rememberUpdatedState(selectionPropertiesBounds)
    val latestRailBounds by rememberUpdatedState(workspaceRailBounds)
    val latestOverlayBounds by rememberUpdatedState(
        listOfNotNull(workspaceReturnBounds, workspaceRecoveryBounds,
            workspacePanelBounds.takeIf { activeWorkspaceMenu != null }),
    )
    var workspaceRootPosition by remember { mutableStateOf(Offset.Zero) }
    val interactiveRailBounds = remember { mutableMapOf<String, Rect>() }
    val workspaceLocale = currentLocale()
    val propertiesLabel = stringResource(R.string.garden_map_open_properties)
    DisposableEffect(lifecycleOwner, selectedMapId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                interactionActive = false
                movementPreview = null
                boundaryPreview = null
                invalidCanopyPreview = false
                mapManipulating = false
            } else if (event == Lifecycle.Event.ON_START) {
                interactionActive = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun commitSelection(target: PendingSelection) {
        movementPreview = null
        invalidCanopyPreview = false
        boundaryPreview = null
        if (target.mapId != selectedMapId) {
            inspectorVisible = false
            selectedObjectKey = ""
            overlappingCandidates = emptyList()
            chooserExpanded = false
            onSelectMap(target.mapId)
        } else {
            if (multiMode && target.objectKey.isNotEmpty()) {
                multiKeys = if (target.objectKey in multiKeys) multiKeys - target.objectKey else multiKeys + target.objectKey
            } else {
                selectedObjectKey = target.objectKey
                if (target.objectKey.isEmpty()) inspectorVisible = false
            }
            overlappingCandidates = if (multiMode) emptyList() else target.candidates
            chooserExpanded = false
        }
        target.afterResolution?.invoke()
    }

    fun requestSelection(target: PendingSelection) {
        if (inspectorDraft?.isDirty == true) pendingSelection = target else commitSelection(target)
    }

    fun applyDraft(targetMap: GardenMap, targetObject: GardenMapObjectReference, draft: InspectorDraft, confirmed: Boolean = false): Boolean {
        val group = targetMap.plantingGroups.firstOrNull { targetObject.kind == GardenMapObjectKind.PLANTING_GROUP && it.id == targetObject.id }
        val count = draft.values["count"]?.toIntOrNull()
        val affected = if (group != null && count != null) group.memberPositions.filter { it >= count }.map { it + 1 } else emptyList()
        if (affected.isNotEmpty() && !confirmed) {
            pendingCapacity = affected to {
                if (applyDraft(targetMap, targetObject, draft, true)) {
                    pendingSelection?.let { target ->
                        pendingSelection = null
                        commitSelection(target)
                    }
                }
            }
            return false
        }
        val applied = applyInspectorDraft(targetMap, targetObject, draft, onApplyMapEdit) { id, changed ->
            onApplyGroupEdit(id, changed, confirmed)
        }
        if (applied) inspectorDraft = draft.copy(original = draft.values, invalid = false)
        else inspectorDraft = draft.copy(invalid = true)
        return applied
    }

    fun resolvePendingSelection(apply: Boolean) {
        val target = pendingSelection ?: return
        val map = maps.firstOrNull { it.id == selectedMapId }
        val objectReference = map?.selectableObjects()?.firstOrNull { it.key == selectedObjectKey }
        val draft = inspectorDraft
        if (apply && map != null && objectReference != null && draft != null && !applyDraft(map, objectReference, draft)) return
        if (!apply) inspectorDraft = null
        pendingSelection = null
        commitSelection(target)
    }

    val wideWorkspace = LocalConfiguration.current.screenWidthDp >= 600
    val phonePanelHeight = minOf(480.dp, (LocalConfiguration.current.screenHeightDp * 0.6f).dp)
    fun openWorkspaceMenu(menu: String) {
        val map = selectedMap
        if (map == null) {
            activeWorkspaceMenu = menu
            return
        }
        if (menu != activeWorkspaceMenu && inspectorDraft?.isDirty == true) {
            requestSelection(PendingSelection(map.id, selectedObjectKey, overlappingCandidates) {
                activeWorkspaceMenu = menu
                inspectorVisible = menu == "properties" && (selectedObjectKey.isNotEmpty() || multiMode)
            })
            return
        }
        activeWorkspaceMenu = menu
        inspectorVisible = menu == "properties" && (selectedObjectKey.isNotEmpty() || multiMode)
        if (menu == "properties" && selectedObjectKey.isNotEmpty() && inspectorDraft == null) {
            map.selectableObjects().firstOrNull { it.key == selectedObjectKey }?.let {
                inspectorDraft = createInspectorDraft(map, it, workspaceLocale)
            }
        }
    }
    fun closeWorkspaceMenu() {
        val map = selectedMap
        if (map == null) activeWorkspaceMenu = null else {
            requestSelection(PendingSelection(map.id, selectedObjectKey, overlappingCandidates) {
                activeWorkspaceMenu = null
                inspectorVisible = false
            })
        }
    }
    fun updatePlacementCanvas(canvas: WorkspacePlacementCanvas, active: Boolean) {
        if (active) placementCanvas = canvas else if (placementCanvas === canvas) placementCanvas = null
    }
    BackHandler(enabled = mapManipulating && activeWorkspaceMenu == null && placementKind == null) {
        gestureCancellation++
        mapManipulating = false
    }
    Box(modifier = Modifier.fillMaxSize()
        .onGloballyPositioned {
            workspaceRootPosition = it.positionInRoot()
            workspaceBounds = it.boundsInRoot()
        }
        .pointerInput(selectedMapId) {
            awaitEachGesture {
                val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val startedWithinRail = latestRailBounds?.contains(first.position) == true
                var railOwned: Boolean? = null
                val rejected = mutableSetOf<androidx.compose.ui.input.pointer.PointerId>()
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (railOwned == null) railOwned = startedWithinRail && !pointerOwner.map
                        if (pointerOwner.map && event.changes.count { it.pressed } > 1 &&
                            event.changes.any { it.pressed && latestSelectionPropertiesBounds?.contains(it.position) == true }
                        ) {
                            additionalWorkspacePointerDetected = true
                        }
                        event.changes.forEach { change ->
                            if (change.pressed && !change.previousPressed) {
                                val overRail = latestRailBounds?.contains(change.position) == true
                                val overOverlay = latestOverlayBounds.any { it.contains(change.position) } ||
                                    (overRail && interactiveRailBounds.values.any { it.contains(change.position) })
                                if ((railOwned == true && !overRail) || (pointerOwner.map && overOverlay)) {
                                    rejected.add(change.id)
                                }
                            }
                            if (additionalWorkspacePointerDetected || change.id in rejected) change.consume()
                        }
                    } while (event.changes.any { it.pressed })
                } finally {
                    additionalWorkspacePointerDetected = false
                }
            }
        }
        .testTag("workspace:screen")) {
        Box(
            Modifier.fillMaxSize()
                .pointerInput(selectedMapId) {
                    awaitEachGesture {
                        try {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            pointerOwner.map = true
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                            } while (event.changes.any { it.pressed })
                        } finally {
                            pointerOwner.map = false
                        }
                    }
                }
                .testTag("workspace:canvas"),
        ) {
            val activePlacement = placementCanvas
            if (activePlacement != null && activePlacement.map != null && activePlacement.viewport != null) {
                GardenMapPreview(
                    map = requireNotNull(activePlacement.map),
                    viewport = requireNotNull(activePlacement.viewport),
                    selectedObject = activePlacement.selectedObject,
                    additionalHighlights = activePlacement.highlights,
                    placementVertices = activePlacement.vertices,
                    onCanvasSizeChanged = { workspaceCanvasSize = it },
                    onTap = { position, size -> activePlacement.onTap(position, size) },
                    onViewportChanged = { activePlacement.onViewportChanged(it) },
                    interactionEnabled = interactionActive,
                    onManipulationChanged = { mapManipulating = it },
                    gestureCancellation = gestureCancellation,
                    modifier = Modifier.fillMaxSize().testTag("placement:canvas"),
                )
            } else selectedMap?.let { map ->
                val bounds = map.canvasBounds()
                val viewport = viewports[map.id] ?: GardenMapCanvasViewport(
                    bounds ?: GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0),
                )
                val selectedForCanvas = map.selectableObjects().firstOrNull { it.key == selectedObjectKey }
                GardenMapPreview(
                    map = map,
                    viewport = viewport,
                    selectedObject = selectedForCanvas,
                    multiMode = multiMode,
                    multiSelection = map.selectableObjects().filter { it.key in multiKeys }.toSet(),
                    preview = movementPreview,
                    gridSpacingMeters = gridSpacingMeters.takeIf { gridEnabled },
                    interactionEnabled = interactionActive,
                    onManipulationChanged = { mapManipulating = it },
                    gestureCancellation = gestureCancellation,
                    movementEnabled = interactionActive && !inspectorVisible && inspectorDraft?.isDirty != true,
                    additionalPointerDetected = { additionalWorkspacePointerDetected },
                    onMultiSelection = { multiKeys = multiKeys + it.map { item -> item.key } },
                    onMultiMovementCommit = { startMap, selection, dx, dy ->
                        if (interactionActive) geometryError = !onApplyMapEdit(map.id) { current ->
                            require(current == startMap)
                            current.translate(selection.map { it.moveTarget() }.toSet(), dx, dy)
                        }
                    },
                    onMovementPreview = { movementPreview = it },
                    onBoundaryPreview = { boundaryPreview = it },
                    boundaryPreview = boundaryPreview,
                    invalidBoundaryPreview = boundaryPreview != null &&
                        (movementPreview == null || !onValidateMapEdit(map.id, requireNotNull(movementPreview))),
                    onMovementCommit = { startMap, selection, dx, dy ->
                        if (interactionActive) geometryError = !onApplyMapEdit(map.id) { current ->
                            require(current == startMap)
                            current.translate(selection.moveTarget(), dx, dy)
                        }
                    },
                    onCanopyCommit = { startMap, proposed ->
                        if (interactionActive) geometryError = !onApplyMapEdit(map.id) { current ->
                            require(current == startMap)
                            proposed
                        }
                    },
                    onCanopyInvalid = { invalidCanopyPreview = it },
                    onBoundaryCommit = { startMap, selection, handle, dx, dy ->
                        if (interactionActive && !multiMode && selectedObjectKey == selection.key && inspectorDraft?.isDirty != true) {
                            geometryError = !onApplyMapEdit(map.id) { current ->
                                require(current == startMap)
                                current.withBoundary(
                                    selection,
                                    requireNotNull(current.boundary(selection)).reshape(handle, dx, dy),
                                )
                            }
                        }
                    },
                    onCanvasSizeChanged = { workspaceCanvasSize = it },
                    onTap = { position, size ->
                        val hits = viewport.hitTest(map, position, size, density)
                        requestSelection(PendingSelection(map.id, hits.firstOrNull()?.key.orEmpty(), hits))
                    },
                    onViewportChanged = { viewports[map.id] = it },
                    modifier = Modifier.fillMaxSize().testTag("map:geometry-preview"),
                )
                val selection = if (multiMode) {
                    map.selectableObjects().filter { it.key in multiKeys }
                } else listOfNotNull(selectedForCanvas)
                if (selection.isNotEmpty() && !inspectorVisible && workspaceCanvasSize != Size.Zero) {
                    val selectionBounds = selection.mapNotNull(map::boundsForSelection)
                    val selectedBounds = if (selectionBounds.isEmpty()) bounds else GardenMapWorldBounds(
                        selectionBounds.minOf { it.minX },
                        selectionBounds.minOf { it.minY },
                        selectionBounds.maxOf { it.maxX },
                        selectionBounds.maxOf { it.maxY },
                    )
                    if (selectedBounds != null && !mapManipulating) {
                        val anchor = viewport.worldToCanvas(GardenPoint(selectedBounds.maxX, selectedBounds.maxY), workspaceCanvasSize)
                        val maxX = (workspaceCanvasSize.width - 48 * density).coerceAtLeast(0f)
                        val maxY = (workspaceCanvasSize.height - 48 * density).coerceAtLeast(0f)
                        val minSafeX = safeLeft.coerceIn(0f, maxX)
                        val minSafeY = safeTop.coerceIn(0f, maxY)
                        FloatingActionButton(
                            onClick = { openWorkspaceMenu("properties") },
                            modifier = Modifier.align(Alignment.TopStart).offset {
                                IntOffset(
                                    (anchor.x + 12 * density).coerceIn(
                                        minSafeX,
                                        (maxX - safeRight).coerceIn(minSafeX, maxX),
                                    ).toInt(),
                                    (anchor.y - 96 * density).coerceIn(
                                        minSafeY,
                                        (maxY - safeBottom).coerceIn(minSafeY, maxY),
                                    ).toInt(),
                                )
                            }.size(48.dp)
                                .onGloballyPositioned { coordinates ->
                                    selectionPropertiesBounds = Rect(
                                        coordinates.positionInParent(),
                                        Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                                    )
                                }
                                .testTag("action:selection-properties")
                                .semantics { contentDescription = propertiesLabel },
                        ) { Text("\u2699") }
                    }
                }
            }
            if (selectedMap?.growingArea == null && activePlacement == null) {
                Box(
                    modifier = Modifier.fillMaxSize()
                        .padding(start = 16.dp, end = (workspaceRailWidth / density).dp + 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.garden_workspace_empty_invitation),
                        modifier = Modifier.testTag("workspace:empty-invitation"),
                    )
                }
            }
            val invalidPreview = movementPreview?.let {
                invalidCanopyPreview || !onValidateMapEdit(selectedMapId ?: return@let false, it)
            } ?: (boundaryPreview != null)
            if (invalidPreview) {
                Text(
                    stringResource(R.string.garden_map_invalid_geometry),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("message:movement-preview-invalid"),
                )
            }
            if (geometryError) {
                Text(
                    stringResource(R.string.garden_map_invalid_geometry),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = if (invalidPreview) 116.dp else 64.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("message:map-geometry-error"),
                )
            }
        }
        TextButton(
            onClick = {
                val map = selectedMap
                if (map == null) onReturn() else {
                    requestSelection(PendingSelection(map.id, selectedObjectKey, overlappingCandidates) {
                        activeWorkspaceMenu = null
                        onReturn()
                    })
                }
            },
            modifier = Modifier.align(Alignment.TopStart).zIndex(2f)
                .windowInsetsPadding(WindowInsets.safeGestures.only(WindowInsetsSides.Start + WindowInsetsSides.Top))
                .padding(8.dp)
                .onGloballyPositioned { coordinates ->
                    workspaceReturnBounds = Rect(coordinates.positionInRoot() - workspaceRootPosition, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                    returnBounds = coordinates.boundsInRoot()
                }
                .testTag("workspace:return"),
        ) { Text(stringResource(R.string.garden_workspace_return)) }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(1f)
                .windowInsetsPadding(WindowInsets.safeGestures.only(WindowInsetsSides.Bottom))
                .padding(bottom = 12.dp)
                .onGloballyPositioned { coordinates ->
                    workspaceRecoveryBounds = Rect(coordinates.positionInRoot() - workspaceRootPosition, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                    recoveryBounds = coordinates.boundsInRoot()
                }
                .testTag("workspace:recovery"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    val map = selectedMap ?: return@Button
                    requestSelection(PendingSelection(map.id, selectedObjectKey, overlappingCandidates) {
                        val updated = onUndoMapEdit(map.id)
                        val selected = map.selectableObjects().firstOrNull { it.key == selectedObjectKey }
                        if (updated?.id == map.id && selected != null) {
                            inspectorDraft = createInspectorDraft(updated, selected, workspaceLocale)
                        }
                    })
                },
                enabled = selectedMap != null && canUndoMapEdit,
                modifier = Modifier.testTag("workspace:undo"),
            ) { Text(stringResource(R.string.garden_map_undo)) }
            Button(
                onClick = {
                    val map = selectedMap ?: return@Button
                    requestSelection(PendingSelection(map.id, selectedObjectKey, overlappingCandidates) {
                        val updated = onRedoMapEdit(map.id)
                        val selected = map.selectableObjects().firstOrNull { it.key == selectedObjectKey }
                        if (updated?.id == map.id && selected != null) {
                            inspectorDraft = createInspectorDraft(updated, selected, workspaceLocale)
                        }
                    })
                },
                enabled = selectedMap != null && canRedoMapEdit,
                modifier = Modifier.testTag("workspace:redo"),
            ) { Text(stringResource(R.string.garden_map_redo)) }
        }
        Box(
            modifier = Modifier.align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeGestures.only(WindowInsetsSides.End + WindowInsetsSides.Top + WindowInsetsSides.Bottom))
                .onSizeChanged { workspaceRailWidth = it.width }
                .onGloballyPositioned { coordinates ->
                    workspaceRailBounds = Rect(coordinates.positionInRoot() - workspaceRootPosition, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                    railBounds = coordinates.boundsInRoot()
                }
                .alpha(railAlpha)
                .width(98.dp)
                .height(minOf(720, (LocalConfiguration.current.screenHeightDp - 192).coerceAtLeast(140)).dp)
                .onSizeChanged { workspaceRailViewportHeight = it.height }
                .semantics {
                    verticalScrollAxisRange = ScrollAxisRange(
                        value = { workspaceRailScrollOffset },
                        maxValue = { workspaceRailMaxScroll },
                    )
                    scrollBy { _, y ->
                        if (mapManipulating) false else {
                            workspaceRailScrollOffset =
                                (workspaceRailScrollOffset + y).coerceIn(0f, workspaceRailMaxScroll)
                            true
                        }
                    }
                }
                .testTag("workspace:rail"),
        ) {
            Column(
                modifier = Modifier.width(80.dp).offset { IntOffset(0, -workspaceRailScrollOffset.toInt()) }
                    .wrapContentHeight(align = Alignment.Top, unbounded = true),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Spacer(Modifier.height(with(LocalDensity.current) { workspaceRailCenterPadding.toDp() }))
                workspaceRailItems.forEachIndexed { index, item ->
                    val center = workspaceRailCenterPadding + workspaceRailItemSpacing +
                        index * (workspaceRailRowHeight + workspaceRailItemSpacing) + workspaceRailRowHeight / 2f -
                        workspaceRailScrollOffset
                    val centerSpan = ((workspaceRailViewportHeight - workspaceRailRowHeight) / 2f).coerceAtLeast(1f)
                    val distanceFromCenter = (kotlin.math.abs(center - workspaceRailViewportHeight / 2f) / centerSpan)
                        .coerceIn(0f, 1.5f)
                    val opacity = (1f - distanceFromCenter).coerceIn(0f, 1f)
                    val displacement = with(LocalDensity.current) {
                        (distanceFromCenter.coerceAtMost(1f) * distanceFromCenter.coerceAtMost(1f) * 18.dp.toPx()).toInt()
                    }
                    val menuLabel = stringResource(item.label)
                    val description = stringResource(item.description)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .offset { IntOffset(displacement, 0) }
                            .onGloballyPositioned { coordinates ->
                                if (opacity >= 0.2f) {
                                    interactiveRailBounds[item.menu] = Rect(
                                        coordinates.positionInRoot() - workspaceRootPosition,
                                        Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                                    )
                                } else {
                                    interactiveRailBounds.remove(item.menu)
                                }
                            }
                            .graphicsLayer { alpha = opacity }
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                            )
                            .then(
                                if (opacity >= 0.2f) {
                                    Modifier
                                        .draggable(
                                            orientation = Orientation.Vertical,
                                            enabled = !mapManipulating,
                                            state = rememberDraggableState { delta ->
                                                workspaceRailScrollOffset =
                                                    (workspaceRailScrollOffset - delta).coerceIn(0f, workspaceRailMaxScroll)
                                            },
                                        )
                                        .clickable(enabled = !mapManipulating, onClick = {
                                            if (!mapManipulating) openWorkspaceMenu(item.menu)
                                        })
                                } else Modifier,
                            )
                            .onKeyEvent { event ->
                                if (!mapManipulating && event.type == KeyEventType.KeyUp &&
                                    (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.Spacebar)
                                ) {
                                    openWorkspaceMenu(item.menu)
                                    true
                                } else false
                            }
                            .semantics(mergeDescendants = true) {
                                contentDescription = description
                                selected = activeWorkspaceMenu == item.menu
                                role = Role.Button
                                if (mapManipulating) disabled()
                                onClick(label = description) {
                                    if (mapManipulating) false else {
                                        openWorkspaceMenu(item.menu)
                                        true
                                    }
                                }
                            }
                            .focusable()
                            .testTag("workspace:rail:${item.menu}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                        ) {
                            WorkspaceRailPictogram(item.menu, MaterialTheme.colorScheme.onSurface)
                            Text(
                                menuLabel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(with(LocalDensity.current) { workspaceRailCenterPadding.toDp() }))
            }
        }
        if (activeWorkspaceMenu != null || placementKind != null) {
            Box(
                modifier = (if (activeWorkspaceMenu == null) {
                    Modifier.layout { measurable, constraints ->
                        // Keep the placement draft alive without placing its closed panel.
                        measurable.measure(constraints)
                        layout(0, 0) {}
                    }
                } else if (wideWorkspace) {
                    Modifier.align(Alignment.CenterStart)
                        .windowInsetsPadding(WindowInsets.safeGestures.only(WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom))
                        .fillMaxHeight().widthIn(max = 400.dp)
                } else {
                        Modifier.align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeGestures.only(WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom))
                            .padding(end = 72.dp).fillMaxWidth().heightIn(max = phonePanelHeight)
                }).onGloballyPositioned { coordinates ->
                    workspacePanelBounds = Rect(coordinates.positionInRoot() - workspaceRootPosition, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                }.then(if (!wideWorkspace && inspectorVisible) Modifier.testTag("inspector:sheet") else Modifier),
            ) {
            Column(
                modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.97f))
                    .onGloballyPositioned { panelBounds = it.boundsInRoot() }
                    .padding(start = 12.dp, top = if (wideWorkspace) 64.dp else 12.dp, end = 12.dp, bottom = if (wideWorkspace) 12.dp else 88.dp)
                    .verticalScroll(workspaceMenuScrollState)
                    .testTag("screen:garden-maps"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(
                        when (activeWorkspaceMenu) {
                            "add" -> R.string.garden_workspace_menu_add
                            "properties" -> R.string.garden_workspace_menu_properties
                            "objects" -> R.string.garden_workspace_menu_objects
                            "plans" -> R.string.garden_workspace_menu_plans
                            else -> R.string.garden_workspace_menu_display
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("workspace:menu:$activeWorkspaceMenu"),
                )
                TextButton(
                    onClick = ::closeWorkspaceMenu,
                    modifier = Modifier.testTag("action:menu-close"),
                ) { Text(stringResource(R.string.garden_workspace_close_menu)) }
                if (activeWorkspaceMenu == "plans") {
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
                                onClick = { requestSelection(PendingSelection(map.id, "", emptyList())) },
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
                }
                if (placementKind != null && activeWorkspaceMenu in setOf("objects", "properties")) {
                    Text(
                        stringResource(R.string.garden_workspace_placement_blocks_selection),
                        modifier = Modifier.testTag("workspace:placement-selection-blocked"),
                    )
                } else if (activeWorkspaceMenu == "properties" &&
                    (selectedMap == null || (selectedObjectKey.isEmpty() && !multiMode))
                ) {
                    Text(
                        stringResource(R.string.garden_workspace_select_object),
                        modifier = Modifier.testTag("workspace:properties-invitation"),
                    )
                }
        BackHandler(enabled = selectedMap == null && activeWorkspaceMenu != null) {
            closeWorkspaceMenu()
        }
        selectedMap?.let { map ->
            var duplicateOpen by remember(map.id) { mutableStateOf(false) }
            var duplicateName by remember(map.id) { mutableStateOf("") }
            var duplicateTargets by remember(map.id) { mutableStateOf(emptySet<GardenMapObjectReference>()) }
            var duplicateBase by remember(map.id) { mutableStateOf<GardenMap?>(null) }
            var duplicateAreaError by remember(map.id) { mutableStateOf(false) }
            var transferSource by remember(map.id) { mutableStateOf<Pair<GardenMap, GardenMapObjectReference>?>(null) }
            BackHandler(enabled = activeWorkspaceMenu != null || placementKind != null) {
                if (activeWorkspaceMenu != null) {
                    closeWorkspaceMenu()
                } else {
                    placementKind = null
                    transferSource = null
                    duplicateTargets = emptySet()
                    duplicateBase = null
                }
            }
            DisposableEffect(lifecycleOwner, map.id) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        placementKind = null
                        duplicateOpen = false
                        duplicateName = ""
                        duplicateTargets = emptySet()
                        duplicateBase = null
                        duplicateAreaError = false
                        transferSource = null
                        movementPreview = null
                        boundaryPreview = null
                        invalidCanopyPreview = false
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            var renamedMapName by rememberSaveable(map.id, map.name) { mutableStateOf(map.name) }
            val selectableObjects = map.selectableObjects()
            val multiSelection = selectableObjects.filter { it.key in multiKeys }.toSet()
            LaunchedEffect(selectableObjects) {
                multiKeys = multiKeys.intersect(selectableObjects.map { it.key }.toSet())
            }
            val selectedObject = selectableObjects.firstOrNull { it.key == selectedObjectKey }
            val selectedObjectSnapshot = selectedObject?.let { map.objectSnapshot(it) }
            val locale = currentLocale()
            val currentDraft = inspectorDraft?.takeIf { it.mapId == map.id && it.objectKey == selectedObjectKey }
            fun reloadInspectorDraft(updated: GardenMap?) {
                val selection = selectedObject ?: return
                if (updated?.id == map.id) inspectorDraft = createInspectorDraft(updated, selection, locale)
            }
            fun undoMapEdit() = reloadInspectorDraft(onUndoMapEdit(map.id))
            fun redoMapEdit() = reloadInspectorDraft(onRedoMapEdit(map.id))
            fun startPlacement(kind: PlacementKind) {
                requestSelection(PendingSelection(map.id, "", emptyList()) {
                    multiMode = false
                    multiKeys = emptySet()
                    duplicateOpen = false
                    duplicateName = ""
                    duplicateTargets = emptySet()
                    duplicateBase = null
                    transferSource = null
                    placementKind = kind
                })
            }
            fun startDuplicate(targets: Set<GardenMapObjectReference>) {
                if (targets.any { it.kind == GardenMapObjectKind.GROWING_AREA }) {
                    duplicateAreaError = true
                } else if (targets.isNotEmpty()) {
                    duplicateAreaError = false
                    requestSelection(PendingSelection(map.id, "", emptyList()) {
                        duplicateOpen = false
                        duplicateName = ""
                        transferSource = null
                        duplicateTargets = targets
                        duplicateBase = map
                        placementKind = PlacementKind.DUPLICATE
                    })
                }
            }
            fun startTransfer() {
                val selection = selectedObject ?: return
                requestSelection(PendingSelection(map.id, "", emptyList()) {
                    multiMode = false
                    multiKeys = emptySet()
                    duplicateOpen = false
                    duplicateName = ""
                    duplicateTargets = emptySet()
                    duplicateBase = null
                    transferSource = map to selection
                    placementKind = PlacementKind.TRANSFER
                })
            }
            fun applyVisibleInspectorDraft() {
                val selection = selectedObject ?: return
                val draft = currentDraft ?: return
                applyDraft(map, selection, draft)
            }
            fun discardVisibleInspectorDraft() {
                val selection = selectedObject ?: return
                inspectorDraft = createInspectorDraft(map, selection, locale)
            }
            fun editGroupMember(detach: Boolean) {
                val selection = selectedObject ?: return
                val group = map.plantingGroups.firstOrNull { selection.id in it.memberIds } ?: return
                if (!detach) {
                    pendingDeletion = PendingDeletion(map, setOf(selection), group.id)
                    return
                }
                if (onGroupMemberEdit(map.id, selection.id, detach)) {
                    inspectorDraft = null
                    selectedObjectKey = GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, group.id).key
                }
            }
            fun commitMovement(startMap: GardenMap, selection: GardenMapObjectReference, dx: Double, dy: Double) {
                if (!interactionActive) return
                geometryError = !onApplyMapEdit(map.id) { current ->
                    require(current == startMap)
                    current.translate(selection.moveTarget(), dx, dy)
                }
            }
            fun commitCanopy(startMap: GardenMap, proposed: GardenMap) {
                if (!interactionActive) return
                geometryError = !onApplyMapEdit(map.id) { current ->
                    require(current == startMap)
                    proposed
                }
            }
            fun commitMultiMovement(startMap: GardenMap, selection: Set<GardenMapObjectReference>, dx: Double, dy: Double) {
                if (!interactionActive) return
                geometryError = !onApplyMapEdit(map.id) { current ->
                    require(current == startMap)
                    current.translate(selection.map { it.moveTarget() }.toSet(), dx, dy)
                }
            }
            fun commitBoundary(startMap: GardenMap, selection: GardenMapObjectReference, handle: BoundaryHandle, dx: Double, dy: Double) {
                if (!interactionActive || multiMode || selectedObjectKey != selection.key || inspectorDraft?.isDirty == true) return
                geometryError = !onApplyMapEdit(map.id) { current ->
                    require(current == startMap)
                    current.withBoundary(selection, requireNotNull(current.boundary(selection)).reshape(handle, dx, dy))
                }
            }
            LaunchedEffect(map.id, selectedObjectKey, selectedObjectSnapshot, map.displayUnits) {
                if (inspectorDraft?.isDirty != true) {
                    inspectorDraft = selectedObject?.let { createInspectorDraft(map, it, locale) }
                }
            }
            val currentBounds = map.canvasBounds()
            val viewport = viewports[map.id] ?: GardenMapCanvasViewport(
                currentBounds ?: GardenMapWorldBounds(0.0, 0.0, 4.0, 3.0),
            )
            val placementViewport = viewport
            SideEffect {
                if (currentBounds != null) viewports.putIfAbsent(map.id, GardenMapCanvasViewport(currentBounds))
            }
            if (activeWorkspaceMenu == "plans") {
                Text(
                    stringResource(R.string.garden_map_selected_named, map.name),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("map:selected"),
                )
                if (duplicateOpen) {
                    Text(stringResource(R.string.garden_map_duplicate_preview))
                    OutlinedTextField(
                        value = duplicateName,
                        onValueChange = { duplicateName = it },
                        label = { Text(stringResource(R.string.garden_map_duplicate_name)) },
                        modifier = Modifier.fillMaxWidth().testTag("field:duplicate-map-name"),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (onDuplicateMap(map.id, duplicateName)) {
                                    duplicateOpen = false
                                    duplicateName = ""
                                    inspectorDraft = null
                                }
                            },
                            enabled = duplicateName.isNotBlank() &&
                                maps.none { it.name.equals(duplicateName.trim(), ignoreCase = true) },
                            modifier = Modifier.testTag("action:finish-duplicate-map"),
                        ) { Text(stringResource(R.string.garden_map_duplicate_finish)) }
                        Button(
                            onClick = { duplicateOpen = false; duplicateName = "" },
                            modifier = Modifier.testTag("action:cancel-duplicate-map"),
                        ) { Text(stringResource(R.string.garden_map_cancel)) }
                    }
                } else {
                    Button(
                        onClick = {
                            requestSelection(PendingSelection(map.id, "", emptyList()) {
                                placementKind = null
                                multiMode = false
                                multiKeys = emptySet()
                                duplicateTargets = emptySet()
                                duplicateBase = null
                                duplicateAreaError = false
                                transferSource = null
                                duplicateOpen = true
                            })
                        },
                        modifier = Modifier.testTag("action:duplicate-map"),
                    ) { Text(stringResource(R.string.garden_map_duplicate)) }
                }
                redoableMapCopies.forEach { copy ->
                    Button(
                        onClick = {
                            requestSelection(PendingSelection(map.id, "", emptyList()) {
                                if (onRedoMapEdit(copy.id) != null) inspectorDraft = null
                            })
                        },
                        modifier = Modifier.testTag("action:redo-duplicate-map"),
                    ) { Text(stringResource(R.string.garden_map_duplicate_redo, copy.name)) }
                }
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
            }
            if (activeWorkspaceMenu == "display") {
            Text(stringResource(R.string.garden_map_display_units))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GardenMapUnits.entries.forEach { units ->
                    Button(
                        onClick = {
                            requestSelection(
                                PendingSelection(map.id, selectedObjectKey, overlappingCandidates) {
                                    placementKind = null
                                    onUnitsChanged(units)
                                },
                            )
                        },
                        enabled = map.displayUnits != units,
                        modifier = Modifier.testTag("map:unit:$units"),
                    ) {
                        Text(stringResource(if (units == GardenMapUnits.METRIC) R.string.garden_map_metric else R.string.garden_map_imperial))
                    }
                }
            }
            OutlinedTextField(
                value = gridSpacingText,
                onValueChange = { gridSpacingText = it },
                enabled = !gridEnabled,
                label = { Text(stringResource(R.string.measurement_grid_spacing, map.displayUnits.unitLabel())) },
                modifier = Modifier.fillMaxWidth().testTag("field:grid-spacing"),
                singleLine = true,
            )
            if (gridEnabled) {
                Button(onClick = { gridEnabled = false }, modifier = Modifier.testTag("action:grid-disable")) {
                    Text(stringResource(R.string.measurement_grid_disable))
                }
            } else {
                val spacing = parseNumber(gridSpacingText)?.let(map.displayUnits::toMeters)
                Button(
                    onClick = { gridSpacingMeters = requireNotNull(spacing); gridEnabled = true },
                    enabled = spacing != null && spacing.isFinite() && spacing > 0.0,
                    modifier = Modifier.testTag("action:grid-enable"),
                ) { Text(stringResource(R.string.measurement_grid_enable)) }
            }
            }
            if (duplicateAreaError) {
                AlertDialog(
                    onDismissRequest = { duplicateAreaError = false },
                    text = { Text(stringResource(R.string.duplicate_area_error), modifier = Modifier.testTag("message:duplicate-area")) },
                    confirmButton = {
                        TextButton(onClick = { duplicateAreaError = false }) {
                            Text(stringResource(R.string.garden_map_apply))
                        }
                    },
                )
            }
            if (
                (activeWorkspaceMenu == "objects" || (activeWorkspaceMenu == "properties" && multiMode)) &&
                placementKind == null
            ) {
                if (activeWorkspaceMenu == "objects") {
                Button(
                    onClick = {
                        if (multiMode && activeWorkspaceMenu == "objects") {
                            multiMode = false
                            multiKeys = emptySet()
                            inspectorVisible = false
                        } else {
                            requestSelection(PendingSelection(map.id, "", emptyList()) {
                                inspectorDraft = null
                                multiMode = true
                                multiKeys = emptySet()
                            })
                        }
                    },
                    modifier = Modifier.testTag("action:multi-mode"),
                ) { Text(stringResource(if (multiMode) R.string.garden_map_multi_done else R.string.garden_map_multi_mode)) }
                }
                if (multiMode) {
                    var moveX by remember(map.id) { mutableStateOf("0") }
                    var moveY by remember(map.id) { mutableStateOf("0") }
                    Text(stringResource(R.string.garden_map_multi_count, multiSelection.size), modifier = Modifier.testTag("multi:count"))
                    if (inspectorVisible && activeWorkspaceMenu == "properties") {
                    Column(modifier = Modifier.testTag("selection:common-properties")) {
                    TextButton(onClick = { inspectorVisible = false; activeWorkspaceMenu = null },
                        modifier = Modifier.testTag("action:common-properties-close")) {
                        Text(stringResource(R.string.garden_map_close_inspector))
                    }
                    Button(onClick = { startDuplicate(multiSelection) }, enabled = multiSelection.isNotEmpty(),
                        modifier = Modifier.testTag("action:duplicate")) {
                        Text(stringResource(R.string.duplicate_action))
                    }
                    Button(onClick = { multiKeys = emptySet(); inspectorVisible = false }, modifier = Modifier.testTag("action:multi-clear")) {
                        Text(stringResource(R.string.garden_map_multi_clear))
                    }
                    Button(
                        onClick = { pendingDeletion = PendingDeletion(map, multiSelection) },
                        enabled = multiSelection.isNotEmpty(),
                        modifier = Modifier.testTag("action:multi-delete"),
                    ) { Text(stringResource(R.string.garden_map_delete_selection)) }
                    OutlinedTextField(
                        value = moveX, onValueChange = { moveX = it },
                        label = { Text(stringResource(R.string.garden_map_multi_dx, map.displayUnits.unitLabel())) },
                        modifier = Modifier.testTag("field:multi-dx"), singleLine = true,
                    )
                    OutlinedTextField(
                        value = moveY, onValueChange = { moveY = it },
                        label = { Text(stringResource(R.string.garden_map_multi_dy, map.displayUnits.unitLabel())) },
                        modifier = Modifier.testTag("field:multi-dy"), singleLine = true,
                    )
                    Button(
                        onClick = {
                            commitMultiMovement(
                                map, multiSelection,
                                map.displayUnits.toMeters(parseNumber(moveX)!!),
                                map.displayUnits.toMeters(parseNumber(moveY)!!),
                            )
                        },
                        enabled = multiSelection.isNotEmpty() && parseNumber(moveX) != null && parseNumber(moveY) != null,
                        modifier = Modifier.testTag("action:multi-move"),
                    ) { Text(stringResource(R.string.garden_map_multi_move)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::undoMapEdit, enabled = canUndoMapEdit, modifier = Modifier.testTag("action:multi-undo")) {
                            Text(stringResource(R.string.garden_map_undo))
                        }
                        Button(onClick = ::redoMapEdit, enabled = canRedoMapEdit, modifier = Modifier.testTag("action:multi-redo")) {
                            Text(stringResource(R.string.garden_map_redo))
                        }
                    }
                    }
                    }
                }
            }
            if (activeWorkspaceMenu in setOf("add", "properties", "objects", "display") || placementKind != null) {
            if (placementKind != null) {
            Column(
                modifier = if (activeWorkspaceMenu != "add") Modifier.layout { measurable, constraints ->
                    measurable.measure(constraints)
                    layout(0, 0) {}
                } else Modifier,
            ) {
            if (placementKind == PlacementKind.DUPLICATE) {
                DuplicatePlacement(
                    map = requireNotNull(duplicateBase), targets = duplicateTargets,
                    viewport = placementViewport, onViewportChanged = { viewports[map.id] = it },
                    onCanvasChanged = ::updatePlacementCanvas,
                    onValidate = { onValidateMapEdit(map.id, it) },
                    onCancel = { placementKind = null },
                    onFinish = { dx, dy ->
                        val applied = onApplyMapEdit(map.id) { current ->
                            require(current == duplicateBase)
                            current.duplicateSelection(duplicateTargets.map { it.moveTarget() }.toSet(), dx, dy)
                        }
                        if (applied) placementKind = null
                        applied
                    },
                )
            } else if (placementKind == PlacementKind.TRANSFER && transferSource != null) {
                val (source, selection) = requireNotNull(transferSource)
                BedTransferPlacement(
                    map = source,
                    selection = selection,
                    onValidate = { map == source && onValidateMapEdit(map.id, it) },
                    viewport = placementViewport,
                    onViewportChanged = { viewports[map.id] = it },
                    onCanvasChanged = ::updatePlacementCanvas,
                    onCancel = { placementKind = null; transferSource = null },
                    onFinish = { preview ->
                        val applied = onApplyMapEdit(map.id) { current ->
                            require(current == source)
                            preview
                        }
                        if (applied) { placementKind = null; transferSource = null }
                        applied
                    },
                )
            } else if (placementKind == PlacementKind.PLANTING || placementKind == PlacementKind.GROUP) {
                PlantingPlacementEditor(
                    map = map,
                    groupMode = placementKind == PlacementKind.GROUP,
                    onValidate = { onValidateMapEdit(map.id, it) },
                    viewport = placementViewport,
                    onViewportChanged = { viewports[map.id] = it },
                    onCanvasChanged = ::updatePlacementCanvas,
                    onCancel = { placementKind = null },
                    onFinish = { group, plantings ->
                        val applied = onApplyMapEdit(map.id) {
                            it.copy(plantings = it.plantings + plantings,
                                plantingGroups = it.plantingGroups + listOfNotNull(group))
                        }
                        if (applied) placementKind = null
                        applied
                    },
                )
            } else {
                GrowingAreaPlacement(
                    map = map,
                    polygonMode = placementKind == PlacementKind.AREA_POLYGON || placementKind == PlacementKind.BED_POLYGON,
                    bedMode = placementKind == PlacementKind.BED_RECTANGLE || placementKind == PlacementKind.BED_POLYGON,
                    onValidate = { onValidateMapEdit(map.id, it) },
                    viewport = placementViewport,
                    onViewportChanged = { viewports[map.id] = it },
                    onCanvasChanged = ::updatePlacementCanvas,
                    onCancel = { placementKind = null },
                    onFinish = { area, name ->
                        val applied = onApplyMapEdit(map.id) {
                            if (placementKind == PlacementKind.BED_RECTANGLE || placementKind == PlacementKind.BED_POLYGON) {
                                require(name.isNotBlank())
                                it.copy(beds = it.beds + GardenBed(UUID.randomUUID(), name.trim(), area))
                            } else {
                                require(it.growingArea == null)
                                it.copy(growingArea = area)
                            }
                        }
                        if (applied) placementKind = null
                        applied
                    },
                )
            }
            }
            }
            if (placementKind == null || activeWorkspaceMenu != "add") {
            if (activeWorkspaceMenu == "add") {
            Text(stringResource(R.string.placement_palette), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("placement:palette"))
            if (map.growingArea == null) {
                Button(
                    onClick = { startPlacement(PlacementKind.AREA_RECTANGLE) },
                    modifier = Modifier.testTag("action:placement-area-rectangle"),
                ) { Text(stringResource(R.string.placement_area_rectangle)) }
                Button(
                    onClick = { startPlacement(PlacementKind.AREA_POLYGON) },
                    modifier = Modifier.testTag("action:placement-area-polygon"),
                ) { Text(stringResource(R.string.placement_area_polygon)) }
            } else {
                Button(onClick = { startPlacement(PlacementKind.BED_RECTANGLE) },
                    modifier = Modifier.testTag("action:placement-bed-rectangle")) {
                    Text(stringResource(R.string.placement_bed_rectangle))
                }
                Button(onClick = { startPlacement(PlacementKind.BED_POLYGON) },
                    modifier = Modifier.testTag("action:placement-bed-polygon")) {
                    Text(stringResource(R.string.placement_bed_polygon))
                }
                Button(onClick = { startPlacement(PlacementKind.PLANTING) }, enabled = map.beds.isNotEmpty(),
                    modifier = Modifier.testTag("action:placement-planting")) {
                    Text(stringResource(R.string.placement_planting))
                }
                Button(onClick = { startPlacement(PlacementKind.GROUP) }, enabled = map.beds.isNotEmpty(),
                    modifier = Modifier.testTag("action:placement-group")) {
                    Text(stringResource(R.string.group_create))
                }
            }
            }
            if (activeWorkspaceMenu == "add") {
                val area = map.growingArea
                if (area == null) {
                    GrowingAreaCreator(map.displayUnits, onGrowingAreaChanged) { geometryError = it }
                } else {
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
                }
                if (area != null) {
                    BedsEditor(map, onBedAdded, onBedChanged) { geometryError = it }
                }
                if (map.beds.isNotEmpty()) {
                    PlantingsEditor(
                        map,
                        onPlantingAdded,
                        onPlantingChanged,
                        onGuidanceChanged,
                        onGroupAdded,
                        onGroupChanged,
                        onGroupGuidanceChanged,
                    )
                }
            }
            if (inspectorVisible && placementKind == null && selectedObject != null && currentDraft != null) {
                GardenMapInspectorPanel(
                    map = map,
                    maps = maps,
                    selection = selectedObject,
                    draft = currentDraft,
                    canUndo = canUndoMapEdit,
                    canRedo = canRedoMapEdit,
                    onDraftChanged = { inspectorDraft = it },
                    onApply = ::applyVisibleInspectorDraft,
                    onDiscard = ::discardVisibleInspectorDraft,
                    onUndo = ::undoMapEdit,
                    onRedo = ::redoMapEdit,
                    onGroupMemberEdit = ::editGroupMember,
                    onDelete = { pendingDeletion = PendingDeletion(map, setOf(selectedObject)) },
                    onMoveToBed = ::startTransfer,
                    onGroupReset = { onGroupReset(map.id, selectedObject.id) },
                    onDuplicate = { startDuplicate(setOf(selectedObject)) },
                    onSelectObject = { requestSelection(PendingSelection(map.id, it.key, emptyList())) },
                    onSelectMap = { requestSelection(PendingSelection(it.id, "", emptyList())) },
                    onClose = ::closeWorkspaceMenu,
                    modifier = Modifier.heightIn(max = if (wideWorkspace) 380.dp else (phonePanelHeight - 200.dp).coerceIn(100.dp, 240.dp)),
                )
            }
            movementPreview?.let { preview ->
                    val oldPlantings = map.plantings.associateBy { it.id }
                    val warnings = preview.plantings.filter { boundaryPreview != null || oldPlantings[it.id] != it }
                        .flatMap { preview.plantingWarnings(it.id) }.toSet()
                    if (PlantingWarning.OUTSIDE_BED in warnings) {
                        Text(stringResource(R.string.planting_outside), modifier = Modifier.testTag("message:movement-preview-outside"))
                    }
                    if (PlantingWarning.OVERLAP in warnings) {
                        Text(stringResource(R.string.planting_overlap), modifier = Modifier.testTag("message:movement-preview-overlap"))
                    }
                }
                if (activeWorkspaceMenu == "display") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            map.illustratedFitBounds()?.let { bounds ->
                                val occupied = listOf(railBounds, returnBounds, recoveryBounds) +
                                    listOfNotNull(panelBounds.takeIf { activeWorkspaceMenu != null })
                                val safeWorkspaceLeft = (workspaceBounds.left + safeLeft).coerceIn(workspaceBounds.left, workspaceBounds.right)
                                val safeWorkspaceTop = (workspaceBounds.top + safeTop).coerceIn(workspaceBounds.top, workspaceBounds.bottom)
                                val safeWorkspace = Rect(
                                    safeWorkspaceLeft,
                                    safeWorkspaceTop,
                                    (workspaceBounds.right - safeRight).coerceIn(safeWorkspaceLeft, workspaceBounds.right),
                                    (workspaceBounds.bottom - safeBottom).coerceIn(safeWorkspaceTop, workspaceBounds.bottom),
                                )
                                val minimumMargin = if (map.plantings.isNotEmpty()) 24f * density else 0f
                                val available = largestUnobstructedWorkspace(safeWorkspace, occupied, bounds, density, minimumMargin)
                                if (workspaceCanvasSize != Size.Zero && available != null) {
                                    val fitted = viewport.fit(bounds)
                                    val margin = maxOf(fitWorkspaceMargin(available, density), minimumMargin)
                                    val scale = fitted.pixelsPerMeter(workspaceCanvasSize)
                                    val zoom = minOf(
                                        (available.width - 2 * margin).coerceAtLeast(1f) / (bounds.width.toFloat() * scale),
                                        (available.height - 2 * margin).coerceAtLeast(1f) /
                                            (bounds.height.toFloat() * scale * GardenMapCanvasViewport.GROUND_DEPTH_SCALE),
                                        GardenMapCanvasViewport.MAX_ZOOM,
                                    )
                                    val canvasCenter = Offset(workspaceCanvasSize.width / 2f, workspaceCanvasSize.height / 2f)
                                    val targetCenter = available.center - workspaceBounds.topLeft
                                    val baseCenter = fitted.worldToCanvas(bounds.center, workspaceCanvasSize)
                                    viewports[map.id] = fitted.copy(
                                        zoom = zoom,
                                        panX = targetCenter.x - canvasCenter.x - (baseCenter.x - canvasCenter.x) * zoom,
                                        panY = targetCenter.y - canvasCenter.y - (baseCenter.y - canvasCenter.y) * zoom,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("action:fit-map"),
                    ) { Text(stringResource(R.string.garden_map_fit)) }
                    Button(
                        onClick = {
                            val bounds = selectedObject?.let(map::boundsForSelection)
                            if (bounds != null) viewports[map.id] = viewport.focus(bounds, workspaceCanvasSize)
                        },
                        enabled = selectedObject != null && workspaceCanvasSize != Size.Zero,
                        modifier = Modifier.testTag("action:focus-selection"),
                    ) { Text(stringResource(R.string.garden_map_focus)) }
                }
                Text(
                    stringResource(R.string.garden_map_viewport_zoom, (viewport.zoom * 100).toInt()),
                    modifier = Modifier.testTag("map:viewport-zoom"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val size = workspaceCanvasSize
                            viewports[map.id] = viewport.zoomBy(1.25f, Offset(size.width / 2, size.height / 2), size)
                        },
                        modifier = Modifier.testTag("action:zoom-in"),
                    ) { Text(stringResource(R.string.garden_map_zoom_in)) }
                    Button(
                        onClick = {
                            val size = workspaceCanvasSize
                            viewports[map.id] = viewport.zoomBy(0.8f, Offset(size.width / 2, size.height / 2), size)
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
                                onClick = { viewports[map.id] = viewport.panBy(control.first) },
                                modifier = Modifier.weight(1f).testTag("action:pan-$direction"),
                            ) { Text(stringResource(control.second)) }
                        }
                    }
                }
                }
                if (activeWorkspaceMenu == "objects") {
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
                            enabled = placementKind == null,
                            modifier = Modifier.testTag("action:select-object"),
                        ) { Text(stringResource(R.string.garden_map_select_object)) }
                        DropdownMenu(expanded = chooserExpanded, onDismissRequest = { chooserExpanded = false }) {
                            overlappingCandidates.forEach { candidate ->
                                DropdownMenuItem(
                                    text = { Text(gardenMapObjectLabel(map, candidate)) },
                                    enabled = placementKind == null,
                                    onClick = {
                                        requestSelection(PendingSelection(map.id, candidate.key, overlappingCandidates))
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
                        val isSelected = if (multiMode) item.key in multiKeys else item.key == selectedObjectKey
                        Button(
                            onClick = {
                                requestSelection(PendingSelection(map.id, item.key, emptyList()))
                            },
                            enabled = placementKind == null,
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
            }
            }

            pendingDeletion?.takeIf { it.map.id == map.id }?.let { pending ->
                val targets = pending.selection.map { it.moveTarget() }.toSet()
                val affected = pending.map.deletionSelection(targets)
                val affectedObjects = pending.map.selectableObjects().filter {
                    when (it.kind) {
                        GardenMapObjectKind.GROWING_AREA -> affected.growingArea
                        GardenMapObjectKind.BED -> it.id in affected.bedIds
                        GardenMapObjectKind.PLANTING_GROUP -> it.id in affected.groupIds
                        GardenMapObjectKind.PLANTING -> it.id in affected.plantingIds
                    }
                }
                AlertDialog(
                    onDismissRequest = { pendingDeletion = null },
                    title = { Text(stringResource(R.string.garden_map_delete_title)) },
                    text = {
                        Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())
                            .testTag("dialog:delete:contents").semantics(mergeDescendants = true) {}) {
                            Text(stringResource(R.string.garden_map_delete_message))
                            affectedObjects.forEach { Text("• ${gardenMapObjectLabel(pending.map, it)}") }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val applied = onApplyMapEdit(map.id) { current ->
                                require(current == pending.map)
                                current.deleteSelection(targets)
                            }
                            pendingDeletion = null
                            geometryError = !applied
                            if (applied) {
                                selectedObjectKey = pending.returnGroupId?.let {
                                    GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, it).key
                                }.orEmpty()
                                inspectorDraft = null
                                multiKeys = emptySet()
                                overlappingCandidates = emptyList()
                            }
                        }, modifier = Modifier.testTag("dialog:delete:confirm")) {
                            Text(stringResource(R.string.garden_map_delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingDeletion = null },
                            modifier = Modifier.testTag("dialog:delete:cancel")) {
                            Text(stringResource(R.string.garden_map_cancel))
                        }
                    },
                    modifier = Modifier.testTag("dialog:delete"),
                )
            }
        }

        pendingSelection?.let {
            AlertDialog(
                onDismissRequest = { pendingSelection = null },
                title = { Text(stringResource(R.string.garden_map_draft_title)) },
                text = { Text(stringResource(R.string.garden_map_draft_message)) },
                confirmButton = {
                    TextButton(
                        onClick = { resolvePendingSelection(apply = true) },
                        modifier = Modifier.testTag("dialog:draft:apply"),
                    ) {
                        Text(stringResource(R.string.garden_map_draft_apply))
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(
                            onClick = { resolvePendingSelection(apply = false) },
                            modifier = Modifier.testTag("dialog:draft:discard"),
                        ) {
                            Text(stringResource(R.string.garden_map_draft_discard))
                        }
                        TextButton(
                            onClick = { pendingSelection = null },
                            modifier = Modifier.testTag("dialog:draft:stay"),
                        ) {
                            Text(stringResource(R.string.garden_map_draft_stay))
                        }
                    }
                },
                modifier = Modifier.testTag("dialog:inspector-draft"),
            )
        }
        pendingCapacity?.let { (positions, confirm) ->
            CapacityConfirmation(positions, onCancel = { pendingCapacity = null }, onConfirm = {
                pendingCapacity = null
                confirm()
            })
        }
    }
    }
}
}
    }
}

@Composable
private fun DuplicatePlacement(
    map: GardenMap,
    targets: Set<GardenMapObjectReference>,
    viewport: GardenMapCanvasViewport,
    onViewportChanged: (GardenMapCanvasViewport) -> Unit,
    onCanvasChanged: (WorkspacePlacementCanvas, Boolean) -> Unit,
    onValidate: (GardenMap) -> Boolean,
    onCancel: () -> Unit,
    onFinish: (Double, Double) -> Boolean,
) {
    val locale = currentLocale()
    val units = map.displayUnits
    val bounds = targets.mapNotNull { target ->
        map.boundsForSelection(target) ?: map.plantingGroups.firstOrNull { it.id == target.id }?.origin?.let {
            GardenMapWorldBounds(it.xMeters, it.yMeters, it.xMeters, it.yMeters)
        }
    }
    val anchorX = bounds.minOf { it.minX }
    val anchorY = bounds.minOf { it.minY }
    var x by remember { mutableStateOf("") }
    var y by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val dx = parseNumber(x)?.let { units.toMeters(it) - anchorX }
    val dy = parseNumber(y)?.let { units.toMeters(it) - anchorY }
    val preview = remember(map, targets, dx, dy) {
        if (dx == null || dy == null) null else runCatching {
            map.duplicateSelection(targets.map { it.moveTarget() }.toSet(), dx, dy)
        }.getOrNull()
    }
    val valid = preview != null && onValidate(preview)
    Text(stringResource(R.string.duplicate_destination), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.placement_tap_position))
    val selectedBeds = targets.filter { it.kind == GardenMapObjectKind.BED }.map { it.id }.toSet()
    val selectedGroups = targets.filter { it.kind == GardenMapObjectKind.PLANTING_GROUP }.map { it.id }.toSet()
    if (map.plantingGroups.any { group ->
            group.id !in selectedGroups && group.bedId !in selectedBeds &&
                targets.any { it.kind == GardenMapObjectKind.PLANTING && it.id in group.memberIds }
        }) {
        Text(stringResource(R.string.duplicate_group_member_note))
    }
    if (error || (dx != null && dy != null && !valid)) {
        Text(stringResource(R.string.garden_map_invalid_geometry), color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("message:placement-invalid"))
    }
    val copiedObjects = preview?.selectableObjects()?.toSet().orEmpty() - map.selectableObjects().toSet()
    val warnings = preview?.plantings?.filter { planting -> map.plantings.none { it.id == planting.id } }
        ?.flatMap { preview.plantingWarnings(it.id) }?.toSet().orEmpty()
    if (PlantingWarning.OUTSIDE_BED in warnings) Text(stringResource(R.string.planting_outside))
    if (PlantingWarning.OVERLAP in warnings) Text(stringResource(R.string.planting_overlap))
    RegisterPlacementCanvas(
        map = preview ?: map, viewport = viewport, selectedObject = null,
        highlights = copiedObjects,
        onTap = { position, size ->
            val point = viewport.canvasToWorld(position, size)
            x = formatMapNumber(point.xMeters, units, locale)
            y = formatMapNumber(point.yMeters, units, locale)
        },
        onViewportChanged = onViewportChanged,
        onCanvasChanged = onCanvasChanged,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(x, { x = it; error = false },
            label = { Text(stringResource(R.string.duplicate_x, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:duplicate-x"), singleLine = true)
        OutlinedTextField(y, { y = it; error = false },
            label = { Text(stringResource(R.string.duplicate_y, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:duplicate-y"), singleLine = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onCancel, modifier = Modifier.testTag("action:placement-cancel")) {
            Text(stringResource(R.string.garden_map_cancel))
        }
        Button(onClick = { error = !onFinish(requireNotNull(dx), requireNotNull(dy)) },
            enabled = valid, modifier = Modifier.testTag("action:placement-finish")) {
            Text(stringResource(R.string.placement_finish))
        }
    }
}

@Composable
private fun BedTransferPlacement(
    map: GardenMap,
    selection: GardenMapObjectReference,
    onValidate: (GardenMap) -> Boolean,
    viewport: GardenMapCanvasViewport,
    onViewportChanged: (GardenMapCanvasViewport) -> Unit,
    onCanvasChanged: (WorkspacePlacementCanvas, Boolean) -> Unit,
    onCancel: () -> Unit,
    onFinish: (GardenMap) -> Boolean,
) {
    val target = selection.moveTarget()
    val sourceBedId: UUID
    val origin: GardenPoint
    when (target) {
        is GardenMapMoveTarget.Planting -> {
            val planting = map.plantings.first { it.id == target.id }
            sourceBedId = planting.bedId
            origin = planting.center
        }
        is GardenMapMoveTarget.Group -> {
            val group = map.plantingGroups.first { it.id == target.id }
            sourceBedId = group.bedId
            origin = group.origin
        }
        else -> return
    }
    val units = map.displayUnits
    val locale = currentLocale()
    var bedId by remember { mutableStateOf<UUID?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val initialX = remember { formatMapNumber(origin.xMeters, units, locale) }
    val initialY = remember { formatMapNumber(origin.yMeters, units, locale) }
    var x by remember { mutableStateOf(initialX) }
    var y by remember { mutableStateOf(initialY) }
    var error by remember { mutableStateOf(false) }
    val preview = runCatching {
        map.transferToBed(target, requireNotNull(bedId), GardenPoint(
            if (x == initialX) origin.xMeters else units.toMeters(requireNotNull(parseNumber(x))),
            if (y == initialY) origin.yMeters else units.toMeters(requireNotNull(parseNumber(y))),
        ))
    }.getOrNull()
    val invalid = preview != null && !onValidate(preview)
    val changed = preview?.plantings?.filter { planting ->
        map.plantings.firstOrNull { it.id == planting.id } != planting
    }.orEmpty()
    val warnings = changed.flatMap { preview!!.plantingWarnings(it.id) }.toSet()
    Text(stringResource(R.string.move_to_bed), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.placement_tap_position))
    if (PlantingWarning.OUTSIDE_BED in warnings) Text(stringResource(R.string.planting_outside),
        modifier = Modifier.testTag("message:transfer-outside"))
    if (PlantingWarning.OVERLAP in warnings) Text(stringResource(R.string.planting_overlap),
        modifier = Modifier.testTag("message:transfer-overlap"))
    if (error || invalid) Text(stringResource(R.string.planting_invalid), color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("message:placement-invalid"))
    RegisterPlacementCanvas(
        map = preview ?: map,
        viewport = viewport,
        selectedObject = selection,
        onTap = { position, size ->
            val point = viewport.canvasToWorld(position, size)
            x = formatMapNumber(point.xMeters, units, locale)
            y = formatMapNumber(point.yMeters, units, locale)
            error = false
        },
        onViewportChanged = onViewportChanged,
        onCanvasChanged = onCanvasChanged,
    )
    Box {
        Button(onClick = { expanded = true }, modifier = Modifier.testTag("action:placement-bed")) {
            Text(map.beds.firstOrNull { it.id == bedId }?.name ?: stringResource(R.string.placement_choose_bed))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            map.beds.filter { it.id != sourceBedId }.forEach { bed ->
                DropdownMenuItem(text = { Text(bed.name) }, onClick = { bedId = bed.id; expanded = false },
                    modifier = Modifier.testTag("placement:bed:${bed.name}"))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(x, { x = it; error = false }, label = { Text(stringResource(R.string.planting_x, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:placement-x"), singleLine = true)
        OutlinedTextField(y, { y = it; error = false }, label = { Text(stringResource(R.string.planting_y, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:placement-y"), singleLine = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onCancel, modifier = Modifier.testTag("action:placement-cancel")) {
            Text(stringResource(R.string.garden_map_cancel))
        }
        Button(onClick = { error = preview == null || invalid || !onFinish(preview) },
            enabled = preview != null, modifier = Modifier.testTag("action:placement-finish")) {
            Text(stringResource(R.string.placement_finish))
        }
    }
}

@Composable
private fun PlantingPlacementEditor(
    map: GardenMap, groupMode: Boolean, onCancel: () -> Unit,
    onValidate: (GardenMap) -> Boolean,
    viewport: GardenMapCanvasViewport, onViewportChanged: (GardenMapCanvasViewport) -> Unit,
    onCanvasChanged: (WorkspacePlacementCanvas, Boolean) -> Unit,
    onFinish: (PlantingGroup?, List<Planting>) -> Boolean,
) {
    val units = map.displayUnits
    val locale = currentLocale()
    var bedId by remember { mutableStateOf<UUID?>(null) }
    var cropId by remember { mutableStateOf<CropId?>(null) }
    var bedExpanded by remember { mutableStateOf(false) }
    var cropExpanded by remember { mutableStateOf(false) }
    var x by remember { mutableStateOf("") }
    var y by remember { mutableStateOf("") }
    var width by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var columns by remember { mutableStateOf("") }
    var inRow by remember { mutableStateOf("") }
    var betweenRows by remember { mutableStateOf("") }
    var orientation by remember { mutableStateOf("0") }
    var grid by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val id = remember { UUID.randomUUID() }
    val groupId = remember { UUID.randomUUID() }
    val memberIds = remember(count) {
        count.toIntOrNull()?.takeIf { it in 1..1000 }?.let { n -> List(n) { UUID.randomUUID() } }.orEmpty()
    }
    val planting = runCatching {
        Planting(id, requireNotNull(bedId), requireNotNull(cropId),
            GardenPoint(units.toMeters(requireNotNull(parseNumber(x))), units.toMeters(requireNotNull(parseNumber(y)))),
            units.toMeters(requireNotNull(parseNumber(width))), units.toMeters(requireNotNull(parseNumber(height))))
    }.getOrNull()
    val group = if (groupMode) runCatching {
        val base = requireNotNull(planting)
        val n = requireNotNull(count.toIntOrNull())
        val cols = if (grid) requireNotNull(columns.toIntOrNull()) else n
        if (grid) require(cols < n)
        PlantingGroup(groupId, base.bedId, base.cropId, base.center, n, cols,
            units.toMeters(requireNotNull(parseNumber(inRow))),
            if (grid) units.toMeters(requireNotNull(parseNumber(betweenRows))) else null,
            requireNotNull(parseNumber(orientation)), base.widthMeters, base.heightMeters, memberIds)
    }.getOrNull() else null
    val members = when {
        group != null -> group.memberIds.mapIndexed { index, memberId ->
            Planting(memberId, group.bedId, group.cropId, group.position(index), group.widthMeters, group.heightMeters,
                guidanceOffsetDegrees = group.orientationDegrees)
        }
        !groupMode && planting != null -> listOf(planting)
        else -> emptyList()
    }
    val preview = map.copy(plantings = map.plantings + members, plantingGroups = map.plantingGroups + listOfNotNull(group))
    val invalidPreview = members.isNotEmpty() && !onValidate(preview)
    val warnings = members.flatMap { preview.plantingWarnings(it.id) }.toSet()
    LaunchedEffect(preview) { error = false }
    Text(stringResource(if (groupMode) R.string.group_create else R.string.placement_planting), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.placement_tap_position))
    if (PlantingWarning.OUTSIDE_BED in warnings) Text(stringResource(R.string.planting_outside))
    if (PlantingWarning.OVERLAP in warnings) Text(stringResource(R.string.planting_overlap))
    if (error || invalidPreview) Text(stringResource(R.string.planting_invalid), color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("message:placement-invalid"))
    RegisterPlacementCanvas(
        map = preview,
        viewport = viewport,
        selectedObject = when {
            group != null -> GardenMapObjectReference(GardenMapObjectKind.PLANTING_GROUP, group.id)
            !groupMode && planting != null -> GardenMapObjectReference(GardenMapObjectKind.PLANTING, planting.id)
            else -> null
        },
        onTap = { position, size ->
            val point = viewport.canvasToWorld(position, size)
            x = formatMapNumber(point.xMeters, units, locale)
            y = formatMapNumber(point.yMeters, units, locale)
        },
        onViewportChanged = onViewportChanged,
        vertices = listOfNotNull(runCatching {
            GardenPoint(units.toMeters(requireNotNull(parseNumber(x))), units.toMeters(requireNotNull(parseNumber(y))))
        }.getOrNull()),
        onCanvasChanged = onCanvasChanged,
    )
    Box {
        Button(onClick = { bedExpanded = true }, modifier = Modifier.testTag("action:placement-bed")) {
            Text(map.beds.firstOrNull { it.id == bedId }?.name ?: stringResource(R.string.placement_choose_bed))
        }
        DropdownMenu(expanded = bedExpanded, onDismissRequest = { bedExpanded = false }) {
            map.beds.forEach { bed ->
                DropdownMenuItem(text = { Text(bed.name) }, onClick = { bedId = bed.id; bedExpanded = false },
                    modifier = Modifier.testTag("placement:bed:${bed.name}"))
            }
        }
    }
    Box {
        Button(onClick = { cropExpanded = true }, modifier = Modifier.testTag("action:placement-crop")) {
            Text(cropId?.let { stringResource(cropNameRes(it)) } ?: stringResource(R.string.planting_choose_crop))
        }
        DropdownMenu(expanded = cropExpanded, onDismissRequest = { cropExpanded = false },
            modifier = Modifier.testTag("placement:crop-menu")) {
            CropCatalog.crops.forEach { crop ->
                DropdownMenuItem(text = { Text(stringResource(cropNameRes(crop.id))) },
                    onClick = { cropId = crop.id; cropExpanded = false },
                    modifier = Modifier.testTag("placement:crop:${crop.id.value}"))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(x, { x = it }, label = { Text(stringResource(R.string.planting_x, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:placement-x"), singleLine = true)
        OutlinedTextField(y, { y = it }, label = { Text(stringResource(R.string.planting_y, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:placement-y"), singleLine = true)
    }
    DimensionInputs(width, { width = it }, height, { height = it }, units, "placement")
    if (groupMode) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { grid = false }, enabled = grid, modifier = Modifier.testTag("action:placement-row")) {
                Text(stringResource(R.string.group_row))
            }
            Button(onClick = { grid = true }, enabled = !grid, modifier = Modifier.testTag("action:placement-grid")) {
                Text(stringResource(R.string.group_grid))
            }
        }
        OutlinedTextField(count, { count = it }, label = { Text(stringResource(R.string.group_count)) },
            modifier = Modifier.fillMaxWidth().testTag("field:placement-count"), singleLine = true)
        if (grid) OutlinedTextField(columns, { columns = it }, label = { Text(stringResource(R.string.group_columns)) },
            modifier = Modifier.fillMaxWidth().testTag("field:placement-columns"), singleLine = true)
        OutlinedTextField(inRow, { inRow = it }, label = { Text(stringResource(R.string.guidance_in_row, units.unitLabel())) },
            modifier = Modifier.fillMaxWidth().testTag("field:placement-in-row"), singleLine = true)
        if (grid) OutlinedTextField(betweenRows, { betweenRows = it }, label = { Text(stringResource(R.string.guidance_between_rows, units.unitLabel())) },
            modifier = Modifier.fillMaxWidth().testTag("field:placement-between-rows"), singleLine = true)
        OutlinedTextField(orientation, { orientation = it }, label = { Text(stringResource(R.string.group_orientation)) },
            modifier = Modifier.fillMaxWidth().testTag("field:placement-orientation"), singleLine = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onCancel, modifier = Modifier.testTag("action:placement-cancel")) {
            Text(stringResource(R.string.garden_map_cancel))
        }
        Button(onClick = { error = !onFinish(group, members) },
            enabled = if (groupMode) group != null else planting != null,
            modifier = Modifier.testTag("action:placement-finish")) { Text(stringResource(R.string.placement_finish)) }
    }
}

@Composable
private fun GrowingAreaPlacement(
    map: GardenMap, polygonMode: Boolean, bedMode: Boolean,
    onValidate: (GardenMap) -> Boolean,
    viewport: GardenMapCanvasViewport, onViewportChanged: (GardenMapCanvasViewport) -> Unit,
    onCanvasChanged: (WorkspacePlacementCanvas, Boolean) -> Unit,
    onCancel: () -> Unit, onFinish: (GardenPolygon, String) -> Boolean,
) {
    val units = map.displayUnits
    val locale = currentLocale()
    var x by remember { mutableStateOf("0") }
    var y by remember { mutableStateOf("0") }
    var width by remember { mutableStateOf(if (bedMode) "1" else "4") }
    var height by remember { mutableStateOf(if (bedMode) "1" else "3") }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var vertices by remember { mutableStateOf(emptyList<GardenPoint>()) }
    val previewBedId = remember { UUID.randomUUID() }
    val polygon = runCatching {
        if (polygonMode) GardenPolygon(vertices) else GardenPolygon.rectangle(
            units.toMeters(requireNotNull(parseNumber(width))),
            units.toMeters(requireNotNull(parseNumber(height))),
            units.toMeters(requireNotNull(parseNumber(x))),
            units.toMeters(requireNotNull(parseNumber(y))),
        )
    }.getOrNull()
    val title = when {
        bedMode && polygonMode -> R.string.placement_bed_polygon
        bedMode -> R.string.placement_bed_rectangle
        polygonMode -> R.string.placement_area_polygon
        else -> R.string.placement_area_rectangle
    }
    val preview = if (bedMode && polygon != null) {
        map.copy(beds = map.beds + GardenBed(previewBedId, name, polygon))
    } else if (bedMode) map else map.copy(growingArea = polygon)
    val invalidPreview = (!polygonMode && polygon == null) ||
        (polygonMode && vertices.size >= 3 && polygon == null) ||
        (polygon != null && !onValidate(preview))
    LaunchedEffect(preview, vertices, width, height, x, y) { error = false }
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(if (polygonMode) R.string.placement_tap_vertices else R.string.placement_tap_position))
    if (error || invalidPreview) Text(stringResource(R.string.garden_map_invalid_geometry), color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("message:placement-invalid"))
    RegisterPlacementCanvas(
        map = preview,
        viewport = viewport,
        selectedObject = if (polygon == null) null else if (bedMode) {
            GardenMapObjectReference(GardenMapObjectKind.BED, previewBedId)
        } else GardenMapObjectReference(GardenMapObjectKind.GROWING_AREA, map.id),
        onTap = { position, size ->
            val point = viewport.canvasToWorld(position, size)
            if (polygonMode) vertices = vertices + point else {
                x = formatMapNumber(point.xMeters, units, locale)
                y = formatMapNumber(point.yMeters, units, locale)
            }
        },
        onViewportChanged = onViewportChanged,
        vertices = if (polygonMode) vertices else emptyList(),
        onCanvasChanged = onCanvasChanged,
    )
    if (bedMode) {
        OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.garden_map_bed_name)) },
            modifier = Modifier.fillMaxWidth().testTag("field:placement-name"), singleLine = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(x, { x = it }, label = { Text(stringResource(R.string.planting_x, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:placement-x"), singleLine = true)
        OutlinedTextField(y, { y = it }, label = { Text(stringResource(R.string.planting_y, units.unitLabel())) },
            modifier = Modifier.weight(1f).testTag("field:placement-y"), singleLine = true)
    }
    if (polygonMode) {
        Button(onClick = {
            val px = parseNumber(x)
            val py = parseNumber(y)
            if (px != null && py != null) vertices = vertices + GardenPoint(units.toMeters(px), units.toMeters(py))
        }, enabled = parseNumber(x) != null && parseNumber(y) != null,
            modifier = Modifier.testTag("action:placement-add-vertex")) {
            Text(stringResource(R.string.placement_add_vertex))
        }
    } else {
        DimensionInputs(width, { width = it }, height, { height = it }, units, "placement")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onCancel, modifier = Modifier.testTag("action:placement-cancel")) {
            Text(stringResource(R.string.garden_map_cancel))
        }
        Button(onClick = { error = polygon == null || !onFinish(polygon, name) },
            enabled = polygon != null && (!bedMode || name.isNotBlank()),
            modifier = Modifier.testTag("action:placement-finish")) {
            Text(stringResource(R.string.placement_finish))
        }
    }
}

private data class InspectorDraft(
    val mapId: UUID,
    val objectKey: String,
    val original: Map<String, String>,
    val values: Map<String, String>,
    val invalid: Boolean = false,
) {
    val isDirty: Boolean get() = original != values
}

private val inspectorDraftSaver = Saver<InspectorDraft?, ArrayList<String>>(
    save = { draft ->
        draft?.let {
            arrayListOf(
                it.mapId.toString(), it.objectKey, it.invalid.toString(),
                it.original.size.toString(), it.values.size.toString(),
            ).apply {
                it.original.forEach { (key, value) -> add(key); add(value) }
                it.values.forEach { (key, value) -> add(key); add(value) }
            }
        }
    },
    restore = { saved ->
        val originalCount = saved[3].toInt()
        val valueCount = saved[4].toInt()
        val original = (0 until originalCount).associate { saved[5 + it * 2] to saved[6 + it * 2] }
        val valuesStart = 5 + originalCount * 2
        val values = (0 until valueCount).associate { saved[valuesStart + it * 2] to saved[valuesStart + it * 2 + 1] }
        InspectorDraft(UUID.fromString(saved[0]), saved[1], original, values, saved[2].toBoolean())
    },
)

private data class PendingSelection(
    val mapId: UUID,
    val objectKey: String,
    val candidates: List<GardenMapObjectReference>,
    val afterResolution: (() -> Unit)? = null,
)

private data class PendingDeletion(
    val map: GardenMap,
    val selection: Set<GardenMapObjectReference>,
    val returnGroupId: UUID? = null,
)

private fun GardenMap.objectSnapshot(selection: GardenMapObjectReference): Any? = when (selection.kind) {
    GardenMapObjectKind.GROWING_AREA -> growingArea
    GardenMapObjectKind.BED -> beds.firstOrNull { it.id == selection.id }
    GardenMapObjectKind.PLANTING -> plantings.firstOrNull { it.id == selection.id }
    GardenMapObjectKind.PLANTING_GROUP -> plantingGroups.firstOrNull { it.id == selection.id }
}

private fun createInspectorDraft(
    map: GardenMap,
    selection: GardenMapObjectReference,
    locale: Locale,
): InspectorDraft? {
    val values = when (selection.kind) {
        GardenMapObjectKind.GROWING_AREA -> map.growingArea?.let { boundaryValues(it, map.displayUnits, locale) }
        GardenMapObjectKind.BED -> map.beds.firstOrNull { it.id == selection.id }?.polygon?.let {
            boundaryValues(it, map.displayUnits, locale)
        }
        GardenMapObjectKind.PLANTING -> map.plantings.firstOrNull { it.id == selection.id }?.let {
            linkedMapOf(
                "x" to formatMapNumber(it.center.xMeters, map.displayUnits, locale),
                "y" to formatMapNumber(it.center.yMeters, map.displayUnits, locale),
                "width" to formatMapNumber(it.widthMeters, map.displayUnits, locale),
                "height" to formatMapNumber(it.heightMeters, map.displayUnits, locale),
                "orientation" to it.orientationDegrees.toString().replace('.', java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator),
            )
        }
        GardenMapObjectKind.PLANTING_GROUP -> map.plantingGroups.firstOrNull { it.id == selection.id }?.let {
            linkedMapOf(
                "x" to formatMapNumber(it.origin.xMeters, map.displayUnits, locale),
                "y" to formatMapNumber(it.origin.yMeters, map.displayUnits, locale),
                "count" to it.count.toString(),
                "columns" to it.columns.toString(),
                "in-row" to formatMapNumber(it.inRowMeters, map.displayUnits, locale),
                "between-rows" to formatMapNumber(it.betweenRowsMeters, map.displayUnits, locale),
                "orientation" to it.orientationDegrees.toString().replace('.', java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator),
            )
        }
    } ?: return null
    return InspectorDraft(map.id, selection.key, values, values)
}

private fun boundaryValues(polygon: GardenPolygon, units: GardenMapUnits, locale: Locale): Map<String, String> {
    val minX = polygon.vertices.minOf { it.xMeters }
    val maxX = polygon.vertices.maxOf { it.xMeters }
    val minY = polygon.vertices.minOf { it.yMeters }
    val maxY = polygon.vertices.maxOf { it.yMeters }
    return linkedMapOf(
        "x" to formatMapNumber(minX, units, locale),
        "y" to formatMapNumber(minY, units, locale),
        "width" to formatMapNumber(maxX - minX, units, locale),
        "height" to formatMapNumber(maxY - minY, units, locale),
        "vertex-count" to polygon.vertices.size.toString(),
    ).apply {
        polygon.vertices.forEachIndexed { index, point ->
            put("vertex-$index-x", formatMapNumber(point.xMeters, units, locale))
            put("vertex-$index-y", formatMapNumber(point.yMeters, units, locale))
            put("vertex-$index-source", index.toString())
            put("edge-$index-dx", "0")
            put("edge-$index-dy", "0")
        }
    }
}

private fun GardenPolygon.withInspectorVertices(draft: InspectorDraft, units: GardenMapUnits): GardenPolygon {
    val count = requireNotNull(draft.values["vertex-count"]?.toIntOrNull())
    val changed = draft.values.filterKeys { it.startsWith("vertex-") } != draft.original.filterKeys { it.startsWith("vertex-") }
    if (!changed) return this
    return GardenPolygon((0 until count).map { draft.vertexPoint(it, this, units) })
}

private fun InspectorDraft.vertexPoint(index: Int, polygon: GardenPolygon, units: GardenMapUnits): GardenPoint {
    val source = values["vertex-$index-source"]?.toIntOrNull()
    val old = source?.let(polygon.vertices::getOrNull)
    fun coordinate(axis: String, previous: Double?): Double {
        val key = "vertex-$index-$axis"
        return if (previous != null && values[key] == original["vertex-$source-$axis"]) previous
        else units.toMeters(requireNotNull(values[key]?.let(::parseNumber)))
    }
    return GardenPoint(coordinate("x", old?.xMeters), coordinate("y", old?.yMeters))
}

private fun preciseDisplayNumber(meters: Double, units: GardenMapUnits, locale: Locale): String =
    java.math.BigDecimal.valueOf(units.toDisplay(meters)).stripTrailingZeros().toPlainString()
        .replace('.', java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator)

private fun InspectorDraft.withVertexRows(rows: List<Map<String, String>>): InspectorDraft {
    val updated = values.filterKeys { !it.startsWith("vertex-") && !it.startsWith("edge-") }.toMutableMap()
    updated["vertex-count"] = rows.size.toString()
    rows.forEachIndexed { index, row ->
        row.forEach { (key, value) -> updated["vertex-$index-$key"] = value }
        listOf("dx", "dy").forEach { axis ->
            updated["edge-$index-$axis"] = values["edge-$index-$axis"] ?: "0"
        }
    }
    return copy(values = updated, invalid = false)
}

private fun InspectorDraft.vertexRows(): List<Map<String, String>> =
    (0 until (values["vertex-count"]?.toIntOrNull() ?: 0)).map { index ->
        listOf("x", "y", "source").associateWith { values["vertex-$index-$it"].orEmpty() }
    }

private fun InspectorDraft.edgeOffsetsAreClear(): Boolean =
    values.filterKeys { it.startsWith("edge-") }.values.all { parseNumber(it) == 0.0 }

private fun applyInspectorDraft(
    map: GardenMap,
    selection: GardenMapObjectReference,
    draft: InspectorDraft,
    applyMapEdit: (UUID, (GardenMap) -> GardenMap) -> Boolean,
    applyGroupEdit: (UUID, PlantingGroup) -> Boolean,
): Boolean {
    val numbers = draft.values.mapValues { (_, value) -> parseNumber(value) }
    fun number(key: String) = requireNotNull(numbers[key]) { "Enter a valid number." }
    fun meters(key: String) = map.displayUnits.toMeters(number(key))
    return runCatching {
        if (selection.kind == GardenMapObjectKind.GROWING_AREA || selection.kind == GardenMapObjectKind.BED) {
            require(draft.edgeOffsetsAreClear())
        }
        when (selection.kind) {
            GardenMapObjectKind.GROWING_AREA -> {
                val polygon = requireNotNull(map.growingArea)
                val bounds = GardenMapWorldBounds.of(polygon)
                val dx = if (draft.values["x"] != draft.original["x"]) meters("x") - bounds.minX else 0.0
                val dy = if (draft.values["y"] != draft.original["y"]) meters("y") - bounds.minY else 0.0
                applyMapEdit(map.id) { current ->
                    val moved = current.translate(selection.moveTarget(), dx, dy)
                    val edited = polygon.withInspectorVertices(draft, map.displayUnits)
                    val boundary = GardenPolygon(edited.vertices.map { GardenPoint(it.xMeters + dx, it.yMeters + dy) })
                    val changed = if (draft.values["width"] != draft.original["width"] || draft.values["height"] != draft.original["height"]) {
                        boundary.withInspectorBounds(
                            bounds.minX + dx, bounds.minY + dy,
                            if (draft.values["width"] != draft.original["width"]) meters("width") else bounds.maxX - bounds.minX,
                            if (draft.values["height"] != draft.original["height"]) meters("height") else bounds.maxY - bounds.minY,
                        )
                    } else boundary
                    moved.copy(growingArea = changed)
                }
            }
            GardenMapObjectKind.BED -> {
                val bed = requireNotNull(map.beds.firstOrNull { it.id == selection.id })
                val bounds = GardenMapWorldBounds.of(bed.polygon)
                val dx = if (draft.values["x"] != draft.original["x"]) meters("x") - bounds.minX else 0.0
                val dy = if (draft.values["y"] != draft.original["y"]) meters("y") - bounds.minY else 0.0
                applyMapEdit(map.id) { current ->
                    val moved = current.translate(selection.moveTarget(), dx, dy)
                    val edited = bed.polygon.withInspectorVertices(draft, map.displayUnits)
                    val boundary = GardenPolygon(edited.vertices.map { GardenPoint(it.xMeters + dx, it.yMeters + dy) })
                    moved.copy(beds = moved.beds.map {
                        if (it.id == bed.id) {
                            it.copy(polygon = if (draft.values["width"] != draft.original["width"] || draft.values["height"] != draft.original["height"]) boundary.withInspectorBounds(
                                bounds.minX + dx, bounds.minY + dy,
                                if (draft.values["width"] != draft.original["width"]) meters("width") else bounds.maxX - bounds.minX,
                                if (draft.values["height"] != draft.original["height"]) meters("height") else bounds.maxY - bounds.minY,
                            ) else boundary)
                        } else it
                    })
                }
            }
            GardenMapObjectKind.PLANTING -> {
                val planting = requireNotNull(map.plantings.firstOrNull { it.id == selection.id })
                val changed = PlantingPlacement(
                    GardenPoint(
                        if (draft.values["x"] != draft.original["x"]) meters("x") else planting.center.xMeters,
                        if (draft.values["y"] != draft.original["y"]) meters("y") else planting.center.yMeters,
                    ),
                    if (draft.values["width"] != draft.original["width"]) meters("width") else planting.widthMeters,
                    if (draft.values["height"] != draft.original["height"]) meters("height") else planting.heightMeters,
                )
                applyMapEdit(map.id) { current ->
                    current.copy(plantings = current.plantings.map {
                        if (it.id == planting.id) it.copy(
                            center = changed.center,
                            widthMeters = changed.widthMeters,
                            heightMeters = changed.heightMeters,
                            orientationDegrees = if (draft.values["orientation"] != draft.original["orientation"]) number("orientation") else it.orientationDegrees,
                        ) else it
                    })
                }
            }
            GardenMapObjectKind.PLANTING_GROUP -> {
                val group = requireNotNull(map.plantingGroups.firstOrNull { it.id == selection.id })
                val changed = group.copy(
                    origin = GardenPoint(
                        if (draft.values["x"] != draft.original["x"]) meters("x") else group.origin.xMeters,
                        if (draft.values["y"] != draft.original["y"]) meters("y") else group.origin.yMeters,
                    ),
                    count = requireNotNull(draft.values["count"]?.toIntOrNull()),
                    columns = requireNotNull(draft.values["columns"]?.toIntOrNull()),
                    inRowMeters = if (draft.values["in-row"] != draft.original["in-row"]) meters("in-row") else group.inRowMeters,
                    betweenRowsMeters = if (draft.values["between-rows"] == draft.original["between-rows"]) group.betweenRowsMeters else draft.values["between-rows"]?.takeIf(String::isNotBlank)?.let {
                        map.displayUnits.toMeters(requireNotNull(parseNumber(it)))
                    },
                    orientationDegrees = if (draft.values["orientation"] != draft.original["orientation"]) number("orientation") else group.orientationDegrees,
                )
                applyGroupEdit(map.id, changed)
            }
        }
    }.getOrDefault(false)
}

private fun GardenPolygon.withInspectorBounds(x: Double, y: Double, width: Double, height: Double): GardenPolygon {
    require(width.isFinite() && width > 0.0 && height.isFinite() && height > 0.0)
    val minX = vertices.minOf { it.xMeters }
    val minY = vertices.minOf { it.yMeters }
    val oldWidth = vertices.maxOf { it.xMeters } - minX
    val oldHeight = vertices.maxOf { it.yMeters } - minY
    require(oldWidth > 0.0 && oldHeight > 0.0)
    return GardenPolygon(vertices.map { point ->
        GardenPoint(
            x + (point.xMeters - minX) / oldWidth * width,
            y + (point.yMeters - minY) / oldHeight * height,
        )
    })
}

@Composable
private fun GardenMapInspectorPanel(
    map: GardenMap,
    maps: List<GardenMap>,
    selection: GardenMapObjectReference,
    draft: InspectorDraft,
    canUndo: Boolean,
    canRedo: Boolean,
    onDraftChanged: (InspectorDraft) -> Unit,
    onApply: () -> Unit,
    onDiscard: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onGroupMemberEdit: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onMoveToBed: () -> Unit,
    onGroupReset: () -> Boolean,
    onDuplicate: () -> Unit,
    onSelectObject: (GardenMapObjectReference) -> Unit,
    onSelectMap: (GardenMap) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val units = map.displayUnits
    val locale = currentLocale()
    var objectsExpanded by remember(map.id, selection.key) { mutableStateOf(false) }
    var mapsExpanded by remember(map.id) { mutableStateOf(false) }
    var confirmReset by remember(map.id, selection.key) { mutableStateOf(false) }
    val fields = when (selection.kind) {
        GardenMapObjectKind.GROWING_AREA, GardenMapObjectKind.BED -> listOf(
            "x" to stringResource(R.string.planting_x, units.unitLabel()),
            "y" to stringResource(R.string.planting_y, units.unitLabel()),
            "width" to stringResource(R.string.garden_map_width, units.unitLabel()),
            "height" to stringResource(R.string.garden_map_height, units.unitLabel()),
        )
        GardenMapObjectKind.PLANTING -> listOf(
            "x" to stringResource(R.string.planting_x, units.unitLabel()),
            "y" to stringResource(R.string.planting_y, units.unitLabel()),
            "width" to stringResource(R.string.garden_map_width, units.unitLabel()),
            "height" to stringResource(R.string.garden_map_height, units.unitLabel()),
            "orientation" to stringResource(R.string.group_orientation),
        )
        GardenMapObjectKind.PLANTING_GROUP -> listOf(
            "x" to stringResource(R.string.planting_x, units.unitLabel()),
            "y" to stringResource(R.string.planting_y, units.unitLabel()),
            "count" to stringResource(R.string.group_count),
            "columns" to stringResource(R.string.group_columns),
            "in-row" to stringResource(R.string.guidance_in_row, units.unitLabel()),
            "between-rows" to stringResource(R.string.guidance_between_rows, units.unitLabel()),
            "orientation" to stringResource(R.string.group_orientation),
        )
    }
    val valid = inspectorDraftIsValid(selection.kind, draft)
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
    ) {
    Column(
        modifier = Modifier.weight(1f, fill = false).testTag("inspector:panel").verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.garden_map_inspector_title, gardenMapObjectLabel(map, selection)),
            style = MaterialTheme.typography.titleMedium,
        )
        val sourceBedId = when (selection.kind) {
            GardenMapObjectKind.PLANTING -> map.plantings.firstOrNull { it.id == selection.id }
                ?.takeIf { planting -> map.plantingGroups.none { planting.id in it.memberIds } }?.bedId
            GardenMapObjectKind.PLANTING_GROUP -> map.plantingGroups.firstOrNull { it.id == selection.id }?.bedId
            else -> null
        }
        if (sourceBedId != null && map.beds.any { it.id != sourceBedId }) {
            Button(onClick = onMoveToBed, enabled = !draft.isDirty, modifier = Modifier.testTag("action:move-to-bed")) {
                Text(stringResource(R.string.move_to_bed))
            }
        }
        val isGroupMember = selection.kind == GardenMapObjectKind.PLANTING &&
            map.plantingGroups.any { selection.id in it.memberIds }
        if (isGroupMember) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onGroupMemberEdit(false) }, enabled = !draft.isDirty,
                    modifier = Modifier.testTag("action:group-member:delete")) {
                    Text(stringResource(R.string.group_member_delete))
                }
                Button(onClick = { onGroupMemberEdit(true) }, enabled = !draft.isDirty,
                    modifier = Modifier.testTag("action:group-member:detach")) {
                    Text(stringResource(R.string.group_member_detach))
                }
            }
        }
        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text(stringResource(R.string.group_reset)) },
                text = { Text(stringResource(R.string.group_reset_message)) },
                confirmButton = {
                    TextButton(onClick = { onGroupReset(); confirmReset = false },
                        modifier = Modifier.testTag("dialog:group-reset:confirm")) {
                        Text(stringResource(R.string.group_reset))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReset = false },
                        modifier = Modifier.testTag("dialog:group-reset:cancel")) {
                        Text(stringResource(R.string.garden_map_cancel))
                    }
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                Button(
                    onClick = { objectsExpanded = true },
                    modifier = Modifier.testTag("action:inspector:choose-object"),
                ) { Text(stringResource(R.string.garden_map_switch_object)) }
                DropdownMenu(expanded = objectsExpanded, onDismissRequest = { objectsExpanded = false }) {
                    map.selectableObjects().filterNot { it.key == selection.key }.forEach { objectChoice ->
                        DropdownMenuItem(
                            text = { Text(gardenMapObjectLabel(map, objectChoice)) },
                            onClick = {
                                objectsExpanded = false
                                onSelectObject(objectChoice)
                            },
                            modifier = Modifier.testTag("inspector:object:${gardenMapObjectTestTag(map, objectChoice).removePrefix("map:object:")}"),
                        )
                    }
                }
            }
            if (maps.size > 1) {
                Box {
                    Button(
                        onClick = { mapsExpanded = true },
                        modifier = Modifier.testTag("action:inspector:switch-map"),
                    ) { Text(stringResource(R.string.garden_map_switch_map)) }
                    DropdownMenu(expanded = mapsExpanded, onDismissRequest = { mapsExpanded = false }) {
                        maps.filterNot { it.id == map.id }.forEach { mapChoice ->
                            DropdownMenuItem(
                                text = { Text(mapChoice.name) },
                                onClick = {
                                    mapsExpanded = false
                                    onSelectMap(mapChoice)
                                },
                                modifier = Modifier.testTag("inspector:map:${mapChoice.name}"),
                            )
                        }
                    }
                }
            }
            TextButton(
                onClick = onClose,
                modifier = Modifier.testTag("action:inspector:close"),
            ) { Text(stringResource(R.string.garden_map_close_inspector)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onUndo,
                enabled = canUndo && !draft.isDirty,
                modifier = Modifier.testTag("action:map-undo"),
            ) { Text(stringResource(R.string.garden_map_undo)) }
            Button(
                onClick = onRedo,
                enabled = canRedo && !draft.isDirty,
                modifier = Modifier.testTag("action:map-redo"),
            ) { Text(stringResource(R.string.garden_map_redo)) }
        }
        fields.forEach { (key, label) ->
            OutlinedTextField(
                value = draft.values[key].orEmpty(),
                onValueChange = { value ->
                    onDraftChanged(draft.copy(values = draft.values + (key to value), invalid = false))
                },
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth().testTag("field:inspector:$key"),
                singleLine = true,
            )
        }
        if (selection.kind == GardenMapObjectKind.GROWING_AREA || selection.kind == GardenMapObjectKind.BED) {
            val count = draft.values["vertex-count"]?.toIntOrNull() ?: 0
            repeat(count) { index ->
                listOf("x", "y").forEach { axis ->
                    val key = "vertex-$index-$axis"
                    OutlinedTextField(
                        value = draft.values[key].orEmpty(),
                        onValueChange = { onDraftChanged(draft.copy(values = draft.values + (key to it), invalid = false)) },
                        label = { Text(stringResource(if (axis == "x") R.string.boundary_vertex_x else R.string.boundary_vertex_y, index + 1, units.unitLabel())) },
                        modifier = Modifier.fillMaxWidth().testTag("field:inspector:$key"),
                        singleLine = true,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val rows = draft.vertexRows().toMutableList()
                            val polygon = requireNotNull(map.boundary(selection))
                            val first = draft.vertexPoint(index, polygon, units)
                            val next = draft.vertexPoint((index + 1) % rows.size, polygon, units)
                            val midpoint = mapOf(
                                "x" to preciseDisplayNumber((first.xMeters + next.xMeters) / 2, units, locale),
                                "y" to preciseDisplayNumber((first.yMeters + next.yMeters) / 2, units, locale),
                                "source" to "",
                            )
                            rows.add(index + 1, midpoint)
                            onDraftChanged(draft.withVertexRows(rows))
                        },
                        enabled = draft.edgeOffsetsAreClear() && listOf(index, (index + 1) % count).all { i ->
                            listOf("x", "y").all { axis -> draft.values["vertex-$i-$axis"]?.let(::parseNumber) != null }
                        },
                        modifier = Modifier.testTag("action:boundary:add-$index"),
                    ) { Text(stringResource(R.string.boundary_add_vertex, index + 1)) }
                    Button(
                        onClick = {
                            val rows = draft.vertexRows().toMutableList()
                            rows.removeAt(index)
                            onDraftChanged(draft.withVertexRows(rows))
                        },
                        enabled = count > 3 && draft.edgeOffsetsAreClear(),
                        modifier = Modifier.testTag("action:boundary:remove-$index"),
                    ) { Text(stringResource(R.string.boundary_remove_vertex, index + 1)) }
                }
                val offsets = draft.values["edge-$index-dx"].orEmpty() to draft.values["edge-$index-dy"].orEmpty()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = offsets.first,
                        onValueChange = { onDraftChanged(draft.copy(values = draft.values + ("edge-$index-dx" to it), invalid = false)) },
                        label = { Text(stringResource(R.string.boundary_edge_dx, index + 1, units.unitLabel())) },
                        modifier = Modifier.weight(1f).testTag("field:boundary:edge-$index-dx"),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = offsets.second,
                        onValueChange = { onDraftChanged(draft.copy(values = draft.values + ("edge-$index-dy" to it), invalid = false)) },
                        label = { Text(stringResource(R.string.boundary_edge_dy, index + 1, units.unitLabel())) },
                        modifier = Modifier.weight(1f).testTag("field:boundary:edge-$index-dy"),
                        singleLine = true,
                    )
                }
                val dx = parseNumber(offsets.first)
                val dy = parseNumber(offsets.second)
                val endpoints = listOf(index, (index + 1) % count)
                Button(
                    onClick = {
                        val rows = draft.vertexRows().toMutableList()
                        val polygon = requireNotNull(map.boundary(selection))
                        endpoints.forEach { endpoint ->
                            val row = rows[endpoint]
                            val point = draft.vertexPoint(endpoint, polygon, units)
                            val x = point.xMeters + units.toMeters(requireNotNull(dx))
                            val y = point.yMeters + units.toMeters(requireNotNull(dy))
                            rows[endpoint] = row + mapOf(
                                "x" to if (dx == 0.0) row.getValue("x") else preciseDisplayNumber(x, units, locale),
                                "y" to if (dy == 0.0) row.getValue("y") else preciseDisplayNumber(y, units, locale),
                            )
                        }
                        val changed = draft.withVertexRows(rows)
                        onDraftChanged(changed.copy(values = changed.values + mapOf(
                            "edge-$index-dx" to "0",
                            "edge-$index-dy" to "0",
                        )))
                    },
                    enabled = dx != null && dy != null && endpoints.all { i ->
                        listOf("x", "y").all { axis -> draft.values["vertex-$i-$axis"]?.let(::parseNumber) != null }
                    },
                    modifier = Modifier.testTag("action:boundary:move-$index"),
                ) { Text(stringResource(R.string.boundary_move_edge, index + 1)) }
            }
        }
        if (selection.kind == GardenMapObjectKind.PLANTING_GROUP) {
            val group = map.plantingGroups.first { it.id == selection.id }
            Text(stringResource(R.string.group_capacity_value, group.count), Modifier.testTag("group:capacity"))
            Text(stringResource(R.string.group_active_value, group.memberIds.size), Modifier.testTag("group:active"))
            val vacancies = (0 until group.count).filterNot { it in group.memberPositions }.map { it + 1 }
            if (vacancies.isNotEmpty()) {
                Text(stringResource(R.string.group_vacancies, vacancies.joinToString()), Modifier.testTag("group:vacancies"))
            }
            Button(onClick = { confirmReset = true }, enabled = !draft.isDirty,
                modifier = Modifier.testTag("action:group:reset")) {
                Text(stringResource(R.string.group_reset))
            }
        }
        if (draft.invalid) {
            Text(
                stringResource(R.string.garden_map_invalid_geometry),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("message:inspector-invalid"),
            )
        }
        if (!isGroupMember) {
            Button(onClick = onDelete, enabled = !draft.isDirty,
                modifier = Modifier.testTag("action:delete-selection")) {
                Text(stringResource(R.string.garden_map_delete))
            }
        }
        if ((selection.kind == GardenMapObjectKind.GROWING_AREA || selection.kind == GardenMapObjectKind.BED) &&
            !draft.edgeOffsetsAreClear()) {
            Text(stringResource(R.string.boundary_finish_edge_offsets))
        }
        Button(onClick = onDuplicate, enabled = !draft.isDirty,
            modifier = Modifier.testTag("action:inspector:duplicate")) {
            Text(stringResource(R.string.duplicate_action))
        }
    }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onApply,
                enabled = draft.isDirty && valid,
                modifier = Modifier.testTag("action:inspector:apply"),
            ) { Text(stringResource(R.string.garden_map_apply)) }
            Button(
                onClick = onDiscard,
                enabled = draft.isDirty,
                modifier = Modifier.testTag("action:inspector:discard"),
            ) { Text(stringResource(R.string.garden_map_cancel)) }
        }
    }
}

private fun inspectorDraftIsValid(kind: GardenMapObjectKind, draft: InspectorDraft): Boolean {
    fun number(key: String) = draft.values[key]?.let(::parseNumber)
    fun positive(key: String) = number(key)?.let { it > 0.0 } == true
    if (!draft.isDirty || number("x") == null || number("y") == null) return false
    return when (kind) {
        GardenMapObjectKind.GROWING_AREA, GardenMapObjectKind.BED -> {
            val count = draft.values["vertex-count"]?.toIntOrNull() ?: 0
            positive("width") && positive("height") && count >= 3 &&
                draft.edgeOffsetsAreClear() &&
                (0 until count).all { number("vertex-$it-x") != null && number("vertex-$it-y") != null }
        }
        GardenMapObjectKind.PLANTING ->
            positive("width") && positive("height") && number("orientation") != null
        GardenMapObjectKind.PLANTING_GROUP -> {
            val count = draft.values["count"]?.toIntOrNull()
            val columns = draft.values["columns"]?.toIntOrNull()
            val betweenRows = draft.values["between-rows"].orEmpty()
            val validInRow = positive("in-row") || draft.values["in-row"] == draft.original["in-row"]
            val validBetweenRows = positive("between-rows") ||
                (betweenRows.isNotBlank() && draft.values["between-rows"] == draft.original["between-rows"])
            count != null && count in 1..1000 && columns != null && columns in 1..count &&
                validInRow && (betweenRows.isBlank() || validBetweenRows) &&
                (columns == count || validBetweenRows) && number("orientation") != null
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
    onGroupChange: (PlantingGroup, Boolean) -> Unit,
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
    GroupFields("group-new", map, null, bed.id, cropId) { group, _ -> onGroupAdd(group) }
    map.plantingGroups.forEachIndexed { index, group ->
        Text(stringResource(R.string.group_named, index + 1, stringResource(cropNameRes(group.cropId)), map.beds.first { it.id == group.bedId }.name))
        GroupFields("group-$index", map, group, group.bedId, group.cropId.value, onGroupChange)
        val example = (map.plantings.firstOrNull { it.id in group.memberIds }
            ?: Planting(group.id, group.bedId, group.cropId, group.origin, group.widthMeters, group.heightMeters))
            .copy(id = group.id, guidance = group.guidance)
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
    onApply: (PlantingGroup, Boolean) -> Unit,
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
    var pending by remember(map.id, tag) { mutableStateOf<PlantingGroup?>(null) }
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
    if (group == null) {
        Field(width, { width = it }, stringResource(R.string.group_width, units.unitLabel()), "width")
        Field(height, { height = it }, stringResource(R.string.group_height, units.unitLabel()), "height")
    }
    val n = count.toIntOrNull()
    val cols = if (grid) columns.toIntOrNull() else n
    val px = parseNumber(x)
    val py = parseNumber(y)
    val inRowSpacing = parseNumber(spacing)
    val betweenRowSpacing = if (grid) parseNumber(rows) else null
    val angle = parseNumber(orientation)
    val w = group?.let { units.toDisplay(it.widthMeters) } ?: parseNumber(width)
    val h = group?.let { units.toDisplay(it.heightMeters) } ?: parseNumber(height)
    val valid = cropId.isNotBlank() && n != null && n in 1..1000 && cols != null && cols in 1..n &&
        (!grid || (cols < n && betweenRowSpacing != null && betweenRowSpacing > 0.0)) &&
        px != null && py != null && inRowSpacing != null && inRowSpacing > 0.0 && angle != null &&
        w != null && w > 0.0 && h != null && h > 0.0
    Button(enabled = valid, modifier = Modifier.testTag("action:$tag:apply"), onClick = {
        error = !attemptGeometryChange({}) {
            val draft = PlantingGroup(
                group?.id ?: UUID.randomUUID(), bedId, CropId(cropId),
                GardenPoint(
                    if (group != null && x == formatMapNumber(group.origin.xMeters, units, locale)) group.origin.xMeters else units.toMeters(px!!),
                    if (group != null && y == formatMapNumber(group.origin.yMeters, units, locale)) group.origin.yMeters else units.toMeters(py!!),
                ), n!!, cols!!,
                if (group != null && spacing == formatMapNumber(group.inRowMeters, units, locale)) group.inRowMeters else units.toMeters(inRowSpacing!!),
                if (group != null && ((!grid && group.columns == group.count) ||
                    (grid && rows == formatMapNumber(group.betweenRowsMeters, units, locale)))) {
                    group.betweenRowsMeters
                } else betweenRowSpacing?.let(units::toMeters), angle!!,
                group?.widthMeters ?: units.toMeters(w!!), group?.heightMeters ?: units.toMeters(h!!), group?.memberIds ?: emptyList(), group?.guidance,
                group?.memberPositions ?: emptyList(),
            )
            if (group != null && group.memberPositions.any { it >= draft.count }) pending = draft
            else onApply(draft, false)
        }
    }) { Text(stringResource(if (group == null) R.string.group_add else R.string.garden_map_apply)) }
    if (error) Text(stringResource(R.string.group_invalid), color = MaterialTheme.colorScheme.error)
    pending?.let { draft ->
        CapacityConfirmation(group!!.memberPositions.filter { it >= draft.count }.map { it + 1 },
            onCancel = { pending = null }, onConfirm = {
                pending = null
                error = !attemptGeometryChange({}) { onApply(draft, true) }
            })
    }
}

@Composable
private fun CapacityConfirmation(positions: List<Int>, onCancel: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.group_capacity_confirm_title)) },
        text = { Text(stringResource(R.string.group_capacity_confirm_message, positions.joinToString()),
            Modifier.testTag("dialog:capacity:message")) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("dialog:capacity:confirm")) {
                Text(stringResource(R.string.garden_map_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.testTag("dialog:capacity:cancel")) {
                Text(stringResource(R.string.garden_map_cancel))
            }
        },
    )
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
    preview: GardenMap? = null,
    viewport: GardenMapCanvasViewport,
    selectedObject: GardenMapObjectReference?,
    gridSpacingMeters: Double? = null,
    multiMode: Boolean = false,
    multiSelection: Set<GardenMapObjectReference> = emptySet(),
    additionalHighlights: Set<GardenMapObjectReference> = emptySet(),
    onMultiSelection: (Set<GardenMapObjectReference>) -> Unit = {},
    onMultiMovementCommit: (GardenMap, Set<GardenMapObjectReference>, Double, Double) -> Unit = { _, _, _, _ -> },
    interactionEnabled: Boolean = true,
    movementEnabled: Boolean = false,
    additionalPointerDetected: () -> Boolean = { false },
    onManipulationChanged: (Boolean) -> Unit = {},
    gestureCancellation: Int = 0,
    onMovementPreview: (GardenMap?) -> Unit = {},
    boundaryPreview: List<GardenPoint>? = null,
    onBoundaryPreview: (List<GardenPoint>?) -> Unit = {},
    invalidBoundaryPreview: Boolean = false,
    onMovementCommit: (GardenMap, GardenMapObjectReference, Double, Double) -> Unit = { _, _, _, _ -> },
    onCanopyCommit: (GardenMap, GardenMap) -> Unit = { _, _ -> },
    onCanopyInvalid: (Boolean) -> Unit = {},
    onBoundaryCommit: (GardenMap, GardenMapObjectReference, BoundaryHandle, Double, Double) -> Unit = { _, _, _, _, _ -> },
    onCanvasSizeChanged: (Size) -> Unit,
    onTap: (Offset, Size) -> Unit,
    onViewportChanged: (GardenMapCanvasViewport) -> Unit,
    modifier: Modifier = Modifier,
    placementVertices: List<GardenPoint> = emptyList(),
) {
    val zoomDescription = stringResource(R.string.garden_map_canvas_description, map.name, (viewport.zoom * 100).toInt())
    val drawnMap = preview ?: map
    val labels = drawnMap.plantings.associate { it.id to stringResource(cropNameRes(it.cropId)) }
    val density = LocalDensity.current.density
    var measuredCanvasSize by remember(map.id) { mutableStateOf(Size.Zero) }
    val markerNames = if (measuredCanvasSize == Size.Zero) emptyList() else {
        drawnMap.plantings.filter {
            it.artworkWidth(viewport, measuredCanvasSize) < 48f * density
        }.map { labels.getValue(it.id) }
    }
    val markerDescription = if (markerNames.isEmpty()) null else {
        stringResource(R.string.garden_map_marker_description, markerNames.joinToString(", "))
    }
    val highlights = (if (multiMode) multiSelection else setOfNotNull(selectedObject)) + additionalHighlights
    val selectedPlantingIds = highlights.flatMap { selection ->
        when (selection.kind) {
            GardenMapObjectKind.PLANTING -> listOf(selection.id)
            GardenMapObjectKind.PLANTING_GROUP ->
                drawnMap.plantingGroups.firstOrNull { it.id == selection.id }?.memberIds.orEmpty()
            else -> emptyList()
        }
    }.toSet()
    val selectedPlantings = drawnMap.plantings.filter { it.id in selectedPlantingIds }
    val locale = currentLocale()
    val selectedDescriptions = selectedPlantings.map {
        val guidance = it.guidance
        val directions = listOfNotNull(
            guidance?.inRowMeters?.let { distance ->
                stringResource(R.string.selected_guidance_in_row, formatMapNumber(distance, map.displayUnits, locale), map.displayUnits.unitLabel())
            },
            guidance?.betweenRowsMeters?.let { distance ->
                stringResource(R.string.selected_guidance_between_rows, formatMapNumber(distance, map.displayUnits, locale), map.displayUnits.unitLabel())
            },
        )
        listOf(stringResource(R.string.selected_planting_footprint, labels.getValue(it.id)),
            if (guidance == null) stringResource(R.string.selected_planting_no_guidance)
            else stringResource(R.string.selected_planting_guidance)).plus(directions).joinToString(" ")
    }
    val plantingWarnings = remember(drawnMap) {
        drawnMap.plantings.associate { it.id to drawnMap.plantingWarnings(it.id) }
    }
    val warningDescriptions = drawnMap.plantings.flatMap { planting ->
        val warnings = plantingWarnings.getValue(planting.id)
        listOfNotNull(
            stringResource(R.string.planting_outside).takeIf { PlantingWarning.OUTSIDE_BED in warnings },
            stringResource(R.string.planting_overlap).takeIf { PlantingWarning.OVERLAP in warnings },
        ).map { "${labels.getValue(planting.id)}: $it" }
    }
    val latestViewport by rememberUpdatedState(viewport)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnViewportChanged by rememberUpdatedState(onViewportChanged)
    val latestOnCanvasSizeChanged by rememberUpdatedState(onCanvasSizeChanged)
    val latestMap by rememberUpdatedState(map)
    val latestSelection by rememberUpdatedState(selectedObject)
    val latestMovementEnabled by rememberUpdatedState(movementEnabled)
    val latestAdditionalPointerDetected by rememberUpdatedState(additionalPointerDetected)
    val latestOnManipulationChanged by rememberUpdatedState(onManipulationChanged)
    val latestOnMovementPreview by rememberUpdatedState(onMovementPreview)
    val latestOnBoundaryPreview by rememberUpdatedState(onBoundaryPreview)
    val latestOnMovementCommit by rememberUpdatedState(onMovementCommit)
    val latestOnCanopyCommit by rememberUpdatedState(onCanopyCommit)
    val latestOnCanopyInvalid by rememberUpdatedState(onCanopyInvalid)
    val latestOnMultiSelection by rememberUpdatedState(onMultiSelection)
    val latestOnMultiMovementCommit by rememberUpdatedState(onMultiMovementCommit)
    var marquee by remember(map.id) { mutableStateOf<Pair<Offset, Offset>?>(null) }
    val latestOnBoundaryCommit by rememberUpdatedState(onBoundaryCommit)
    Canvas(
        modifier
            .clipToBounds()
            .semantics { contentDescription = (listOfNotNull(zoomDescription, markerDescription) + selectedDescriptions + warningDescriptions).joinToString(" ") }
            .onSizeChanged {
                measuredCanvasSize = Size(it.width.toFloat(), it.height.toFloat())
                latestOnCanvasSizeChanged(measuredCanvasSize)
            }
            .pointerInput(map, selectedObject?.key, multiMode, multiSelection, interactionEnabled, gridSpacingMeters, gestureCancellation) {
                if (interactionEnabled) awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    if (firstDown.isConsumed) return@awaitEachGesture
                    var changed = false
                    var accumulatedPan = Offset.Zero
                    var gestureViewport = latestViewport
                    val canvasSizeInPx = Size(size.width.toFloat(), size.height.toFloat())
                    val startMap = latestMap
                    val allowMovement = latestMovementEnabled
                    val selectedPlanting = latestSelection?.takeIf { it.kind == GardenMapObjectKind.PLANTING }
                        ?.let { ref -> startMap.plantings.firstOrNull { it.id == ref.id } }
                    val canopyHandle = selectedPlanting?.takeIf { allowMovement && !multiMode }?.let { planting ->
                        canopyHandles(planting, gestureViewport, canvasSizeInPx, density)
                            .entries.firstOrNull { (it.value - firstDown.position).getDistance() <= 20f * density }?.key
                    }
                    val selectedGroup = latestSelection?.takeIf { it.kind == GardenMapObjectKind.PLANTING_GROUP }
                        ?.let { ref -> startMap.plantingGroups.firstOrNull { it.id == ref.id } }
                    val groupHandle = selectedGroup != null && allowMovement && !multiMode &&
                        (groupRotationHandle(selectedGroup, gestureViewport, canvasSizeInPx, density) - firstDown.position).getDistance() <= 24f * density
                    val boundaryHandle = latestSelection?.takeIf { allowMovement && !multiMode }?.let { selected ->
                        startMap.boundary(selected)?.handles()?.map { (handle, point) ->
                            handle to (gestureViewport.worldToCanvas(point, canvasSizeInPx) - firstDown.position).getDistance()
                        }?.filter { it.second <= 24f * density }?.minByOrNull { it.second }?.first
                    }
                    val topArtwork = startMap.plantings.inGroundDepthOrder().asReversed()
                        .firstOrNull { it.artworkContains(firstDown.position, gestureViewport, canvasSizeInPx, density) }
                    var selection = latestSelection?.takeIf {
                        canopyHandle != null || boundaryHandle != null || groupHandle ||
                            (it in gestureViewport.hitTest(startMap, firstDown.position, canvasSizeInPx, density) &&
                                (it.kind != GardenMapObjectKind.PLANTING || topArtwork == null || topArtwork.id == it.id))
                    }
                    val moveMulti = multiMode && gestureViewport.hitTest(startMap, firstDown.position, canvasSizeInPx, density)
                        .any { it in multiSelection }
                    var moveStarted = false
                    var navigating = !allowMovement
                    var interrupted = false
                    var proposedCanopy: GardenMap? = null
                    var invalidCanopy = false
                    var dx = 0.0
                    var dy = 0.0
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val active = event.changes.filter { it.pressed || it.previousPressed }
                            if (event.changes.any { it.isConsumed } ||
                                latestAdditionalPointerDetected() &&
                                (canopyHandle != null || boundaryHandle != null || groupHandle ||
                                    moveStarted && (selection != null || multiMode))) {
                                interrupted = true
                                latestOnMovementPreview(null)
                                latestOnBoundaryPreview(null)
                            }
                            if (active.isNotEmpty() && !interrupted) {
                                if (multiMode && active.size > 1 && !moveStarted) navigating = true
                                val previousCentroid = active.pointerCentroid(previous = true)
                                val centroid = active.pointerCentroid(previous = false)
                                val pan = centroid - previousCentroid
                                accumulatedPan += pan
                                if ((canopyHandle != null || boundaryHandle != null || groupHandle) && active.size > 1) {
                                    interrupted = true
                                    latestOnMovementPreview(null)
                                    latestOnBoundaryPreview(null)
                                } else if (groupHandle && selectedGroup != null && active.size == 1) {
                                    if (accumulatedPan.getDistance() > viewConfiguration.touchSlop) moveStarted = true
                                    if (moveStarted && allowMovement) {
                                        proposedCanopy = runCatching {
                                            val start = gestureViewport.canvasToWorld(firstDown.position, canvasSizeInPx)
                                            val end = gestureViewport.canvasToWorld(centroid, canvasSizeInPx)
                                            val startAngle = atan2(start.yMeters - selectedGroup.origin.yMeters, start.xMeters - selectedGroup.origin.xMeters)
                                            val endAngle = atan2(end.yMeters - selectedGroup.origin.yMeters, end.xMeters - selectedGroup.origin.xMeters)
                                            startMap.rotatePlantingGroup(selectedGroup.id, selectedGroup.orientationDegrees + Math.toDegrees(endAngle - startAngle))
                                        }.getOrNull()
                                        invalidCanopy = proposedCanopy == null
                                        latestOnCanopyInvalid(invalidCanopy)
                                        latestOnMovementPreview(proposedCanopy)
                                        changed = true
                                    }
                                } else if (canopyHandle != null && selectedPlanting != null && active.size == 1) {
                                    if (accumulatedPan.getDistance() > viewConfiguration.touchSlop) moveStarted = true
                                    if (moveStarted && allowMovement) {
                                        proposedCanopy = runCatching {
                                            val angle = Math.toRadians(selectedPlanting.orientationDegrees)
                                            val delta = centroid - firstDown.position
                                            val scale = gestureViewport.pixelsPerMeter(canvasSizeInPx)
                                            var deltaX = delta.x / scale.toDouble()
                                            var deltaY = -delta.y / (scale * GardenMapCanvasViewport.GROUND_DEPTH_SCALE).toDouble()
                                            if (gridSpacingMeters != null && canopyHandle != CanopyHandle.ROTATION) {
                                                val widthHandle = canopyHandle == CanopyHandle.WIDTH
                                                val distance = if (widthHandle) selectedPlanting.widthMeters / 2 else selectedPlanting.heightMeters / 2
                                                val axisX = if (widthHandle) cos(angle) else -sin(angle)
                                                val axisY = if (widthHandle) sin(angle) else cos(angle)
                                                val anchor = GardenPoint(
                                                    selectedPlanting.center.xMeters + axisX * distance,
                                                    selectedPlanting.center.yMeters + axisY * distance,
                                                )
                                                val snapped = snapTranslation(anchor, deltaX, deltaY, gridSpacingMeters)
                                                deltaX = snapped.first
                                                deltaY = snapped.second
                                            }
                                            invalidCanopy = false
                                            val changedPlanting = when (canopyHandle) {
                                                CanopyHandle.WIDTH -> {
                                                    val width = selectedPlanting.widthMeters + 2 * (deltaX * cos(angle) + deltaY * sin(angle))
                                                    invalidCanopy = !width.isFinite() || width <= 0.0
                                                    selectedPlanting.copy(widthMeters = if (invalidCanopy) 0.0001 else width)
                                                }
                                                CanopyHandle.HEIGHT -> {
                                                    val height = selectedPlanting.heightMeters + 2 * (-deltaX * sin(angle) + deltaY * cos(angle))
                                                    invalidCanopy = !height.isFinite() || height <= 0.0
                                                    selectedPlanting.copy(heightMeters = if (invalidCanopy) 0.0001 else height)
                                                }
                                                CanopyHandle.ROTATION -> {
                                                    val start = gestureViewport.canvasToWorld(firstDown.position, canvasSizeInPx)
                                                    val end = gestureViewport.canvasToWorld(centroid, canvasSizeInPx)
                                                    val startAngle = atan2(start.yMeters - selectedPlanting.center.yMeters, start.xMeters - selectedPlanting.center.xMeters)
                                                    val endAngle = atan2(end.yMeters - selectedPlanting.center.yMeters, end.xMeters - selectedPlanting.center.xMeters)
                                                    selectedPlanting.copy(orientationDegrees = selectedPlanting.orientationDegrees + Math.toDegrees(endAngle - startAngle))
                                                }
                                            }
                                            startMap.copy(plantings = startMap.plantings.map { if (it.id == changedPlanting.id) changedPlanting else it })
                                        }.getOrNull()
                                        if (proposedCanopy == null) invalidCanopy = true
                                        latestOnCanopyInvalid(invalidCanopy)
                                        latestOnMovementPreview(proposedCanopy)
                                        changed = true
                                    }
                                } else if ((selection != null || multiMode) && active.size > 1 && moveStarted) {
                                    interrupted = true
                                    latestOnMovementPreview(null)
                                    latestOnBoundaryPreview(null)
                                    marquee = null
                                } else if (multiMode && active.size == 1 && !navigating) {
                                    if (accumulatedPan.getDistance() > viewConfiguration.touchSlop) moveStarted = true
                                    if (moveStarted) {
                                        changed = true
                                        if (moveMulti && allowMovement) {
                                            val start = gestureViewport.canvasToWorld(firstDown.position, canvasSizeInPx)
                                            val end = gestureViewport.canvasToWorld(centroid, canvasSizeInPx)
                                            dx = end.xMeters - start.xMeters
                                            dy = end.yMeters - start.yMeters
                                            if (gridSpacingMeters != null) {
                                                val snapped = snapTranslation(start, dx, dy, gridSpacingMeters)
                                                dx = snapped.first
                                                dy = snapped.second
                                            }
                                            latestOnMovementPreview(runCatching {
                                                startMap.translate(multiSelection.map { it.moveTarget() }.toSet(), dx, dy)
                                            }.getOrNull())
                                        } else if (!moveMulti) {
                                            marquee = firstDown.position to centroid
                                        }
                                    }
                                } else if (selection != null && active.size == 1 && allowMovement) {
                                    if (accumulatedPan.getDistance() > viewConfiguration.touchSlop) moveStarted = true
                                    if (moveStarted && allowMovement) {
                                        val start = gestureViewport.canvasToWorld(firstDown.position, canvasSizeInPx)
                                        val end = gestureViewport.canvasToWorld(centroid, canvasSizeInPx)
                                        dx = end.xMeters - start.xMeters
                                        dy = end.yMeters - start.yMeters
                                        if (gridSpacingMeters != null) {
                                            val anchor = boundaryHandle?.let { handle ->
                                                requireNotNull(startMap.boundary(selection)).handles().first { it.first == handle }.second
                                            } ?: startMap.plantings.firstOrNull {
                                                selection.kind == GardenMapObjectKind.PLANTING && it.id == selection.id
                                            }?.center ?: start
                                            val snapped = snapTranslation(anchor, dx, dy, gridSpacingMeters)
                                            dx = snapped.first
                                            dy = snapped.second
                                        }
                                        if (boundaryHandle != null) {
                                            latestOnBoundaryPreview(requireNotNull(startMap.boundary(selection)).reshapeVertices(boundaryHandle, dx, dy))
                                        }
                                        latestOnMovementPreview(runCatching {
                                            if (boundaryHandle == null) startMap.translate(selection.moveTarget(), dx, dy)
                                            else startMap.withBoundary(selection, requireNotNull(startMap.boundary(selection)).reshape(boundaryHandle, dx, dy))
                                        }.getOrNull())
                                        changed = true
                                    } else if (moveStarted) {
                                        changed = true
                                    }
                                } else {
                                    selection = null
                                    val zoom = if (active.size > 1) {
                                        active.pointerSpread(previousCentroid, previous = true).let { before ->
                                            if (before > 0f) active.pointerSpread(centroid, previous = false) / before else 1f
                                        }
                                    } else {
                                        1f
                                    }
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
                                }
                                if (changed) {
                                    latestOnManipulationChanged(true)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        if (!interrupted && moveStarted && multiMode && moveMulti && allowMovement) {
                            latestOnMultiMovementCommit(startMap, multiSelection, dx, dy)
                        } else if (!interrupted && moveStarted && multiMode && !moveMulti) {
                            marquee?.let { (a, b) ->
                                val p = gestureViewport.canvasToWorld(a, canvasSizeInPx)
                                val q = gestureViewport.canvasToWorld(b, canvasSizeInPx)
                                val bounds = GardenMapWorldBounds(
                                    minOf(p.xMeters, q.xMeters), minOf(p.yMeters, q.yMeters),
                                    maxOf(p.xMeters, q.xMeters), maxOf(p.yMeters, q.yMeters),
                                )
                                latestOnMultiSelection(startMap.selectableObjects().filter { item ->
                                    startMap.boundsForSelection(item)?.let {
                                        it.minX >= bounds.minX && it.maxX <= bounds.maxX &&
                                            it.minY >= bounds.minY && it.maxY <= bounds.maxY
                                    } == true
                                }.toSet())
                            }
                        } else if (!interrupted && moveStarted && (canopyHandle != null || groupHandle) && allowMovement && proposedCanopy != null && !invalidCanopy) {
                            latestOnCanopyCommit(startMap, proposedCanopy)
                        } else if (!interrupted && moveStarted && boundaryHandle != null && selection != null && allowMovement) {
                            latestOnBoundaryCommit(startMap, selection, boundaryHandle, dx, dy)
                        } else if (!interrupted && moveStarted && canopyHandle == null && boundaryHandle == null && !groupHandle && selection != null && allowMovement) {
                            latestOnMovementCommit(startMap, selection, dx, dy)
                        } else if (!interrupted && !changed && canopyHandle == null && boundaryHandle == null && !groupHandle) {
                            latestOnTap(firstDown.position, canvasSizeInPx)
                        }
                    } finally {
                        latestOnManipulationChanged(false)
                        latestOnMovementPreview(null)
                        latestOnCanopyInvalid(false)
                        latestOnBoundaryPreview(null)
                        marquee = null
                    }
                }
            },
    ) {
        val map = preview ?: map
        val canvasSize = Size(size.width, size.height)
        map.growingArea?.let { area ->
            val areaPath = area.toPath(viewport, canvasSize)
            drawGroundTexture(area, areaPath, viewport, canvasSize)
            drawPath(areaPath, Color(0xFF345D32), style = Stroke(width = 3f))
        }
        map.beds.forEach { bed ->
            val path = bed.polygon.toPath(viewport, canvasSize)
            drawGroundTexture(bed.polygon, path, viewport, canvasSize, soil = true)
            drawPath(path, Color(0xFF34495E), style = Stroke(width = 2f))
        }
        gridSpacingMeters?.let { spacing ->
            val pixels = spacing * viewport.pixelsPerMeter(canvasSize)
            if (pixels.isFinite() && pixels > 0) {
                val factor = kotlin.math.ceil(12.0 / pixels).coerceAtLeast(1.0)
                val visibleSpacing = spacing * factor
                val a = viewport.canvasToWorld(Offset.Zero, canvasSize)
                val b = viewport.canvasToWorld(Offset(canvasSize.width, canvasSize.height), canvasSize)
                val left = minOf(a.xMeters, b.xMeters)
                val right = maxOf(a.xMeters, b.xMeters)
                val bottom = minOf(a.yMeters, b.yMeters)
                val top = maxOf(a.yMeters, b.yMeters)
                var x = kotlin.math.ceil(left / visibleSpacing) * visibleSpacing
                var count = 0
                while (x <= right && count++ < 500) {
                    val screenX = viewport.worldToCanvas(GardenPoint(x, 0.0), canvasSize).x
                    drawLine(Color(0x66334455), Offset(screenX, 0f), Offset(screenX, canvasSize.height))
                    x += visibleSpacing
                }
                var y = kotlin.math.ceil(bottom / visibleSpacing) * visibleSpacing
                count = 0
                while (y <= top && count++ < 500) {
                    val screenY = viewport.worldToCanvas(GardenPoint(0.0, y), canvasSize).y
                    drawLine(Color(0x66334455), Offset(0f, screenY), Offset(canvasSize.width, screenY))
                    y += visibleSpacing
                }
            }
        }
        map.plantings.inGroundDepthOrder().forEach { planting ->
            drawPlantingIllustration(planting, viewport, canvasSize, density, labels.getValue(planting.id).take(3).uppercase(locale))
        }

        boundaryPreview?.let { vertices ->
            if (vertices.isNotEmpty()) {
                val path = Path().apply {
                    val first = viewport.worldToCanvas(vertices.first(), canvasSize)
                    moveTo(first.x, first.y)
                    vertices.drop(1).forEach {
                        val point = viewport.worldToCanvas(it, canvasSize)
                        lineTo(point.x, point.y)
                    }
                    close()
                }
                drawPath(path, if (invalidBoundaryPreview) Color.Red else Color(0xFF1565C0), style = Stroke(width = 5f))
            }
        }

        selectedPlantings.forEach { planting ->
            val canopy = Path().apply {
                planting.canopyCorners().map { viewport.worldToCanvas(it, canvasSize) }.forEachIndexed { index, point ->
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            }
            drawPath(canopy, Color(0x6641852D))
            drawPath(canopy, Color(0xFF245A1A), style = Stroke(width = 2f))
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
            val angle = Math.toRadians(planting.orientationDegrees + planting.guidanceOffsetDegrees)
            planting.guidance?.inRowMeters?.let {
                val dx = it / 2 * cos(angle)
                val dy = it / 2 * sin(angle)
                drawLine(Color(0xFF6826A3),
                    viewport.worldToCanvas(GardenPoint(planting.center.xMeters - dx, planting.center.yMeters - dy), canvasSize),
                    viewport.worldToCanvas(GardenPoint(planting.center.xMeters + dx, planting.center.yMeters + dy), canvasSize),
                    strokeWidth = 4f, pathEffect = dash)
            }
            planting.guidance?.betweenRowsMeters?.let {
                val dx = -it / 2 * sin(angle)
                val dy = it / 2 * cos(angle)
                drawLine(Color(0xFF6826A3),
                    viewport.worldToCanvas(GardenPoint(planting.center.xMeters - dx, planting.center.yMeters - dy), canvasSize),
                    viewport.worldToCanvas(GardenPoint(planting.center.xMeters + dx, planting.center.yMeters + dy), canvasSize),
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
        map.plantings.filter { plantingWarnings[it.id].orEmpty().isNotEmpty() }.forEach { planting ->
            val center = viewport.worldToCanvas(planting.center, canvasSize) + Offset(20f * density, -20f * density)
            drawCircle(Color.White, radius = 11f * density, center = center)
            drawCircle(Color(0xFF8A2900), radius = 11f * density, center = center, style = Stroke(width = 2f * density))
            drawContext.canvas.nativeCanvas.drawText(
                "!", center.x, center.y + 6f * density,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.BLACK
                    textSize = 19f * density
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                },
            )
        }
        highlights.forEach { selection ->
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
                        val points = it.canopyCorners().map { point -> viewport.worldToCanvas(point, canvasSize) }
                        val path = Path().apply {
                            points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
                            close()
                        }
                        drawPath(path, Color(0xFF1565C0), style = Stroke(width = 5f))
                        if (movementEnabled && !multiMode) {
                            canopyHandles(it, viewport, canvasSize, density).forEach { (kind, position) ->
                                drawLine(Color(0xFF1565C0), viewport.worldToCanvas(it.center, canvasSize), position, strokeWidth = 2f)
                                drawCircle(if (kind == CanopyHandle.ROTATION) Color(0xFF8A3DBA) else Color(0xFF1565C0), radius = 8f * density, center = position)
                            }
                        }
                    }
                }
                GardenMapObjectKind.PLANTING_GROUP -> {
                    val group = map.plantingGroups.firstOrNull { it.id == selection.id }
                    map.boundsForSelection(selection)?.let { bounds ->
                        val topLeft = viewport.worldToCanvas(GardenPoint(bounds.minX, bounds.maxY), canvasSize)
                        val bottomRight = viewport.worldToCanvas(GardenPoint(bounds.maxX, bounds.minY), canvasSize)
                        drawRect(
                            Color(0xFF1565C0), topLeft - Offset(5f, 5f),
                            Size(bottomRight.x - topLeft.x + 10f, bottomRight.y - topLeft.y + 10f),
                            style = Stroke(width = 5f),
                        )
                    }
                    if (group != null && movementEnabled && !multiMode) {
                        val origin = viewport.worldToCanvas(group.origin, canvasSize)
                        val position = groupRotationHandle(group, viewport, canvasSize, density)
                        drawLine(Color(0xFF1565C0), origin, position, strokeWidth = 2f)
                        drawCircle(Color(0xFF8A3DBA), radius = 8f * density, center = position)
                    }
                }
            }
            if (movementEnabled && !multiMode) map.boundary(selection)?.handles()?.forEach { (_, point) ->
                val center = viewport.worldToCanvas(point, canvasSize)
                drawCircle(Color.White, radius = 8f * density, center = center)
                drawCircle(Color(0xFF1565C0), radius = 8f * density, center = center, style = Stroke(width = 2f * density))
            }
        }
        val placementPoints = placementVertices.map { viewport.worldToCanvas(it, canvasSize) }
        placementPoints.zipWithNext().forEach { (start, end) -> drawLine(Color(0xFF1565C0), start, end, strokeWidth = 5f) }
        placementPoints.forEach { drawCircle(Color(0xFF1565C0), radius = 7f, center = it) }
        marquee?.let { (a, b) ->
            val topLeft = Offset(minOf(a.x, b.x), minOf(a.y, b.y))
            drawRect(Color(0x331565C0), topLeft, Size(abs(a.x - b.x), abs(a.y - b.y)))
            drawRect(Color(0xFF1565C0), topLeft, Size(abs(a.x - b.x), abs(a.y - b.y)), style = Stroke(width = 2f))
        }
    }
}

private fun DrawScope.drawGroundTexture(
    polygon: GardenPolygon,
    path: Path,
    viewport: GardenMapCanvasViewport,
    canvasSize: Size,
    soil: Boolean = false,
) {
    drawPath(path, if (soil) Color(0xFFBF8D69) else Color(0xFFB9D69F))
    val visible = listOf(
        Offset.Zero, Offset(canvasSize.width, 0f),
        Offset(0f, canvasSize.height), Offset(canvasSize.width, canvasSize.height),
    ).map { viewport.canvasToWorld(it, canvasSize) }
    val minX = maxOf(polygon.vertices.minOf { it.xMeters }, visible.minOf { it.xMeters })
    val maxX = minOf(polygon.vertices.maxOf { it.xMeters }, visible.maxOf { it.xMeters })
    val minY = maxOf(polygon.vertices.minOf { it.yMeters }, visible.minOf { it.yMeters })
    val maxY = minOf(polygon.vertices.maxOf { it.yMeters }, visible.maxOf { it.yMeters })
    if (minX > maxX || minY > maxY) return
    var tile = if (soil) 0.3 else 0.4
    val scale = viewport.pixelsPerMeter(canvasSize)
    if (!scale.isFinite() || scale <= 0f) return
    while (tile * scale < 18.0) tile *= 2.0
    val indices = listOf(minX / tile, maxX / tile, minY / tile, maxY / tile)
    if (indices.any { !it.isFinite() || abs(it) > 1e12 } ||
        indices[1] - indices[0] > 5000 || indices[3] - indices[2] > 5000
    ) return
    val firstX = kotlin.math.floor(minX / tile).toLong() - 1
    val lastX = kotlin.math.floor(maxX / tile).toLong() + 1
    val firstY = kotlin.math.floor(minY / tile).toLong() - 1
    val lastY = kotlin.math.floor(maxY / tile).toLong() + 1
    val stroke = (scale * tile * 0.035).toFloat().coerceIn(1f, 3f)
    val marks = Path()
    val offsets = if (soil) listOf(0.15 to 0.30, 0.58 to 0.72)
        else listOf(0.20 to 0.38, 0.70 to 0.72, 0.75 to 0.16)
    for (x in firstX..lastX) for (y in firstY..lastY) {
        fun point(dx: Double, dy: Double) = viewport.worldToCanvas(
            GardenPoint((x + dx) * tile, (y + dy) * tile), canvasSize,
        )
        offsets.forEach { (dx, dy) ->
            val left = if (soil) point(dx, dy) else point(dx - 0.05, dy)
            val middle = if (soil) point(dx + 0.16, dy + 0.055) else point(dx, dy + 0.12)
            val right = if (soil) point(dx + 0.32, dy) else point(dx + 0.05, dy)
            marks.moveTo(left.x, left.y)
            marks.lineTo(middle.x, middle.y)
            marks.lineTo(right.x, right.y)
        }
    }
    clipPath(path) {
        drawPath(marks, if (soil) Color(0xFFA7795B) else Color(0xFF9FC78B), style = Stroke(width = stroke))
    }
}

private enum class CanopyHandle { WIDTH, HEIGHT, ROTATION }

private fun groupRotationHandle(group: PlantingGroup, viewport: GardenMapCanvasViewport, size: Size, density: Float): Offset {
    val angle = Math.toRadians(group.orientationDegrees)
    val axis = Offset(-sin(angle).toFloat(), -cos(angle).toFloat() * GardenMapCanvasViewport.GROUND_DEPTH_SCALE)
    return viewport.worldToCanvas(group.origin, size) + axis / axis.getDistance() * (80f * density)
}

private fun canopyHandles(planting: Planting, viewport: GardenMapCanvasViewport, size: Size, density: Float): Map<CanopyHandle, Offset> {
    val center = viewport.worldToCanvas(planting.center, size)
    val angle = Math.toRadians(planting.orientationDegrees)
    val x = Offset(cos(angle).toFloat(), -sin(angle).toFloat() * GardenMapCanvasViewport.GROUND_DEPTH_SCALE)
    val y = Offset(-sin(angle).toFloat(), -cos(angle).toFloat() * GardenMapCanvasViewport.GROUND_DEPTH_SCALE)
    val width = maxOf((planting.widthMeters * viewport.pixelsPerMeter(size) / 2).toFloat() * x.getDistance(), 48f * density)
    val height = maxOf((planting.heightMeters * viewport.pixelsPerMeter(size) / 2).toFloat() * y.getDistance(), 48f * density)
    return mapOf(CanopyHandle.WIDTH to center + x / x.getDistance() * width,
        CanopyHandle.HEIGHT to center + y / y.getDistance() * height,
        CanopyHandle.ROTATION to center + y / y.getDistance() * (height + 48f * density))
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
