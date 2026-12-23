package io.github.wetwicky.gardeno.core

/** Test-only data (ADR 0002 revision 2026-12-09): story examples and invented stations, never ECCC files. */
object Fixtures {
    private fun read(name: String): String =
        checkNotNull(Fixtures::class.java.getResource("/fixtures/$name")) { "missing fixture $name" }.readText()

    val stationsJson: String get() = read("frost-stations.fixture.json")
    val gridJson: String get() = read("frost-grid.fixture.json")
    val placesJson: String get() = read("places.fixture.json")

    fun stations(): FrostStationCatalog = FrostStationCatalog.fromJson(stationsJson)
    fun grid(): FrostGridCatalog = FrostGridCatalog.fromJson(gridJson)
    fun places(): PlaceDirectory = PlaceDirectory.fromJson(placesJson)

    /** A coordinate near Dorval: its nearest complete station is the Trudeau example. Not anyone's real location. */
    const val NEAR_DORVAL_LAT = 45.45
    const val NEAR_DORVAL_LON = -73.75
}
