package io.github.wetwicky.gardeno.core

/** A coordinate kept in memory for one lookup, then dropped (ADR 0003): never stored, logged or exported. */
data class Coordinates(val lat: Double, val lon: Double)

/** One-shot coarse location, asked for only when the gardener taps « Utiliser ma position » (ADR 0003). */
fun interface LocationProvider {
    /** Calls [onResult] once, with null if the location is denied or unavailable. */
    fun currentCoarse(onResult: (Coordinates?) -> Unit)
}
