package io.github.wetwicky.gardeno

import android.content.Context
import android.icu.text.Collator
import android.icu.text.DateFormat
import android.icu.text.ListFormatter
import android.icu.text.NumberFormat
import android.icu.util.TimeZone
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import io.github.wetwicky.gardeno.core.Anchor
import io.github.wetwicky.gardeno.core.AppliedRule
import io.github.wetwicky.gardeno.core.CalendarLine
import io.github.wetwicky.gardeno.core.CalendarRow
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.Direction
import io.github.wetwicky.gardeno.core.FrostDate
import io.github.wetwicky.gardeno.core.FrostOrigin
import io.github.wetwicky.gardeno.core.FrostProvenance
import io.github.wetwicky.gardeno.core.IcsTextProvider
import io.github.wetwicky.gardeno.core.Offset
import io.github.wetwicky.gardeno.core.OffsetUnit
import io.github.wetwicky.gardeno.core.Place
import io.github.wetwicky.gardeno.core.PlantingMethod
import io.github.wetwicky.gardeno.core.ProvenanceText
import io.github.wetwicky.gardeno.core.RuleStatement
import io.github.wetwicky.gardeno.core.RuleStatements
import io.github.wetwicky.gardeno.core.Step
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

@Composable
fun currentLocale(): Locale =
    LocalConfiguration.current.locales[0] ?: Locale.ENGLISH

@StringRes
fun cropNameRes(id: CropId): Int = when (id.value) {
    "garlic" -> R.string.crop_name_garlic
    "eggplants" -> R.string.crop_name_eggplants
    "beets" -> R.string.crop_name_beets
    "broccoli" -> R.string.crop_name_broccoli
    "carrots" -> R.string.crop_name_carrots
    "ground-cherries" -> R.string.crop_name_ground_cherries
    "cauliflower" -> R.string.crop_name_cauliflower
    "cabbage" -> R.string.crop_name_cabbage
    "brussels-sprouts" -> R.string.crop_name_brussels_sprouts
    "pumpkins" -> R.string.crop_name_pumpkins
    "cucumbers" -> R.string.crop_name_cucumbers
    "winter-squash" -> R.string.crop_name_winter_squash
    "zucchini" -> R.string.crop_name_zucchini
    "spinach" -> R.string.crop_name_spinach
    "fava-beans" -> R.string.crop_name_fava_beans
    "strawberries" -> R.string.crop_name_strawberries
    "raspberries" -> R.string.crop_name_raspberries
    "green-beans" -> R.string.crop_name_green_beans
    "lettuce" -> R.string.crop_name_lettuce
    "corn" -> R.string.crop_name_corn
    "turnips" -> R.string.crop_name_turnips
    "onions" -> R.string.crop_name_onions
    "leeks" -> R.string.crop_name_leeks
    "peas" -> R.string.crop_name_peas
    "peppers" -> R.string.crop_name_peppers
    "potatoes" -> R.string.crop_name_potatoes
    "radish" -> R.string.crop_name_radish
    "rhubarb" -> R.string.crop_name_rhubarb
    "tomatoes" -> R.string.crop_name_tomatoes
    "cherry-tomatoes" -> R.string.crop_name_cherry_tomatoes
    else -> error("No name resource for crop id: ${id.value}")
}

@StringRes
fun cropTipRes(id: CropId): Int? = when (id.value) {
    "strawberries" -> R.string.crop_tip_strawberries
    "raspberries" -> R.string.crop_tip_raspberries
    "rhubarb" -> R.string.crop_tip_rhubarb
    else -> null
}

@StringRes
fun cropSuccessionRes(id: CropId): Int? = when (id.value) {
    "spinach" -> R.string.crop_succession_spinach
    "lettuce" -> R.string.crop_succession_lettuce
    "radish" -> R.string.crop_succession_radish
    else -> null
}

