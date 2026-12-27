package io.github.wetwicky.gardeno

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.GardenMap
import io.github.wetwicky.gardeno.core.GardenMapUnits
import java.util.UUID

@Composable
fun GardenMapsScreen(
    maps: List<GardenMap>,
    selectedMapId: UUID?,
    onCreateMap: (String) -> Unit,
    onSelectMap: (UUID) -> Unit,
    onUnitsChanged: (GardenMapUnits) -> Unit,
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
                        Text(
                            stringResource(
                                if (units == GardenMapUnits.METRIC) R.string.garden_map_metric else R.string.garden_map_imperial,
                            ),
                        )
                    }
                }
            }
        }
    }
}
