package io.github.wetwicky.gardeno

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import io.github.wetwicky.gardeno.core.StartDestination

class MainActivity : ComponentActivity() {
    private val viewModel: GardenViewModel by viewModels {
        viewModelFactory {
            initializer {
                val container = (application as GardenApp).container
                GardenViewModel(container.gardenService, container.locationProvider, container.clock, container.gardenMapsService)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refreshSeason()
    }

    override fun onStop() {
        viewModel.flush()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                // ADR 0010: a cold start lands on StartDestination; a restored session keeps its saved stack.
                val backStack = rememberNavBackStack(TopLevel.keyOf(StartDestination.of(viewModel.gardenState)))
                val state by viewModel.state.collectAsState()
                val preferences = remember { AppPreferences(applicationContext) }
                var mapAppearance by remember { mutableStateOf(preferences.mapAppearance()) }
                val immersiveMaps = backStack.last() == GardenMaps
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (!immersiveMaps) BottomBar(current = backStack.last(), onSelect = { TopLevel.select(backStack, it) })
                    },
                ) { padding ->
                    Column(modifier = Modifier.padding(padding)) {
                        if (!immersiveMaps) {
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("application:header"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                                Row {
                                    TextButton(
                                        onClick = { if (backStack.last() != Settings) backStack.add(Settings) },
                                        modifier = Modifier.testTag("action:settings"),
                                    ) { Text(stringResource(R.string.settings_open)) }
                                    TextButton(
                                        onClick = { if (backStack.last() != About) backStack.add(About) },
                                        modifier = Modifier.testTag("action:about"),
                                    ) { Text(stringResource(R.string.about_open)) }
                                }
                            }
                            if (state.gardenWasReset) {
                                Text(text = stringResource(R.string.garden_reset), modifier = Modifier.testTag("message:garden-reset"))
                            }
                        }
                        NavDisplay(
                            backStack = backStack,
                            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() else finish() },
                            entryProvider = entryProvider {
                                entry<Catalog> {
                                    CatalogScreen(
                                        crops = state.crops,
                                        selectedCropIds = state.selectedCropIds,
                                        onCropToggled = viewModel::onCropToggled,
                                    )
                                }
                                entry<About> { AboutScreen(sources = (application as GardenApp).container.sourceDates) }
                                entry<Settings> {
                                    AppearanceSettings(mapAppearance) {
                                        preferences.setMapAppearance(it)
                                        mapAppearance = it
                                    }
                                }
                                entry<FrostDates> { FrostDatesRoute(state, viewModel) }
                                entry<Calendar> {
                                    LaunchedEffect(Unit) { viewModel.refreshSeason() }
                                    CalendarRoute(state, viewModel)
                                }
                                entry<GardenMaps> {
                                    when (mapAppearance) {
                                    MapAppearance.COZY ->
                                    GardenMapsScreen(
                                        maps = state.gardenMaps,
                                        selectedMapId = state.selectedGardenMapId,
                                        viewportSession = viewModel.gardenMapViewports,
                                        canUndoMapEdit = state.canUndoGardenMapEdit,
                                        canRedoMapEdit = state.canRedoGardenMapEdit,
                                        redoableMapCopies = state.redoableGardenMapCopies,
                                        onCreateMap = viewModel::onGardenMapCreated,
                                        onDuplicateMap = viewModel::onGardenMapDuplicated,
                                        onRenameMap = viewModel::onGardenMapRenamed,
                                        onSelectMap = viewModel::onGardenMapSelected,
                                        onApplyMapEdit = viewModel::onGardenMapEdit,
                                        onValidateMapEdit = viewModel::isGardenMapEditValid,
                                        onApplyGroupEdit = viewModel::onGardenMapGroupEdit,
                                        onGroupMemberEdit = viewModel::onGroupMemberEdit,
                                        onGroupReset = viewModel::onGroupReset,
                                        onUndoMapEdit = viewModel::onGardenMapUndo,
                                        onRedoMapEdit = viewModel::onGardenMapRedo,
                                        onUnitsChanged = viewModel::onGardenMapUnitsChanged,
                                        onGrowingAreaChanged = viewModel::onGrowingAreaChanged,
                                        onBedAdded = viewModel::onGardenBedAdded,
                                        onBedChanged = viewModel::onGardenBedChanged,
                                        onPlantingAdded = viewModel::onPlantingAdded,
                                        onPlantingChanged = viewModel::onPlantingChanged,
                                        onGuidanceChanged = viewModel::onPlantingGuidanceChanged,
                                        onGroupAdded = viewModel::onPlantingGroupAdded,
                                        onGroupChanged = viewModel::onPlantingGroupChanged,
                                        onGroupGuidanceChanged = viewModel::onPlantingGroupGuidanceChanged,
                                        onReturn = { TopLevel.select(backStack, backStack.first()) },
                                    )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarRoute(state: GardenUiState, viewModel: GardenViewModel) {
    val context = LocalContext.current
    var pendingExport by rememberSaveable { mutableStateOf<String?>(null) }
    var exportFailed by rememberSaveable { mutableStateOf(false) }
    val saveCalendar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        val content = pendingExport
        pendingExport = null
        if (uri != null && content != null) {
            exportFailed = runCatching {
                checkNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(content.toByteArray(Charsets.UTF_8)) }
            }.isFailure
        }
    }
    CalendarScreen(
        calendar = state.calendar,
        previewingNextSeason = state.previewingNextSeason,
        onNextSeason = viewModel::onNextSeason,
        onCurrentSeason = viewModel::onCurrentSeason,
        onExport = {
            val content = viewModel.exportCalendar(AndroidIcsTextProvider(context))
            if (content != null) {
                pendingExport = content
                exportFailed = false
                saveCalendar.launch("gardeno-${state.calendar.season}.ics")
            }
        },
        exportFailed = exportFailed,
        lastFrost = state.lastFrost,
        firstFrost = state.firstFrost,
    )
}

@Composable
private fun BottomBar(current: NavKey, onSelect: (NavKey) -> Unit) {
    NavigationBar {
        TopLevel.tabs.forEach { tab ->
            val (tag, label) = when (tab) {
                Catalog -> "tab:catalog" to R.string.tab_catalog
                FrostDates -> "tab:frost-dates" to R.string.tab_frost_dates
                GardenMaps -> "tab:garden-maps" to R.string.tab_garden_maps
                else -> "tab:calendar" to R.string.tab_calendar
            }
            NavigationBarItem(
                selected = current == tab,
                onClick = { onSelect(tab) },
                icon = {},
                label = { Text(stringResource(label)) },
                modifier = Modifier.testTag(tag),
            )
        }
    }
}

/** Asks for coarse location only when the gardener taps Use my location (ADR 0003). */
@Composable
private fun FrostDatesRoute(state: GardenUiState, viewModel: GardenViewModel) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.onUseMyLocation() else viewModel.onLocationUnavailable()
    }
    FrostDatesScreen(
        state = state,
        onUseMyLocation = {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (granted) viewModel.onUseMyLocation() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        },
        onPlaceQuery = viewModel::onPlaceQuery,
        onPlaceChosen = viewModel::onPlaceChosen,
        onAcceptSuggestion = viewModel::onAcceptSuggestion,
        onAcceptStationAlternative = viewModel::onAcceptStationAlternative,
        onTypedDates = viewModel::onTypedDates,
    )
}
