package io.github.wetwicky.gardeno.core

import java.time.LocalDate
import java.time.MonthDay
import kotlin.math.abs

/** US-APP-28: why one calendar line has its dates. Built from the tapped bar's event and the rule that produced it. */
data class DateExplanation(
    val barId: String,
    val cropName: String,
    val methodLabel: String,
    /** [CalendarText.line] of the bar's event, so the sheet shows the same dates as the calendar line. */
    val datesInWords: String,
    val rule: AppliedRule,
    val fouineRow: String,
)

/** The rule as applied, with its anchor placed in the displayed season. */
sealed interface AppliedRule {
    /** Counted from the gardener's last or first frost. A single day has [fromDays] == [toDays]. */
    data class FromFrost(
        val anchor: Anchor,
        val anchorDate: LocalDate,
        val anchorOrigin: FrostDate,
        val fromDays: Int,
        val toDays: Int,
    ) : AppliedRule {
        init {
            require(anchor != Anchor.TRANSPLANT) { "a frost rule is counted from a frost date" }
        }
    }

    /** Indoor start counted back from this crop's transplant ([Anchor.TRANSPLANT]). */
    data class BeforeTransplant(
        val offsetDays: Int,
        val transplantStart: LocalDate,
        /** True when the transplant itself spans several days (onions, leeks). */
        val transplantIsWindow: Boolean,
        val transplantRule: FromFrost,
    ) : AppliedRule
}

object DateExplanations {
    /** The rule of [bar]: the window of its crop with the same method and step, unique for every crop of the catalog. */
    fun explain(row: CalendarRow, bar: Bar, season: Int, lastFrost: FrostDate, firstFrost: FrostDate): DateExplanation {
        val crop = row.crop
        val rule = crop.windows.single { it.method == bar.event.method && it.step == bar.event.step }
        return DateExplanation(
            barId = bar.id,
            cropName = crop.name,
            methodLabel = bar.event.method.label,
            datesInWords = CalendarText.line(bar.event),
            rule = appliedRule(crop, rule, season, lastFrost, firstFrost),
            fouineRow = crop.fouineRow,
        )
    }

    private fun appliedRule(crop: Crop, rule: WindowRule, season: Int, lastFrost: FrostDate, firstFrost: FrostDate): AppliedRule {
        if (rule.anchor != Anchor.TRANSPLANT) return fromFrost(rule, season, lastFrost, firstFrost)
        val transplant = checkNotNull(crop.transplantRule()) { "${crop.id.value}: indoor start without a transplant" }
        return AppliedRule.BeforeTransplant(
            offsetDays = rule.fromDays,
            transplantStart = anchorDate(transplant, season, lastFrost, firstFrost).plusDays(transplant.fromDays.toLong()),
            transplantIsWindow = transplant.fromDays != transplant.toDays,
            transplantRule = fromFrost(transplant, season, lastFrost, firstFrost),
        )
    }

    private fun fromFrost(rule: WindowRule, season: Int, lastFrost: FrostDate, firstFrost: FrostDate) = AppliedRule.FromFrost(
        anchor = rule.anchor,
        anchorDate = anchorDate(rule, season, lastFrost, firstFrost),
        anchorOrigin = if (rule.anchor == Anchor.FIRST_FROST) firstFrost else lastFrost,
        fromDays = rule.fromDays,
        toDays = rule.toDays,
    )

    private fun anchorDate(rule: WindowRule, season: Int, lastFrost: FrostDate, firstFrost: FrostDate): LocalDate =
        (if (rule.anchor == Anchor.FIRST_FROST) firstFrost else lastFrost).date.atYear(season)
}

/** The crop's transplant that indoor starts are counted from: its first transplant window anchored on a frost date. */
internal fun Crop.transplantRule(): WindowRule? =
    windows.firstOrNull { it.step == Step.TRANSPLANT && it.anchor != Anchor.TRANSPLANT }

/** French words of an explanation (Archie design §3.4, §3.6, §4.4; PO answers F1–F3). */
object ExplanationText {
    private const val FOUINE_REPORT = "Rapport de recherche de Fouine, 22 novembre 2026, section 3"

    /** F3: one static note under the Fouine row citation. */
    const val SOURCE_NOTE = "Repères généraux pour le Québec (confiance moyenne) : ajustez selon votre microclimat."

    fun rule(rule: AppliedRule): List<String> = when (rule) {
        is AppliedRule.FromFrost -> listOf(fromFrost(rule))
        is AppliedRule.BeforeTransplant -> listOf(
            "${amount(rule.offsetDays)} avant " + if (rule.transplantIsWindow) {
                "le début du repiquage, le ${dayMonth(rule.transplantStart)}"
            } else {
                "le repiquage du ${dayMonth(rule.transplantStart)}"
            },
            "Repiquage : ${fromFrost(rule.transplantRule).replaceFirstChar { it.lowercase() }}",
        )
    }

    /** Where the frost date used by the rule comes from, in the words of Dates de gel. */
    fun frostOrigin(rule: AppliedRule): String {
        val frost = when (rule) {
            is AppliedRule.FromFrost -> rule
            is AppliedRule.BeforeTransplant -> rule.transplantRule
        }
        val name = if (frost.anchor == Anchor.FIRST_FROST) "Premier gel" else "Dernier gel"
        val origin = when (val date = frost.anchorOrigin) {
            is FrostDate.Manual -> "date entrée"
            is FrostDate.FromStation -> "${ProvenanceLabel.of(date.provenance)}, station ${date.provenance.stationName}"
            is FrostDate.FromGrid -> "${ProvenanceLabel.of(date.provenance)}, grille AAFC ${date.provenance.resolutionKm.toInt()} km"
        }
        return "$name : ${FrenchDate.format(frost.anchorOrigin.date)} — $origin"
    }

    fun source(fouineRow: String): String =
        if (fouineRow.isBlank()) "Source non indiquée." else "$FOUINE_REPORT, ligne « $fouineRow »."

    private fun fromFrost(rule: AppliedRule.FromFrost): String {
        val anchor = if (rule.anchor == Anchor.FIRST_FROST) "premier gel" else "dernier gel"
        val date = dayMonth(rule.anchorDate)
        val from = rule.fromDays
        val to = rule.toDays
        if (from == to) {
            if (from == 0) return "Le jour du $anchor, $date"
            val sign = if (from > 0) "+" else "−"
            return "${anchor.replaceFirstChar { it.uppercase() }} $date $sign ${amount(from)}"
        }
        return when {
            from == 0 -> "Du $anchor, $date, à ${amount(to)} ${direction(to)}"
            to == 0 -> "De ${amount(from)} ${direction(from)} le $anchor, $date, au $anchor"
            direction(from) == direction(to) -> "De ${amount(from)} à ${amount(to)} ${direction(from)} le $anchor, $date"
            else -> "De ${amount(from)} ${direction(from)} à ${amount(to)} ${direction(to)} le $anchor, $date"
        }
    }

    private fun direction(days: Int) = if (days < 0) "avant" else "après"

    private fun amount(days: Int): String {
        val n = abs(days)
        if (n % 7 != 0) return if (n == 1) "1 jour" else "$n jours"
        val weeks = n / 7
        return if (weeks == 1) "1 semaine" else "$weeks semaines"
    }

    private fun dayMonth(date: LocalDate) = FrenchDate.format(MonthDay.from(date))
}
