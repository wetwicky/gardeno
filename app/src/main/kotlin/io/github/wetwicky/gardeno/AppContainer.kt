package io.github.wetwicky.gardeno

import android.app.Application
import android.content.Context
import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.FrostStationCatalog
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.LocationProvider
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.PlaceDirectory
import io.github.wetwicky.gardeno.core.SystemClock
import java.io.FileNotFoundException

/**
 * Manual dependency injection (ADR 0001). [stations] and [places] are null in a build without the locally generated
 * frost data (ADR 0002 option 1); the gardener can still type dates. US-APP-05 adds the persisted repository here.
 */
class AppContainer(
    stations: FrostStationCatalog?,
    places: PlaceDirectory?,
    val locationProvider: LocationProvider,
    val clock: Clock = SystemClock(),
) {
    val gardenService = GardenService(
        frostSource = stations?.let { NearestStationFrostSource(it) },
        places = places ?: PlaceDirectory(emptyList()),
    )

    companion object {
        fun fromAssets(context: Context) = AppContainer(
            stations = context.readAsset("frost-stations.json")?.let(FrostStationCatalog::fromJson),
            places = context.readAsset("places-qc.json")?.let(PlaceDirectory::fromJson),
            locationProvider = AndroidCoarseLocationProvider(context),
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
