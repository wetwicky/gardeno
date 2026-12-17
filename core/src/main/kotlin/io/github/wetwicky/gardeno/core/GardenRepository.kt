package io.github.wetwicky.gardeno.core

import java.util.UUID

/** ADR 0004: where the garden's inputs are kept between launches. */
interface GardenRepository {
    val gardenId: UUID
    fun load(): StoredGarden
    fun save(state: GardenState)

    /** Writes any pending state now, for at most one second, so a kill right after cannot lose it. IOException handling is unchanged. */
    fun flush()
}

/** What a launch finds: the saved garden (empty on the first launch), or an unreadable file replaced by an empty one. */
sealed interface StoredGarden {
    data class Found(val state: GardenState) : StoredGarden
    data object Reset : StoredGarden
}
