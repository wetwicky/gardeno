package io.github.wetwicky.gardeno

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.wetwicky.gardeno.core.Bar
import io.github.wetwicky.gardeno.core.CalendarLines
import io.github.wetwicky.gardeno.core.CalendarRow
import io.github.wetwicky.gardeno.core.DateExplanation
import io.github.wetwicky.gardeno.core.DateExplanations
import io.github.wetwicky.gardeno.core.FrostDate
import io.github.wetwicky.gardeno.core.SeasonCalendar
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import kotlin.math.floor

/** One day of the season axis; about 300 days fit in three phone widths (ADR 0008). */
internal val DayWidth = 6.dp

/**
 * Season timeline (ADR 0008). Each selected crop, sorted for the active locale, has one line per window: its localized
 * text, then one bar from its first to its last day on the shared, horizontally scrolled day axis.
 * Tapping a line opens a bottom sheet explaining how its dates were calculated.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    calendar: SeasonCalendar,
    modifier: Modifier = Modifier,
    previewingNextSeason: Boolean = false,
    onNextSeason: (() -> Unit)? = null,
    onCurrentSeason: (() -> Unit)? = null,
    onExport: (() -> Unit)? = null,
    exportFailed: Boolean = false,
    lastFrost: FrostDate? = null,
    firstFrost: FrostDate? = null,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val axis = rememberScrollState()
    var openBarId by rememberSaveable { mutableStateOf<String?>(null) }
    val explanation = openBarId?.let { id ->
        if (calendar is SeasonCalendar.Timeline && lastFrost != null && firstFrost != null) {
            calendar.rows.firstNotNullOfOrNull { row ->
                row.bars.firstOrNull { it.id == id }?.let { DateExplanations.explain(row, it, calendar.season, lastFrost, firstFrost) }
            }
        } else {
            null
        }
    }
    // A saved open line that no longer exists (crop deselected, frost dates cleared) shows no sheet.
    LaunchedEffect(openBarId, explanation == null) {
        if (openBarId != null && explanation == null) openBarId = null
    }

    LazyColumn(modifier = modifier.testTag("screen:calendar")) {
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
                val sortedRows = sortRowsForLocale(calendar.rows, context, locale)
                item { CalendarMonthNavigator(calendar, axis) }
                item { MonthAxis(calendar, axis) }
                items(sortedRows, key = { it.crop.id.value }) { CropRow(it, calendar.days, axis) { bar -> openBarId = bar.id } }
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

    if (explanation != null) {
        // The sheet lives in its own window; back sent to the activity must still close it, not leave the Calendar.
        BackHandler { openBarId = null }
        ModalBottomSheet(onDismissRequest = { openBarId = null }) {
            ExplanationSheet(explanation) { openBarId = null }
        }
    }
}

@Composable
private fun CalendarMonthNavigator(timeline: SeasonCalendar.Timeline, axis: ScrollState) {
    val locale = currentLocale()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val dayWidthPx = with(density) { DayWidth.toPx() }
    val firstMonth = YearMonth.from(timeline.firstDay)
    val lastMonth = YearMonth.from(timeline.lastDay)
    var month by remember(timeline.firstDay, timeline.lastDay) { mutableStateOf(firstMonth) }
    LaunchedEffect(axis.value, axis.maxValue, timeline.firstDay, timeline.lastDay) {
        if (axis.maxValue > 0 && axis.value == axis.maxValue) {
            month = lastMonth
        } else {
            val dayIndex = floor(axis.value / dayWidthPx).toInt().coerceIn(0, timeline.days - 1)
            month = YearMonth.from(timeline.firstDay.plusDays(dayIndex.toLong()))
        }
    }
    val scope = rememberCoroutineScope()
    val previousMonthLabel = stringResource(R.string.calendar_previous_month)
    val nextMonthLabel = stringResource(R.string.calendar_next_month)

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("calendar:month-navigation"),
    ) {
        TextButton(
            onClick = {
                val destination = month.minusMonths(1)
                month = destination
                val days = ChronoUnit.DAYS.between(timeline.firstDay, destination.atDay(1)).toInt()
                scope.launch { axis.animateScrollTo(with(density) { (DayWidth * days).roundToPx() }.coerceAtMost(axis.maxValue)) }
            },
            enabled = month > firstMonth,
            modifier = Modifier.testTag("action:previous-month").semantics { contentDescription = previousMonthLabel },
        ) {
            Text(
                if (isRtl) "›" else "‹",
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
        Text(
            stringResource(R.string.calendar_month_year, month.month.getDisplayName(TextStyle.FULL, locale), month.year),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("calendar:month"),
        )
        TextButton(
            onClick = {
                val destination = month.plusMonths(1)
                month = destination
                val days = ChronoUnit.DAYS.between(timeline.firstDay, destination.atDay(1)).toInt()
                scope.launch { axis.animateScrollTo(with(density) { (DayWidth * days).roundToPx() }.coerceAtMost(axis.maxValue)) }
            },
            enabled = month < lastMonth,
            modifier = Modifier.testTag("action:next-month").semantics { contentDescription = nextMonthLabel },
        ) {
            Text(
                if (isRtl) "‹" else "›",
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
    }
}

@Composable
private fun ExplanationSheet(explanation: DateExplanation, onClose: () -> Unit) {
    val context = LocalContext.current
    val locale = currentLocale()
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp),
    ) {
        Text(
            stringResource(cropNameRes(explanation.crop)),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("explain:crop"),
        )
        Text(stringResource(methodLabelRes(explanation.method)), style = MaterialTheme.typography.bodySmall)
        SectionTitle(stringResource(R.string.explanation_dates))
        Text(formatCalendarLine(explanation.line, context, locale), modifier = Modifier.testTag("explain:dates"))
        SectionTitle(stringResource(R.string.explanation_rule))
        Text(formatRuleStatements(explanation.rule, context, locale).joinToString("\n"), modifier = Modifier.testTag("explain:rule"))
        Text(formatFrostOrigin(explanation.rule, context, locale), modifier = Modifier.padding(top = 4.dp).testTag("explain:frost"))
        SectionTitle(stringResource(R.string.explanation_source))
        Text(formatSourceRow(explanation.sourceRow, context), modifier = Modifier.testTag("explain:source"))
        Text(
            stringResource(R.string.explanation_source_note),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp).testTag("explain:source-note"),
        )
        TextButton(onClick = onClose, modifier = Modifier.padding(top = 8.dp).testTag("action:close-explanation")) {
            Text(stringResource(R.string.explanation_close))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}

@Composable
private fun MonthAxis(timeline: SeasonCalendar.Timeline, axis: ScrollState) {
    val locale = currentLocale()
    Box(modifier = Modifier.padding(horizontal = 16.dp).horizontalScroll(axis).width(DayWidth * timeline.days)) {
        generateSequence(timeline.firstDay) { it.plusMonths(1) }.takeWhile { it <= timeline.lastDay }.forEach { month ->
            Text(
                month.month.getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.offset(x = DayWidth * ChronoUnit.DAYS.between(timeline.firstDay, month).toInt()),
            )
        }
    }
}

@Composable
private fun CropRow(row: CalendarRow, days: Int, axis: ScrollState, onLineClick: (Bar) -> Unit) {
    val context = LocalContext.current
    val locale = currentLocale()
    val id = row.crop.id.value
    val clickLabel = stringResource(R.string.explanation_open)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("row:$id")) {
        Text(text = stringResource(cropNameRes(row.crop.id)), style = MaterialTheme.typography.titleMedium)
        Text(text = formatMethodsList(row.crop.methods, context, locale), style = MaterialTheme.typography.bodySmall)
        row.bars.forEach { bar ->
            val line = CalendarLines.of(bar.event)
            val description = formatCalendarDescription(row.crop.id, bar.event.method, line, context, locale)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClickLabel = clickLabel, role = Role.Button) { onLineClick(bar) }
                    .testTag("line:${bar.id}"),
            ) {
                Text(
                    text = formatCalendarLine(line, context, locale),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { hideFromAccessibility() },
                )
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
        }
        if (row.bars.isEmpty()) {
            Text(stringResource(R.string.calendar_no_rules), modifier = Modifier.testTag("row:$id:none"))
        }
        if (row.crop.hasSuccessionAdvice) {
            cropSuccessionRes(row.crop.id)?.let { resId ->
                Text(stringResource(resId), style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("succession:$id"))
            }
        }
        if (row.crop.hasTip) {
            cropTipRes(row.crop.id)?.let { resId ->
                Text(stringResource(resId), style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("tip:$id"))
            }
        }
    }
}

@Composable
private fun Hint(text: String, tag: String) {
    Text(text, modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(tag))
}