@StringRes
fun methodLabelRes(method: PlantingMethod): Int = when (method) {
    PlantingMethod.INDOOR_START_TRANSPLANT -> R.string.method_indoor_start_transplant
    PlantingMethod.INDOOR_START_TRANSPLANT_AFTER_FROST -> R.string.method_indoor_start_transplant_after_frost
    PlantingMethod.DIRECT_SOW -> R.string.method_direct_sow
    PlantingMethod.DIRECT_SOW_AFTER_FROST -> R.string.method_direct_sow_after_frost
    PlantingMethod.PERENNIAL_PLANTS -> R.string.method_perennial_plants
    PlantingMethod.PERENNIAL_CANES -> R.string.method_perennial_canes
    PlantingMethod.PERENNIAL_CROWNS -> R.string.method_perennial_crowns
    PlantingMethod.FALL_CLOVES -> R.string.method_fall_cloves
    PlantingMethod.SEED_TUBERS -> R.string.method_seed_tubers
}

@StringRes
fun stepLabelRes(step: Step): Int = when (step) {
    Step.SOW -> R.string.step_sow
    Step.INDOOR_START -> R.string.step_indoor_start
    Step.TRANSPLANT -> R.string.step_transplant
    Step.PLANT -> R.string.step_plant
}

fun sortCropsForLocale(crops: List<Crop>, context: Context, locale: Locale): List<Crop> {
    val collator = Collator.getInstance(locale)
    return crops.sortedWith { a, b ->
        collator.compare(context.getString(cropNameRes(a.id)), context.getString(cropNameRes(b.id)))
    }
}

fun sortRowsForLocale(rows: List<CalendarRow>, context: Context, locale: Locale): List<CalendarRow> {
    val collator = Collator.getInstance(locale)
    return rows.sortedWith { a, b ->
        collator.compare(context.getString(cropNameRes(a.crop.id)), context.getString(cropNameRes(b.crop.id)))
    }
}

fun formatDayMonth(date: MonthDay, locale: Locale): String =
    formatDateSkeleton(date.atYear(2024), "MMMMd", locale)

fun formatDayMonth(date: LocalDate, locale: Locale): String =
    formatDateSkeleton(date, "MMMMd", locale)

fun formatFullDate(date: LocalDate, locale: Locale): String =
    formatDateSkeleton(date, "yMMMMd", locale)

private fun formatDateSkeleton(date: LocalDate, skeleton: String, locale: Locale): String {
    val formatter = DateFormat.getInstanceForSkeleton(skeleton, locale)
    formatter.timeZone = TimeZone.GMT_ZONE
    return formatter.format(Date.from(date.atStartOfDay(ZoneOffset.UTC).toInstant()))
}

fun formatDistance(distanceKm: Double, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }.format(distanceKm)

fun formatMethodsList(methods: List<PlantingMethod>, context: Context, locale: Locale): String {
    val labels = methods.map { context.getString(methodLabelRes(it)) }
    if (labels.isEmpty()) return ""
    if (labels.size == 1) return labels[0]
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return ListFormatter.getInstance(locale, ListFormatter.Type.OR, ListFormatter.Width.WIDE).format(labels)
    }
    if (labels.size == 2) return context.getString(R.string.list_or_two, labels[0], labels[1])
    val head = labels.dropLast(1).reduce { acc, item -> context.getString(R.string.list_separator, acc, item) }
    return context.getString(R.string.list_or_end, head, labels.last())
}

fun formatPlaceLabel(place: Place, context: Context, locale: Locale): String {
    val type = place.type.lowercase(locale)
    val region = place.region
    return if (region.isNullOrBlank()) {
        context.getString(R.string.place_label_without_region, place.name, type, place.municipality)
    } else {
        context.getString(R.string.place_label_with_region, place.name, type, place.municipality, region)
    }
}

