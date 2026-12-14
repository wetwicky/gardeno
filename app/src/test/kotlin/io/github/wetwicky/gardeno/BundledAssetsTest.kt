package io.github.wetwicky.gardeno

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.DataSource
import io.github.wetwicky.gardeno.core.FrostStationCatalog
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** US-APP-27: the app bundles the committed data (no fixture): 71 stations, the place list, and the dates of their credits. */
@RunWith(AndroidJUnit4::class)
@Config(application = GardenApp::class)
class BundledAssetsTest {
    private val app get() = ApplicationProvider.getApplicationContext<GardenApp>()

    @Test
    fun theBundledStationsAreTheSeventyOneOfTheNormals() {
        val catalog = app.assets.open("frost-stations.json").use { FrostStationCatalog.fromJson(it.readBytes().decodeToString()) }
        assertEquals(71, catalog.stations.size)
    }

    @Test
    fun victoriavilleResolvesToTheArthabaskaStation() {
        val service = app.container.gardenService
        val place = service.searchPlaces("Victoriaville").first()
        assertEquals("ARTHABASKA", service.suggestForPlace(place)!!.lastFrost.provenance.stationName)
    }

    @Test
    fun theCreditsHaveTheDatesOfAllThreeSources() {
        assertEquals(
            setOf(DataSource.ECCC_NORMALS, DataSource.CTQ_TOPONYMES, DataSource.MAMH_MUNICIPALITES),
            app.container.sourceDates.map { it.source }.toSet(),
        )
    }
}
