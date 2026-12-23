package io.github.wetwicky.gardeno

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.DataSource
import io.github.wetwicky.gardeno.core.FrostSuggestion
import io.github.wetwicky.gardeno.core.FrostStationCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        val suggestion = service.suggestForPlace(place) as FrostSuggestion.Station
        assertEquals("ARTHABASKA", suggestion.lastFrost.provenance.stationName)
    }

    @Test
    fun aDistantQuébecPlaceUsesTheAafcGridAndKeepsTheStationAlternative() {
        val service = app.container.gardenService
        val place = service.searchPlaces("Havre-Saint-Pierre").first { it.id == "28210" }

        val suggestion = service.suggestForPlace(place) as FrostSuggestion.Grid
        assertEquals("aafc-1991-2020", suggestion.lastFrost.provenance.datasetVersion)
        assertEquals(10.0, suggestion.lastFrost.provenance.resolutionKm, 0.0)
        assertTrue(requireNotNull(suggestion.stationAlternative).distanceKm > 75.0)
    }

    @Test
    fun theCreditsHaveTheDatesOfAllFourSources() {
        assertEquals(
            setOf(DataSource.ECCC_NORMALS, DataSource.AAFC_FROST_GRID, DataSource.CTQ_TOPONYMES, DataSource.MAMH_MUNICIPALITES),
            app.container.sourceDates.map { it.source }.toSet(),
        )
    }
}
