package io.github.wetwicky.gardeno

import androidx.navigation3.runtime.NavKey
import io.github.wetwicky.gardeno.core.Destination
import org.junit.Assert.assertEquals
import org.junit.Test

/** ADR 0010: tab transitions on the plain key list, without Compose. */
class TopLevelNavigationTest {
    @Test
    fun choosingAnotherTabSitsOnTopOfTheStartDestination() {
        val stack = mutableListOf<NavKey>(Catalog)
        TopLevel.select(stack, FrostDates)
        assertEquals(listOf(Catalog, FrostDates), stack)
    }

    @Test
    fun choosingTheStartTabLeavesOnlyTheStartDestination() {
        val stack = mutableListOf<NavKey>(Catalog, FrostDates)
        TopLevel.select(stack, Catalog)
        assertEquals(listOf<NavKey>(Catalog), stack)
    }

    @Test
    fun choosingATabTwiceDoesNotStackIt() {
        val stack = mutableListOf<NavKey>(Catalog)
        TopLevel.select(stack, FrostDates)
        TopLevel.select(stack, FrostDates)
        assertEquals(listOf(Catalog, FrostDates), stack)
    }

    @Test
    fun theStartDestinationMapsToAKey() {
        assertEquals(Catalog, TopLevel.keyOf(Destination.CATALOG))
        assertEquals(FrostDates, TopLevel.keyOf(Destination.FROST_DATES))
        assertEquals(Calendar, TopLevel.keyOf(Destination.CALENDAR))
    }

    @Test
    fun theBottomBarHasTheFourTopLevelDestinations() {
        assertEquals(listOf(Catalog, FrostDates, GardenMaps, Calendar), TopLevel.tabs)
    }
}
