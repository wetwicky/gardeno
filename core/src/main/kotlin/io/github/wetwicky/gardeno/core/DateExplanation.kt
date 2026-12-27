package io.github.wetwicky.gardeno.core

import java.time.LocalDate
import java.time.MonthDay
import kotlin.math.abs

/** Why one calendar line has its dates, built from the tapped bar's event and the rule that produced it. */
data class DateExplanation(
    val barId: String,
    val crop: CropId,
    val method: PlantingMethod,
    val line: CalendarLine,
    val rule: AppliedRule,
    val sourceRow: String,
)

enum class OffsetUnit { DAY, WEEK }

enum class Direction { BEFORE, AFTER }

/** A non-zero offset from an anchor date, expressed in days or whole weeks. */
data class Offset(val value: Int, val unit: OffsetUnit, val direction: Direction) {
    init {
        require(value > 0) { "offset magnitude must be positive" }
    }

    companion object {
        fun ofDays(days: Int): Offset {
            require(days != 0) { "offset days must be non-zero" }
            val direction = if (days < 0) Direction.BEFORE else Direction.AFTER
            val magnitude = abs(days)
            return if (magnitude % 7 == 0) {
                Offset(magnitude / 7, OffsetUnit.WEEK, direction)
            } else {
                Offset(magnitude, OffsetUnit.DAY, direction)
            }
        }
    }
}

/** Language-agnostic structural representation of an applied planting rule. */
sealed interface RuleStatement {
    data class OnAnchorDay(val anchor: Anchor, val anchorDate: LocalDate) : RuleStatement
    data class SingleOffset(val anchor: Anchor, val anchorDate: LocalDate, val offset: Offset) : RuleStatement
    data class FromAnchorToOffset(val anchor: Anchor, val anchorDate: LocalDate, val to: Offset) : RuleStatement
    data class FromOffsetToAnchor(val anchor: Anchor, val anchorDate: LocalDate, val from: Offset) : RuleStatement
    data class SameSideRange(
        val anchor: Anchor,
        val anchorDate: LocalDate,
        val from: Offset,
        val to: Offset,
    ) : RuleStatement {
        init {
            require(from.direction == to.direction) { "same-side range offsets must share direction" }
        }
    }
    data class CrossAnchorRange(
        val anchor: Anchor,
        val anchorDate: LocalDate,
        val from: Offset,
        val to: Offset,
    ) : RuleStatement {
        init {
            require(from.direction != to.direction) { "cross-anchor range offsets must have opposite directions" }
        }
    }
    data class BeforeTransplant(
        val offset: Offset,
        val transplantStart: LocalDate,
        val transplantIsWindow: Boolean,
    ) : RuleStatement
    data class TransplantRule(val statement: RuleStatement) : RuleStatement
}

object RuleStatements {
    fun of(rule: AppliedRule): List<RuleStatement> = when (rule) {
        is AppliedRule.FromFrost -> listOf(fromFrost(rule))
        is AppliedRule.BeforeTransplant -> listOf(
            RuleStatement.BeforeTransplant(
                offset = Offset.ofDays(rule.offsetDays),
                transplantStart = rule.transplantStart,
                transplantIsWindow = rule.transplantIsWindow,
            ),
            RuleStatement.TransplantRule(fromFrost(rule.transplantRule)),
        )
    }

    private fun fromFrost(rule: AppliedRule.FromFrost): RuleStatement {
        val from = rule.fromDays
        val to = rule.toDays
        if (from == to) {
            return if (from == 0) {
                RuleStatement.OnAnchorDay(rule.anchor, rule.anchorDate)
            } else {
                RuleStatement.SingleOffset(rule.anchor, rule.anchorDate, Offset.ofDays(from))
            }
        }
        return when {
            from == 0 -> RuleStatement.FromAnchorToOffset(rule.anchor, rule.anchorDate, Offset.ofDays(to))
            to == 0 -> RuleStatement.FromOffsetToAnchor(rule.anchor, rule.anchorDate, Offset.ofDays(from))
            else -> {
                val fromOffset = Offset.ofDays(from)
                val toOffset = Offset.ofDays(to)
                if (fromOffset.direction == toOffset.direction) {
                    RuleStatement.SameSideRange(rule.anchor, rule.anchorDate, fromOffset, toOffset)
                } else {
                    RuleStatement.CrossAnchorRange(rule.anchor, rule.anchorDate, fromOffset, toOffset)
                }
            }
        }
    }
}

/** Language-agnostic origin of the frost date referenced by an applied rule. */
data class FrostOrigin(val anchor: Anchor, val date: MonthDay, val source: FrostDate) {
    companion object {
        fun of(rule: AppliedRule): FrostOrigin {
            val frost = when (rule) {
                is AppliedRule.FromFrost -> rule
                is AppliedRule.BeforeTransplant -> rule.transplantRule
            }
            return FrostOrigin(frost.anchor, frost.anchorOrigin.date, frost.anchorOrigin)
        }
    }
}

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
            crop = crop.id,
            method = bar.event.method,
            line = CalendarLines.of(bar.event),
            rule = appliedRule(crop, rule, season, lastFrost, firstFrost),
            sourceRow = crop.sourceRow,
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
