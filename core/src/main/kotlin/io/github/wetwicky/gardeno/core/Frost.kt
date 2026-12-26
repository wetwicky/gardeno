package io.github.wetwicky.gardeno.core

import java.time.MonthDay

/** Which ECCC statistic a frost date is (ADR 0002). Displayed as « médiane » or « moyenne ». */
enum class FrostStatistic { MEDIAN, MEAN }

/** The years a statistic was computed over. Only a 1991–2020 mean is a "normal" (ADR 0002). */
data class Period(val firstYear: Int, val lastYear: Int, val isNormal19912020: Boolean) {
    companion object {
        val NORMAL_1991_2020 = Period(1991, 2020, isNormal19912020 = true)
    }
}

/** Origin and statistical metadata of a suggested frost date, carried per date. */
sealed interface FrostProvenance {
    val statistic: FrostStatistic
    val period: Period
    val source: String
    val datasetVersion: String

    data class Station(
        val stationId: String,
        val stationName: String,
        override val statistic: FrostStatistic,
        override val period: Period,
        override val source: String,
        override val datasetVersion: String,
        val qualityCode: String?,
    ) : FrostProvenance

    data class Grid(
        override val statistic: FrostStatistic,
        override val period: Period,
        override val source: String,
        override val datasetVersion: String,
        val resolutionKm: Double,
    ) : FrostProvenance {
        init {
            require(resolutionKm.isFinite() && resolutionKm > 0.0) { "grid resolution must be positive and finite" }
        }
    }
}

/** A last or first frost date. Typed dates are [Manual] and have no statistic, period or station. No hardiness zone. */
sealed interface FrostDate {
    val date: MonthDay

    sealed interface Suggested : FrostDate {
        val provenance: FrostProvenance
    }

    data class FromStation(override val date: MonthDay, override val provenance: FrostProvenance.Station) : Suggested
    data class FromGrid(override val date: MonthDay, override val provenance: FrostProvenance.Grid) : Suggested
    data class Manual(override val date: MonthDay) : FrostDate
}

/** What the gardener is offered for a location or a place, before accepting it. */
sealed interface FrostSuggestion {
    val lastFrost: FrostDate.Suggested
    val firstFrost: FrostDate.Suggested

    data class Station(
        override val lastFrost: FrostDate.FromStation,
        override val firstFrost: FrostDate.FromStation,
        val distanceKm: Double,
    ) : FrostSuggestion

    data class Grid(
        override val lastFrost: FrostDate.FromGrid,
        override val firstFrost: FrostDate.FromGrid,
        val stationDistanceKm: Double?,
        val stationAlternative: Station? = null,
    ) : FrostSuggestion
}

/** ADR 0009: the nearest station now; another source (for example the AAFC grid) could replace it later. */
interface FrostDateSource {
    fun suggestAt(lat: Double, lon: Double): FrostSuggestion?
    fun suggestForPlace(place: Place): FrostSuggestion? = suggestAt(place.lat, place.lon)
}

/**
 * ADR 0002 statistic rule: LF = period-of-record median, else the 1991–2020 mean;
 * FF = the 1991–2020 mean, else the period-of-record median. The coordinate is not kept.
 */
class NearestStationFrostSource(private val catalog: FrostStationCatalog) : FrostDateSource {
    override fun suggestAt(lat: Double, lon: Double): FrostSuggestion.Station? {
        val nearest = catalog.nearest(lat, lon) ?: return null
        val station = nearest.station
        return FrostSuggestion.Station(
            lastFrost = dateOf(station, station.lastFrost.median ?: station.lastFrost.mean!!),
            firstFrost = dateOf(station, station.firstFrost.mean ?: station.firstFrost.median!!),
            distanceKm = nearest.distanceKm,
        )
    }

    override fun suggestForPlace(place: Place): FrostSuggestion.Station? = suggestAt(place.lat, place.lon)

    private fun dateOf(station: Station, figure: FrostFigure) = FrostDate.FromStation(
        figure.date,
        FrostProvenance.Station(
            stationId = station.id,
            stationName = station.name,
            statistic = figure.statistic,
            period = figure.period,
            source = catalog.source,
            datasetVersion = catalog.datasetVersion,
            qualityCode = figure.qualityCode,
        ),
    )
}

/** Language-agnostic provenance classification rendered by the UI. */
sealed interface ProvenanceText {
    data class Median(val firstYear: Int, val lastYear: Int) : ProvenanceText
    data class Mean(val firstYear: Int, val lastYear: Int) : ProvenanceText
    data class MeanNormal1991To2020(val firstYear: Int, val lastYear: Int) : ProvenanceText

    companion object {
        fun of(provenance: FrostProvenance): ProvenanceText = when {
            provenance.statistic == FrostStatistic.MEAN && provenance.period.isNormal19912020 ->
                MeanNormal1991To2020(provenance.period.firstYear, provenance.period.lastYear)
            provenance.statistic == FrostStatistic.MEAN ->
                Mean(provenance.period.firstYear, provenance.period.lastYear)
            else ->
                Median(provenance.period.firstYear, provenance.period.lastYear)
        }
    }
}

/** The words shown next to a station date: « médiane 1947–2012 » or « moyenne, normale 1991–2020 ». */
object ProvenanceLabel {
    fun of(provenance: FrostProvenance): String {
        val years = "${provenance.period.firstYear}–${provenance.period.lastYear}"
        return when {
            provenance.statistic == FrostStatistic.MEAN && provenance.period.isNormal19912020 -> "moyenne, normale $years"
            provenance.statistic == FrostStatistic.MEAN -> "moyenne $years"
            else -> "médiane $years"
        }
    }
}
