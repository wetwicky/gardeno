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

/** Where a suggested frost date comes from, carried per date (US-APP-03 honesty criterion). */
data class FrostProvenance(
    val stationId: String,
    val stationName: String,
    val statistic: FrostStatistic,
    val period: Period,
    val source: String,
    val datasetVersion: String,
    val qualityCode: String?,
)

/** A last or first frost date. Typed dates are [Manual] and have no statistic, period or station. No hardiness zone. */
sealed interface FrostDate {
    val date: MonthDay

    data class FromStation(override val date: MonthDay, val provenance: FrostProvenance) : FrostDate
    data class Manual(override val date: MonthDay) : FrostDate
}

/** What the gardener is offered for a location or a place, before accepting it. */
data class FrostSuggestion(val lastFrost: FrostDate.FromStation, val firstFrost: FrostDate.FromStation, val distanceKm: Double)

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
    override fun suggestAt(lat: Double, lon: Double): FrostSuggestion? {
        val nearest = catalog.nearest(lat, lon) ?: return null
        val station = nearest.station
        return FrostSuggestion(
            lastFrost = dateOf(station, station.lastFrost.median ?: station.lastFrost.mean!!),
            firstFrost = dateOf(station, station.firstFrost.mean ?: station.firstFrost.median!!),
            distanceKm = nearest.distanceKm,
        )
    }

    private fun dateOf(station: Station, figure: FrostFigure) = FrostDate.FromStation(
        figure.date,
        FrostProvenance(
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
