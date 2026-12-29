package io.github.wetwicky.gardeno

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class MapAppearance { COZY }

class AppPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("app-settings", Context.MODE_PRIVATE)

    fun mapAppearance(): MapAppearance =
        MapAppearance.entries.find { it.name == preferences.getString("map-appearance", null) } ?: MapAppearance.COZY

    fun setMapAppearance(appearance: MapAppearance) {
        preferences.edit().putString("map-appearance", appearance.name).apply()
    }
}

@Composable
fun AppearanceSettings(appearance: MapAppearance, onAppearanceSelected: (MapAppearance) -> Unit) {
    val cozyDescription = stringResource(R.string.settings_appearance_cozy_description)
    Column(Modifier.fillMaxWidth().padding(16.dp).testTag("screen:settings")) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.settings_map_appearance), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .selectable(
                        selected = appearance == MapAppearance.COZY,
                        onClick = { onAppearanceSelected(MapAppearance.COZY) },
                        role = Role.RadioButton,
                    )
                    .semantics { contentDescription = cozyDescription }
                    .testTag("appearance:cozy")
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = appearance == MapAppearance.COZY, onClick = null)
                Text(stringResource(R.string.settings_appearance_cozy), Modifier.padding(start = 12.dp))
            }
        }
    }
}
