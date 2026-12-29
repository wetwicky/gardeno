package io.github.wetwicky.gardeno

import androidx.navigation3.runtime.NavKey
import io.github.wetwicky.gardeno.core.Destination
import kotlinx.serialization.Serializable

/** ADR 0010 keys. Serializable, so the back stack survives process death. */
@Serializable
data object Catalog : NavKey

@Serializable
data object FrostDates : NavKey

@Serializable
data object Calendar : NavKey

@Serializable
data object GardenMaps : NavKey

/** ADR 0010: pushed from the top bar, not a tab. */
@Serializable
data object About : NavKey

@Serializable
data object Settings : NavKey

/** ADR 0010: choosing a tab replaces the stack; back from another tab returns to the start destination. */
object TopLevel {
    val tabs: List<NavKey> = listOf(Catalog, FrostDates, GardenMaps, Calendar)

    fun select(stack: MutableList<NavKey>, tab: NavKey) {
        val start = stack.first()
        stack.clear()
        stack.add(start)
        if (tab != start) stack.add(tab)
    }

    /** The cold-start key for [StartDestination][io.github.wetwicky.gardeno.core.StartDestination]'s answer. */
    fun keyOf(destination: Destination): NavKey = when (destination) {
        Destination.CATALOG -> Catalog
        Destination.FROST_DATES -> FrostDates
        Destination.CALENDAR -> Calendar
    }
}
