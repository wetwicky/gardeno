package io.github.wetwicky.gardeno

import android.app.Application
import android.content.Context
import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.DataStoreGardenRepository
import io.github.wetwicky.gardeno.core.DataStoreGardenMapsRepository
import io.github.wetwicky.gardeno.core.FrostGridCatalog
import io.github.wetwicky.gardeno.core.FrostStationCatalog
import io.github.wetwicky.gardeno.core.GardenMapsRepository
import io.github.wetwicky.gardeno.core.GardenMapsService
import io.github.wetwicky.gardeno.core.GardenRepository
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.GriddedFrostDateSource
import io.github.wetwicky.gardeno.core.GridFallbackFrostSource
import io.github.wetwicky.gardeno.core.LocationProvider
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.PlaceDirectory
import io.github.wetwicky.gardeno.core.SourceDates
import io.github.wetwicky.gardeno.core.SystemClock
import java.io.File
import java.io.FileNotFoundException

/** ADR 0004: the garden's file in app-private storage; res/xml backup rules include exactly this path. */
fun Context.gardenFile(): File = File(filesDir, "datastore/garden.json")

fun Context.gardenMapsFile(): File = File(filesDir, "datastore/garden-maps.json")

/**
 * Manual dependency injection (ADR 0001). [stations], [grid] and [places] are null when their assets are missing; the
 * gardener can still type dates. Without a [repository] the garden is not saved.
 */
class AppContainer(
    stations: FrostStationCatalog?,
    places: PlaceDirectory?,
    val locationProvider: LocationProvider,
    val clock: Clock = SystemClock(),
    repository: GardenRepository? = null,
    grid: FrostGridCatalog? = null,
    mapsRepository: GardenMapsRepository? = null,
) {
    /** The consultation and update dates of the bundled files, displayed on the data credits screen. */
    val sourceDates: List<SourceDates> = stations?.sources.orEmpty() + grid?.sources.orEmpty() + places?.sources.orEmpty()

    private val frostSource = when {
        stations != null && grid != null -> GridFallbackFrostSource(NearestStationFrostSource(stations), GriddedFrostDateSource(grid))
        stations != null -> NearestStationFrostSource(stations)
        grid != null -> GriddedFrostDateSource(grid)
        else -> null
    }

    val gardenService = GardenService(
        frostSource = frostSource,
        places = places ?: PlaceDirectory(emptyList()),
        repository = repository,
    )
    val gardenMapsService = GardenMapsService(mapsRepository)

    companion object {
        fun fromAssets(context: Context) = AppContainer(
            stations = context.readAsset("frost-stations.json")?.let(FrostStationCatalog::fromJson),
            places = context.readAsset("places-qc.json")?.let(PlaceDirectory::fromJson),
            locationProvider = AndroidCoarseLocationProvider(context),
            repository = DataStoreGardenRepository(context.gardenFile()),
            grid = context.readAsset("frost-grid-qc.json")?.let(FrostGridCatalog::fromJson),
            mapsRepository = DataStoreGardenMapsRepository(context.gardenMapsFile()),
        )

        private fun Context.readAsset(name: String): String? =
            try {
                assets.open(name).use { it.readBytes().decodeToString() }
            } catch (_: FileNotFoundException) {
                null
            }
    }
}

open class GardenApp : Application() {
    open val container: AppContainer by lazy { AppContainer.fromAssets(this) }
}