fun formatProvenance(provenance: FrostProvenance, context: Context): String = when (val text = ProvenanceText.of(provenance)) {
    is ProvenanceText.Median -> context.getString(R.string.frost_provenance_median, text.firstYear, text.lastYear)
    is ProvenanceText.Mean -> context.getString(R.string.frost_provenance_mean, text.firstYear, text.lastYear)
    is ProvenanceText.MeanNormal1991To2020 ->
        context.getString(R.string.frost_provenance_mean_normal, text.firstYear, text.lastYear)
}

fun formatSuggestedFrostDate(date: FrostDate.Suggested, context: Context, locale: Locale): String =
    context.getString(
        R.string.frost_date_with_origin,
        formatDayMonth(date.date, locale),
        formatProvenance(date.provenance, context),
    )

fun formatUsedFrostDate(date: FrostDate?, context: Context, locale: Locale): String = when (date) {
    null -> context.getString(R.string.frost_none)
    is FrostDate.Manual -> context.getString(
        R.string.frost_date_with_origin,
        formatDayMonth(date.date, locale),
        context.getString(R.string.frost_typed),
    )
    is FrostDate.FromStation -> context.getString(
        R.string.frost_origin_with_source,
        formatSuggestedFrostDate(date, context, locale),
        context.getString(R.string.frost_from_station, date.provenance.stationName),
    )
    is FrostDate.FromGrid -> context.getString(
        R.string.frost_origin_with_source,
        formatSuggestedFrostDate(date, context, locale),
        context.getString(R.string.frost_from_grid, date.provenance.resolutionKm.toInt()),
    )
}

fun formatCalendarLine(line: CalendarLine, context: Context, locale: Locale): String {
    val step = context.getString(stepLabelRes(line.step))
    val start = formatDayMonth(line.start, locale)
    return if (line.singleDay) {
        context.getString(R.string.calendar_line_day, step, start)
    } else {
        context.getString(R.string.calendar_line_window, step, start, formatDayMonth(line.endInclusive, locale))
    }
}

fun formatCalendarDescription(
    cropId: CropId,
    method: PlantingMethod,
    line: CalendarLine,
    context: Context,
    locale: Locale,
): String = context.getString(
    R.string.calendar_line_description,
    context.getString(cropNameRes(cropId)),
    context.getString(methodLabelRes(method)),
    formatCalendarLine(line, context, locale),
)

fun formatOffset(offset: Offset, context: Context): String {
    val pluralRes = when (offset.unit) {
        OffsetUnit.DAY -> R.plurals.duration_days
        OffsetUnit.WEEK -> R.plurals.duration_weeks
    }
    return context.resources.getQuantityString(pluralRes, offset.value, offset.value)
}

fun formatRuleStatements(rule: AppliedRule, context: Context, locale: Locale): List<String> =
    RuleStatements.of(rule).map { formatRuleStatement(it, context, locale) }

