package io.github.wetwicky.gardeno.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.MonthDay
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** One statistic of one frost date at one station. */
data class FrostFigure(val date: MonthDay, val statistic: FrostStatistic, val period: Period, val qualityCode: String?)

/** The median and the mean of a frost date at a station; either may be missing. */
data class FrostFigures(val median: FrostFigure?, val mean: FrostFigure?) {
    val isPresent: Boolean get() = median != null || mean != null
}

data class Station(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val lastFrost: FrostFigures,
    val firstFrost: FrostFigures,
)

data class NearestStation(val station: Station, val distanceKm: Double)

/**
 * The bundled stations (ADR 0002). Under option 1 the real file is generated locally by tools/frost-data and is
 * never committed; tests use a fixture.
 */
class FrostStationCatalog(val stations: List<Station>, val source: String, val datasetVersion: String) {
    /** The nearest station that has both a last and a first frost date (ADR 0003). */
    fun nearest(lat: Double, lon: Double): NearestStation? = stations
        .filter { it.lastFrost.isPresent && it.firstFrost.isPresent }
        .map { NearestStation(it, haversineKm(lat, lon, it.lat, it.lon)) }
        .minByOrNull { it.distanceKm }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String): FrostStationCatalog {
            val file = json.decodeFromString<StationsFile>(text)
            return FrostStationCatalog(file.stations.map { it.toStation() }, file.source, file.datasetVersion)
        }
    }
}

private const val EARTH_RADIUS_KM = 6371.0

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
}

@Serializable
private class StationsFile(val source: String, val datasetVersion: String, val stations: List<StationJson>)

@Serializable
private class StationJson(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val lastFrost: FiguresJson,
    val firstFrost: FiguresJson,
) {
    fun toStation() = Station(id, name, lat, lon, lastFrost.toFigures(), firstFrost.toFigures())
}

@Serializable
private class FiguresJson(val median: MedianJson? = null, val mean: MeanJson? = null) {
    fun toFigures() = FrostFigures(
        median = median?.let { FrostFigure(monthDay(it.date), FrostStatistic.MEDIAN, Period(it.firstYear, it.lastYear, false), null) },
        mean = mean?.let { FrostFigure(monthDay(it.date), FrostStatistic.MEAN, Period.NORMAL_1991_2020, it.qualityCode) },
    )
}

@Serializable
private class MedianJson(val date: String, val firstYear: Int, val lastYear: Int)

@Serializable
private class MeanJson(val date: String, val qualityCode: String? = null)

private val MONTH_DAY = Regex("""(\d{2})-(\d{2})""")

private fun monthDay(text: String): MonthDay {
    val match = requireNotNull(MONTH_DAY.matchEntire(text)) { "frost date '$text' is not MM-dd" }
    return MonthDay.of(match.groupValues[1].toInt(), match.groupValues[2].toInt())
}
