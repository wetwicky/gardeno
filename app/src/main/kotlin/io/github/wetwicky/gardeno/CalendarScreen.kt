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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.CalendarText
import io.github.wetwicky.gardeno.core.CropDates

/**
 * US-APP-04: each selected crop, in catalog order, with one line per dated window. Each line's content description
 * reads the crop, the method and the day. The season timeline of ADR 0008 replaces this list in US-APP-09.
 */
@Composable
fun CalendarScreen(calendar: List<CropDates>?, hasCrops: Boolean, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier.testTag("screen:calendrier")) {
        when {
            !hasCrops -> item { Hint(stringResource(R.string.calendar_no_crop), "calendar:no-crop") }
            calendar == null -> item { Hint(stringResource(R.string.calendar_no_frost_dates), "calendar:no-frost-dates") }
            else -> items(calendar, key = { it.crop.id.value }) { CropDatesCard(it) }
        }
    }
}

@Composable
private fun CropDatesCard(dates: CropDates) {
    val id = dates.crop.id.value
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("dates:$id")) {
        Text(text = dates.crop.name, style = MaterialTheme.typography.titleMedium)
        Text(text = dates.crop.methodsLabel, style = MaterialTheme.typography.bodySmall)
        dates.events.forEach { event ->
            val description = CalendarText.describe(dates.crop, event)
            Text(
                text = CalendarText.line(event),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .testTag("date:$id:${event.step.name.lowercase().replace('_', '-')}")
                    .semantics { contentDescription = description },
            )
        }
        if (dates.events.isEmpty()) {
            Text(stringResource(R.string.calendar_no_rules), modifier = Modifier.testTag("date:$id:none"))
        }
        dates.crop.tip?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("tip:$id")) }
    }
}

@Composable
private fun Hint(text: String, tag: String) {
    Text(text, modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(tag))
}
