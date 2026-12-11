package io.github.wetwicky.gardeno

import androidx.navigation3.runtime.NavKey
import io.github.wetwicky.gardeno.core.Destination
import org.junit.Assert.assertEquals
import org.junit.Test

/** ADR 0010: tab transitions on the plain key list, without Compose. */
class TopLevelNavigationTest {
    @Test
    fun choosingAnotherTabSitsOnTopOfTheStartDestination() {
        val stack = mutableListOf<NavKey>(Catalogue)
        TopLevel.select(stack, DatesDeGel)
        assertEquals(listOf(Catalogue, DatesDeGel), stack)
    }

    @Test
    fun choosingTheStartTabLeavesOnlyTheStartDestination() {
        val stack = mutableListOf<NavKey>(Catalogue, DatesDeGel)
        TopLevel.select(stack, Catalogue)
        assertEquals(listOf<NavKey>(Catalogue), stack)
    }

    @Test
    fun choosingATabTwiceDoesNotStackIt() {
        val stack = mutableListOf<NavKey>(Catalogue)
        TopLevel.select(stack, DatesDeGel)
        TopLevel.select(stack, DatesDeGel)
        assertEquals(listOf(Catalogue, DatesDeGel), stack)
    }

    @Test
    fun theStartDestinationMapsToAKey() {
        assertEquals(Catalogue, TopLevel.keyOf(Destination.CATALOGUE))
        assertEquals(DatesDeGel, TopLevel.keyOf(Destination.FROST_DATES))
        assertEquals(Calendrier, TopLevel.keyOf(Destination.CALENDAR))
    }

    @Test
    fun theBottomBarHasTheThreeTopLevelDestinations() {
        assertEquals(listOf(Catalogue, DatesDeGel, Calendrier), TopLevel.tabs)
    }
}
