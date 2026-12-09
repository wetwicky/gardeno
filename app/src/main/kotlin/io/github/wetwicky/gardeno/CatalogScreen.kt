package io.github.wetwicky.gardeno

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropId

/** US-APP-01: every crop of the catalog, with its planting method(s). US-APP-02: a checkbox selects it for the garden. */
@Composable
fun CatalogScreen(
    crops: List<Crop>,
    selectedCropIds: Set<CropId>,
    onCropToggled: (CropId) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.testTag("catalog")) {
        items(crops, key = { it.id.value }) { crop ->
            val selected = crop.id in selectedCropIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crop-${crop.id.value}")
                    .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onCropToggled(crop.id) })
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = selected, onCheckedChange = null)
                Column(modifier = Modifier.padding(start = 16.dp)) {
                    Text(text = crop.name, style = MaterialTheme.typography.titleMedium)
                    crop.methods.forEach { method ->
                        Text(text = method.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