private fun formatRuleStatement(statement: RuleStatement, context: Context, locale: Locale): String = when (statement) {
    is RuleStatement.OnAnchorDay -> {
        val date = formatDayMonth(statement.anchorDate, locale)
        val res = if (statement.anchor == Anchor.FIRST_FROST) R.string.rule_on_first_frost else R.string.rule_on_last_frost
        context.getString(res, date)
    }
    is RuleStatement.SingleOffset -> {
        val date = formatDayMonth(statement.anchorDate, locale)
        val amount = formatOffset(statement.offset, context)
        val res = when {
            statement.anchor == Anchor.FIRST_FROST && statement.offset.direction == Direction.AFTER -> R.string.rule_single_after_first_frost
            statement.anchor == Anchor.FIRST_FROST -> R.string.rule_single_before_first_frost
            statement.offset.direction == Direction.AFTER -> R.string.rule_single_after_last_frost
            else -> R.string.rule_single_before_last_frost
        }
        context.getString(res, date, amount)
    }
    is RuleStatement.FromAnchorToOffset -> {
        val date = formatDayMonth(statement.anchorDate, locale)
        val amount = formatOffset(statement.to, context)
        val res = when {
            statement.anchor == Anchor.FIRST_FROST && statement.to.direction == Direction.AFTER -> R.string.rule_from_first_frost_to_after
            statement.anchor == Anchor.FIRST_FROST -> R.string.rule_from_first_frost_to_before
            statement.to.direction == Direction.AFTER -> R.string.rule_from_last_frost_to_after
            else -> R.string.rule_from_last_frost_to_before
        }
        context.getString(res, date, amount)
    }
    is RuleStatement.FromOffsetToAnchor -> {
        val date = formatDayMonth(statement.anchorDate, locale)
        val amount = formatOffset(statement.from, context)
        val res = when {
            statement.anchor == Anchor.FIRST_FROST && statement.from.direction == Direction.BEFORE -> R.string.rule_from_before_to_first_frost
            statement.anchor == Anchor.FIRST_FROST -> R.string.rule_from_after_to_first_frost
            statement.from.direction == Direction.BEFORE -> R.string.rule_from_before_to_last_frost
            else -> R.string.rule_from_after_to_last_frost
        }
        context.getString(res, amount, date)
    }
    is RuleStatement.SameSideRange -> {
        val date = formatDayMonth(statement.anchorDate, locale)
        val from = formatOffset(statement.from, context)
        val to = formatOffset(statement.to, context)
        val res = when {
            statement.anchor == Anchor.FIRST_FROST && statement.from.direction == Direction.BEFORE -> R.string.rule_range_before_first_frost
            statement.anchor == Anchor.FIRST_FROST -> R.string.rule_range_after_first_frost
            statement.from.direction == Direction.BEFORE -> R.string.rule_range_before_last_frost
            else -> R.string.rule_range_after_last_frost
        }
        context.getString(res, from, to, date)
    }
    is RuleStatement.CrossAnchorRange -> {
        val date = formatDayMonth(statement.anchorDate, locale)
        val from = formatOffset(statement.from, context)
        val to = formatOffset(statement.to, context)
        val res = if (statement.anchor == Anchor.FIRST_FROST) {
            R.string.rule_range_across_first_frost
        } else {
            R.string.rule_range_across_last_frost
        }
        context.getString(res, from, to, date)
    }
    is RuleStatement.BeforeTransplant -> {
        val amount = formatOffset(statement.offset, context)
        val date = formatDayMonth(statement.transplantStart, locale)
        val res = if (statement.transplantIsWindow) {
            R.string.rule_before_transplant_window
        } else {
            R.string.rule_before_transplant_day
        }
        context.getString(res, amount, date)
    }
    is RuleStatement.TransplantRule -> {
        val inner = formatRuleStatement(statement.statement, context, locale)
            .replaceFirstChar { it.lowercase(locale) }
        context.getString(R.string.rule_transplant_prefix, inner)
    }
}

fun formatFrostOrigin(rule: AppliedRule, context: Context, locale: Locale): String {
    val origin = FrostOrigin.of(rule)
    val labelRes = if (origin.anchor == Anchor.FIRST_FROST) R.string.frost_first else R.string.frost_last
    return context.getString(labelRes, formatUsedFrostDate(origin.source, context, locale))
}

fun formatSourceRow(sourceRow: String, context: Context): String =
    if (sourceRow.isBlank()) {
        context.getString(R.string.explanation_source_missing)
    } else {
        context.getString(R.string.explanation_source_row, sourceRow)
    }

/** Resolves localized ICS event text from the active Android context resources. */
class AndroidIcsTextProvider(private val context: Context) : IcsTextProvider {
    override fun summary(crop: CropId, step: Step): String =
        context.getString(
            R.string.ics_summary,
            context.getString(cropNameRes(crop)),
            context.getString(stepLabelRes(step)),
        )

    override fun description(method: PlantingMethod): String =
        context.getString(methodLabelRes(method))

    override val languageTag: String
        get() {
            val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
            return locale.language.ifBlank { "en" }
        }
}
