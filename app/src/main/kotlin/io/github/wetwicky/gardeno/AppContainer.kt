package io.github.wetwicky.gardeno

import android.app.Application
import io.github.wetwicky.gardeno.core.GardenService

/** Manual dependency injection (ADR 0001). US-APP-05 adds the persisted repository here. */
class AppContainer {
    val gardenService = GardenService()
}

class GardenApp : Application() {
    val container = AppContainer()
}
