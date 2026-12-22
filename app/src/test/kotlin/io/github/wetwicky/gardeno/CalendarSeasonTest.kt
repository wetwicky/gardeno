package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.Fixtures
import java.time.LocalDate
import java.time.MonthDay
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Today is 31 December 2026 in America/Toronto until a test moves it; Tomates and Ail, 29 April and 14 October. */
class NewYearsEveGardenApp : FixtureGardenApp() {
    var today: LocalDate = LocalDate.of(2026, 12, 31)

    override val container: AppContainer by lazy {
        AppContainer(Fixtures.stations(), Fixtures.places(), nearDorval, clock = Clock { today }).apply {
            gardenService.select(CropId("tomatoes"))
            gardenService.select(CropId("garlic"))
            gardenService.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
    }
}

/** US-APP-09, ADR 0007: opening the Calendrier shows the season of today, which rolls over on 1 January. */
@RunWith(AndroidJUnit4::class)
@Config(application = NewYearsEveGardenApp::class)
class CalendarSeasonTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openCalendar() = compose.onNodeWithTag("tab:calendrier").performClick()

    @Test
    fun nextSeasonShowsTheSameGardenAndReturningDoesNotChangeIt() {
        val service = ApplicationProvider.getApplicationContext<NewYearsEveGardenApp>().container.gardenService
        val savedGarden = service.state
        openCalendar()

        compose.onNodeWithTag("action:next-season").performClick()
        compose.onNodeWithTag("calendar:season").assertTextEquals("Saison 2027")
        compose.onNodeWithTag("screen:calendrier").performScrollToNode(hasTestTag("line:garlic:plant"))
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true)
            .assertContentDescriptionEquals("Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")
        assertEquals(savedGarden, service.state)

        compose.onNodeWithTag("screen:calendrier").performScrollToNode(hasTestTag("action:current-season"))
        compose.onNodeWithTag("action:current-season").performClick()
        compose.onNodeWithTag("calendar:season").assertTextEquals("Saison 2026")
        assertEquals(savedGarden, service.state)
    }

    @Test
    fun comingBackToTheAppOn1January2027ShowsSaison2027WithoutLeavingTheCalendrier() {
        openCalendar()
        compose.onNodeWithTag("calendar:season").assertTextEquals("Saison 2026")

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        ApplicationProvider.getApplicationContext<NewYearsEveGardenApp>().today = LocalDate.of(2027, 1, 1)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        compose.onNodeWithTag("calendar:season").assertTextEquals("Saison 2027")
    }

    @Test
    fun on31December2026TheCalendarShows2026AndOpeningItOn1January2027Shows2027() {
        openCalendar()
        compose.onNodeWithTag("calendar:season").assertTextEquals("Saison 2026")

        ApplicationProvider.getApplicationContext<NewYearsEveGardenApp>().today = LocalDate.of(2027, 1, 1)
        compose.onNodeWithTag("tab:catalogue").performClick()
        openCalendar()

        compose.onNodeWithTag("calendar:season").assertTextEquals("Saison 2027")
        compose.onNodeWithTag("screen:calendrier").performScrollToNode(hasTestTag("line:garlic:plant"))
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true)
            .assertContentDescriptionEquals("Ail — Plantation d'automne des caïeux — Plantation : du 14 octobre au 4 novembre")
    }
}
