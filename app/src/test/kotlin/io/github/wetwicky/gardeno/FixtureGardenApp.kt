package io.github.wetwicky.gardeno

import io.github.wetwicky.gardeno.core.Coordinates
import io.github.wetwicky.gardeno.core.DataStoreGardenRepository
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.LocationProvider

/** The fake one-shot location near Dorval used by the screen tests; never anyone's real coordinates. */
val nearDorval = LocationProvider { onResult -> onResult(Coordinates(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)) }

/** Robolectric's application (robolectric.properties): the story-example fixture, a fake location, garden.json saved as in the app. */
open class FixtureGardenApp : GardenApp() {
    override val container: AppContainer by lazy {
        AppContainer(
            Fixtures.stations(),
            Fixtures.places(),
            nearDorval,
            repository = DataStoreGardenRepository(gardenFile()),
            grid = Fixtures.grid(),
        )
    }
}

/** A build without frost data: the assets are missing. */
class NoFrostDataGardenApp : GardenApp() {
    override val container: AppContainer by lazy { AppContainer(stations = null, places = null, locationProvider = nearDorval) }
}

/** A phone that cannot tell where it is (location off, no fix): the provider answers null (ADR 0003). */
class NoLocationGardenApp : GardenApp() {
    override val container: AppContainer by lazy {
        AppContainer(Fixtures.stations(), Fixtures.places(), LocationProvider { onResult -> onResult(null) })
    }
}
