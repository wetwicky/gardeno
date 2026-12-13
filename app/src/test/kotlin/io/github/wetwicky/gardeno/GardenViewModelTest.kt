package io.github.wetwicky.gardeno

import io.github.wetwicky.gardeno.core.Clock
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.LocationProvider
import io.github.wetwicky.gardeno.core.SeasonCalendar
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

/** ADR 0007: the calendar's season is the year of the injected clock. 2028 is a leap year. */
class GardenViewModelTest {
    @Test
    fun theCalendarUsesTheSeasonOfTheClock() {
        val viewModel = GardenViewModel(GardenService(), LocationProvider { it(null) }, Clock { LocalDate.of(2028, 6, 1) })
        viewModel.onCropToggled(CropId("peas"))
        viewModel.onTypedDates(MonthDay.of(3, 10), MonthDay.of(10, 14))

        assertEquals(LocalDate.of(2028, 2, 11), (viewModel.state.value.calendar as SeasonCalendar.Timeline).rows.single().bars.single().event.start)
    }
}
