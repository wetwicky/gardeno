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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropId

/** Lists every crop in the catalog sorted for the active locale, with its planting methods and a selection checkbox. */
@Composable
fun CatalogScreen(
    crops: List<Crop>,
    selectedCropIds: Set<CropId>,
    onCropToggled: (CropId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val sortedCrops = remember(crops, locale) { sortCropsForLocale(crops, context, locale) }

    LazyColumn(modifier = modifier.testTag("screen:catalog")) {
        items(sortedCrops, key = { it.id.value }) { crop ->
            val selected = crop.id in selectedCropIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crop:${crop.id.value}")
                    .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onCropToggled(crop.id) })
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = selected, onCheckedChange = null)
                Column(modifier = Modifier.padding(start = 16.dp)) {
                    Text(text = stringResource(cropNameRes(crop.id)), style = MaterialTheme.typography.titleMedium)
                    Text(text = formatMethodsList(crop.methods, context, locale), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
