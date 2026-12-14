package io.github.wetwicky.gardeno

import android.app.Application
import android.content.Context
import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.DataStoreGardenRepository
import io.github.wetwicky.gardeno.core.FrostStationCatalog
import io.github.wetwicky.gardeno.core.GardenRepository
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.LocationProvider
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.PlaceDirectory
import io.github.wetwicky.gardeno.core.SourceDates
import io.github.wetwicky.gardeno.core.SystemClock
import java.io.File
import java.io.FileNotFoundException

/** ADR 0004: the garden's file in app-private storage; res/xml backup rules include exactly this path. */
fun Context.gardenFile(): File = File(filesDir, "datastore/garden.json")

/**
 * Manual dependency injection (ADR 0001). [stations] and [places] are null in a build without the locally generated
 * frost data (ADR 0002 option 1); the gardener can still type dates. Without a [repository] the garden is not saved.
 */
class AppContainer(
    stations: FrostStationCatalog?,
    places: PlaceDirectory?,
    val locationProvider: LocationProvider,
    val clock: Clock = SystemClock(),
    repository: GardenRepository? = null,
) {
    /** The consultation and update dates of the bundled files, for the credits (US-APP-27). */
    val sourceDates: List<SourceDates> = stations?.sources.orEmpty() + places?.sources.orEmpty()

    val gardenService = GardenService(
        frostSource = stations?.let { NearestStationFrostSource(it) },
        places = places ?: PlaceDirectory(emptyList()),
        repository = repository,
    )

    companion object {
        fun fromAssets(context: Context) = AppContainer(
            stations = context.readAsset("frost-stations.json")?.let(FrostStationCatalog::fromJson),
            places = context.readAsset("places-qc.json")?.let(PlaceDirectory::fromJson),
            locationProvider = AndroidCoarseLocationProvider(context),
            repository = DataStoreGardenRepository(context.gardenFile()),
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
