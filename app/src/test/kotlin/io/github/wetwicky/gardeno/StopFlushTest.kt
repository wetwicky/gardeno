package io.github.wetwicky.gardeno

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.DataStoreGardenRepository
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.GardenRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The real repository, counting the flushes the app asks for. */
class FlushCountingRepository(private val real: GardenRepository) : GardenRepository by real {
    var flushes = 0
        private set

    override fun flush() {
        flushes++
        real.flush()
    }
}

class StopFlushGardenApp : FixtureGardenApp() {
    val repository by lazy { FlushCountingRepository(DataStoreGardenRepository(gardenFile())) }

    override val container: AppContainer by lazy {
        AppContainer(Fixtures.stations(), Fixtures.places(), nearDorval, repository = repository)
    }
}

/** The app flushes garden state immediately when stopped so a subsequent process kill loses nothing. */
@RunWith(AndroidJUnit4::class)
@Config(application = StopFlushGardenApp::class)
class StopFlushTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun stoppingTheActivityFlushesTheGardenOnce() {
        val repository = ApplicationProvider.getApplicationContext<StopFlushGardenApp>().repository
        assertEquals(0, repository.flushes)

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        assertEquals(1, repository.flushes)
    }
}
