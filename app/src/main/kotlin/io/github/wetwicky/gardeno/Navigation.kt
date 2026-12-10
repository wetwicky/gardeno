package io.github.wetwicky.gardeno

import androidx.navigation3.runtime.NavKey
import io.github.wetwicky.gardeno.core.Destination
import kotlinx.serialization.Serializable

/** ADR 0010 keys. Serializable, so the back stack survives process death. Calendrier comes with US-APP-04. */
@Serializable
data object Catalogue : NavKey

@Serializable
data object DatesDeGel : NavKey

/** ADR 0010: choosing a tab replaces the stack; back from another tab returns to the start destination. */
object TopLevel {
    val tabs: List<NavKey> = listOf(Catalogue, DatesDeGel)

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
        Destination.CALENDAR -> DatesDeGel // until US-APP-04 adds the Calendrier screen
    }
}
