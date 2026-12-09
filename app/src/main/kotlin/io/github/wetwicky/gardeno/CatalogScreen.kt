package io.github.wetwicky.gardeno

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.Crop

/** US-APP-01: every crop of the catalog, with its planting method(s). */
@Composable
fun CatalogScreen(crops: List<Crop>, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier.testTag("catalog")) {
        items(crops, key = { it.id.value }) { crop ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("crop-${crop.id.value}")
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(text = crop.name, style = MaterialTheme.typography.titleMedium)
                crop.methods.forEach { method ->
                    Text(text = method.label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
