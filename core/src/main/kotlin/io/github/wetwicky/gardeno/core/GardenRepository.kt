package io.github.wetwicky.gardeno.core

/** ADR 0004: where the garden's inputs are kept between launches. */
interface GardenRepository {
    fun load(): StoredGarden
    fun save(state: GardenState)
}

/** What a launch finds: the saved garden (empty on the first launch), or an unreadable file replaced by an empty one. */
sealed interface StoredGarden {
    data class Found(val state: GardenState) : StoredGarden
    data object Reset : StoredGarden
}
