package io.github.wetwicky.gardeno

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.CalendarRow
import io.github.wetwicky.gardeno.core.CalendarText
import io.github.wetwicky.gardeno.core.SeasonCalendar
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** One day of the season axis; about 300 days fit in three phone widths (ADR 0008). */
internal val DayWidth = 6.dp

/**
 * US-APP-09: the season timeline (ADR 0008). Each selected crop, in catalog order, has one line per window: its French
 * words, then one bar from its first to its last day on the shared, horizontally scrolled day axis.
 */
@Composable
fun CalendarScreen(
    calendar: SeasonCalendar,
    modifier: Modifier = Modifier,
    previewingNextSeason: Boolean = false,
    onNextSeason: (() -> Unit)? = null,
    onCurrentSeason: (() -> Unit)? = null,
    onExport: (() -> Unit)? = null,
    exportFailed: Boolean = false,
) {
    val axis = rememberScrollState()
    LazyColumn(modifier = modifier.testTag("screen:calendrier")) {
        item {
            Text(
                stringResource(R.string.calendar_season, calendar.season),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp).testTag("calendar:season"),
            )
        }
        if (onNextSeason != null && onCurrentSeason != null) {
            item {
                Row(modifier = Modifier.padding(horizontal = 8.dp)) {
                    if (previewingNextSeason) {
                        TextButton(onClick = onCurrentSeason, modifier = Modifier.testTag("action:current-season")) {
                            Text(stringResource(R.string.calendar_current_season))
                        }
                    } else {
                        TextButton(onClick = onNextSeason, modifier = Modifier.testTag("action:next-season")) {
                            Text(stringResource(R.string.calendar_next_season))
                        }
                    }
                }
            }
        }
        when (calendar) {
            is SeasonCalendar.NoCrop -> item { Hint(stringResource(R.string.calendar_no_crop), "calendar:no-crop") }
            is SeasonCalendar.NoFrostDates -> item { Hint(stringResource(R.string.calendar_no_frost_dates), "calendar:no-frost-dates") }
            is SeasonCalendar.Timeline -> {
                item { MonthAxis(calendar, axis) }
                items(calendar.rows, key = { it.crop.id.value }) { CropRow(it, calendar.days, axis) }
            }
        }
        if (onExport != null) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(stringResource(R.string.calendar_export_help), modifier = Modifier.testTag("calendar:export-help"))
                    TextButton(
                        onClick = onExport,
                        enabled = calendar is SeasonCalendar.Timeline && calendar.rows.any { it.bars.isNotEmpty() },
                        modifier = Modifier.testTag("action:export-calendar"),
                    ) { Text(stringResource(R.string.calendar_export)) }
                    if (exportFailed) Text(stringResource(R.string.calendar_export_error), modifier = Modifier.testTag("calendar:export-error"))
                }
            }
        }
    }
}

@Composable
private fun MonthAxis(timeline: SeasonCalendar.Timeline, axis: ScrollState) {
    Box(modifier = Modifier.padding(horizontal = 16.dp).horizontalScroll(axis).width(DayWidth * timeline.days)) {
        generateSequence(timeline.firstDay) { it.plusMonths(1) }.takeWhile { it <= timeline.lastDay }.forEach { month ->
            Text(
                month.month.getDisplayName(TextStyle.SHORT, Locale.CANADA_FRENCH),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.offset(x = DayWidth * ChronoUnit.DAYS.between(timeline.firstDay, month).toInt()),
            )
        }
    }
}

@Composable
private fun CropRow(row: CalendarRow, days: Int, axis: ScrollState) {
    val id = row.crop.id.value
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("row:$id")) {
        Text(text = row.crop.name, style = MaterialTheme.typography.titleMedium)
        Text(text = row.crop.methodsLabel, style = MaterialTheme.typography.bodySmall)
        row.bars.forEach { bar ->
            val description = CalendarText.describe(row.crop, bar.event)
            Text(text = CalendarText.line(bar.event), style = MaterialTheme.typography.bodyMedium)
            Box(modifier = Modifier.horizontalScroll(axis).width(DayWidth * days).height(12.dp)) {
                Box(
                    modifier = Modifier
                        .offset(x = DayWidth * bar.startIndex)
                        .width(DayWidth * bar.lengthDays)
                        .height(12.dp)
                        .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                        .testTag("bar:${bar.id}")
                        .semantics { contentDescription = description },
                )
            }
        }
        if (row.bars.isEmpty()) {
            Text(stringResource(R.string.calendar_no_rules), modifier = Modifier.testTag("row:$id:none"))
        }
        row.crop.successionAdvice?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("succession:$id")) }
        row.crop.tip?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("tip:$id")) }
    }
}

@Composable
private fun Hint(text: String, tag: String) {
    Text(text, modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(tag))
}
