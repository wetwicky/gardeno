package io.github.wetwicky.gardeno

import androidx.navigation3.runtime.NavKey
import io.github.wetwicky.gardeno.core.Destination
import kotlinx.serialization.Serializable

/** ADR 0010 keys. Serializable, so the back stack survives process death. */
@Serializable
data object Catalogue : NavKey

@Serializable
data object DatesDeGel : NavKey

@Serializable
data object Calendrier : NavKey

/** ADR 0010: pushed from the top bar, not a tab. */
@Serializable
data object APropos : NavKey

/** ADR 0010: choosing a tab replaces the stack; back from another tab returns to the start destination. */
object TopLevel {
    val tabs: List<NavKey> = listOf(Catalogue, DatesDeGel, Calendrier)

    fun select(stack: MutableList<NavKey>, tab: NavKey) {
        val start = stack.first()
        stack.clear()
        stack.add(start)
        if (tab != start) stack.add(tab)
    }

    /** The cold-start key for [StartDestination][io.github.wetwicky.gardeno.core.StartDestination]'s answer. */
    fun keyOf(destination: Destination): NavKey = when (destination) {
        Destination.CATALOGUE -> Catalogue
        Destination.FROST_DATES -> DatesDeGel
        Destination.CALENDAR -> Calendrier
    }
}
