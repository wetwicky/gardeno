package io.github.wetwicky.gardeno.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.MonthDay
import kotlin.math.floor
import kotlin.math.roundToInt

data class FrostGridCell(val lastFrostDayOfYear: Double, val firstFrostDayOfYear: Double)

/**
 * A clipped, row-major section of AAFC's geographic frost grid. The transform maps raster pixel corners to NAD83
 * longitude/latitude; a coordinate resolves to the cell containing it, not the nearest cell center.
 */
class FrostGridCatalog(
    val source: String,
    val datasetVersion: String,
    val period: Period,
    val originLat: Double,
    val originLon: Double,
    val cellHeightDegrees: Double,
    val cellWidthDegrees: Double,
    val firstRow: Int,
    val firstColumn: Int,
    val rows: Int,
    val columns: Int,
    val resolutionKm: Double,
    private val lastFrostDayOfYear: List<Double?>,
    private val firstFrostDayOfYear: List<Double?>,
    val sources: List<SourceDates>,
) {
    init {
        require(source.isNotBlank() && datasetVersion.isNotBlank()) { "grid source and version are required" }
        require(originLat.isFinite() && originLon.isFinite()) { "grid origin must be finite" }
        require(cellHeightDegrees.isFinite() && cellHeightDegrees > 0.0) { "grid cell height must be positive and finite" }
        require(cellWidthDegrees.isFinite() && cellWidthDegrees > 0.0) { "grid cell width must be positive and finite" }
        require(firstRow >= 0 && firstColumn >= 0 && rows > 0 && columns > 0) { "grid extent must be positive and inside the raster" }
        require(resolutionKm.isFinite() && resolutionKm > 0.0) { "grid resolution must be positive and finite" }
        require(lastFrostDayOfYear.size == rows * columns && firstFrostDayOfYear.size == rows * columns) {
            "grid values must match the declared row and column counts"
        }
        require((lastFrostDayOfYear + firstFrostDayOfYear).all { it == null || (it.isFinite() && it in 1.0..366.0) }) {
            "grid frost days must be null or between 1 and 366"
        }
        require(period.isNormal19912020 && period.firstYear == 1991 && period.lastYear == 2020) {
            "AAFC grid values must identify their 1991-2020 normal period"
        }
    }

    fun cellAt(lat: Double, lon: Double): FrostGridCell? {
        if (!lat.isFinite() || !lon.isFinite()) return null
        val row = floor((originLat - lat) / cellHeightDegrees).toInt() - firstRow
        val column = floor((lon - originLon) / cellWidthDegrees).toInt() - firstColumn
        if (row !in 0 until rows || column !in 0 until columns) return null
        val index = row * columns + column
        val last = lastFrostDayOfYear[index] ?: return null
        val first = firstFrostDayOfYear[index] ?: return null
        return FrostGridCell(last, first)
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String): FrostGridCatalog {
            val file = json.decodeFromString<GridFile>(text)
            return FrostGridCatalog(
                source = file.source,
                datasetVersion = file.datasetVersion,
                period = file.period.toPeriod(),
                originLat = file.originLat,
                originLon = file.originLon,
                cellHeightDegrees = file.cellHeightDegrees,
                cellWidthDegrees = file.cellWidthDegrees,
                firstRow = file.firstRow,
                firstColumn = file.firstColumn,
                rows = file.rows,
                columns = file.columns,
                resolutionKm = file.resolutionKm,
                lastFrostDayOfYear = file.lastFrostDayOfYear,
                firstFrostDayOfYear = file.firstFrostDayOfYear,
                sources = file.provenance.toSourceDates(),
            )
        }
    }
}

class GriddedFrostDateSource(private val catalog: FrostGridCatalog) : FrostDateSource {
    override fun suggestAt(lat: Double, lon: Double): FrostSuggestion.Grid? {
        val cell = catalog.cellAt(lat, lon) ?: return null
        val provenance = FrostProvenance.Grid(
            statistic = FrostStatistic.MEAN,
            period = catalog.period,
            source = catalog.source,
            datasetVersion = catalog.datasetVersion,
            resolutionKm = catalog.resolutionKm,
        )
        return FrostSuggestion.Grid(
            lastFrost = FrostDate.FromGrid(monthDay(cell.lastFrostDayOfYear), provenance),
            firstFrost = FrostDate.FromGrid(monthDay(cell.firstFrostDayOfYear), provenance),
            stationDistanceKm = null,
        )
    }

    override fun suggestForPlace(place: Place): FrostSuggestion.Grid? = suggestAt(place.lat, place.lon)

    private fun monthDay(dayOfYear: Double): MonthDay =
        MonthDay.from(LocalDate.of(2001, 1, 1).plusDays(dayOfYear.roundToInt().toLong() - 1L))
}

/** Use the grid only beyond the documented distance; retain the station figures as an explicit alternative. */
class GridFallbackFrostSource(
    private val stations: NearestStationFrostSource,
    private val grid: GriddedFrostDateSource,
    private val stationDistanceThresholdKm: Double = 75.0,
) : FrostDateSource {
    init {
        require(stationDistanceThresholdKm.isFinite() && stationDistanceThresholdKm >= 0.0) {
            "station distance threshold must be non-negative and finite"
        }
    }

    override fun suggestAt(lat: Double, lon: Double): FrostSuggestion? {
        val station = stations.suggestAt(lat, lon)
        if (station == null) return grid.suggestAt(lat, lon)
        if (station.distanceKm <= stationDistanceThresholdKm) return station
        val gridded = grid.suggestAt(lat, lon) ?: return station
        return gridded.copy(
            stationDistanceKm = station.distanceKm,
            stationAlternative = station,
        )
    }
}

@Serializable
private class GridFile(
    val source: String,
    val datasetVersion: String,
    val period: GridPeriod,
    val originLat: Double,
    val originLon: Double,
    val cellHeightDegrees: Double,
    val cellWidthDegrees: Double,
    val firstRow: Int,
    val firstColumn: Int,
    val rows: Int,
    val columns: Int,
    val resolutionKm: Double,
    val lastFrostDayOfYear: List<Double?>,
    val firstFrostDayOfYear: List<Double?>,
    val provenance: ProvenanceJson,
)

@Serializable
private class GridPeriod(val firstYear: Int, val lastYear: Int, val isNormal19912020: Boolean) {
    fun toPeriod() = Period(firstYear, lastYear, isNormal19912020)
}
