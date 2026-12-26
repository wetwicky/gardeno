package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.CropCatalog
import io.github.wetwicky.gardeno.core.CropDates
import io.github.wetwicky.gardeno.core.SeasonCalendarModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A selected crop without date rules stays visible in the calendar and explains why. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class CropWithoutDatesTest {
    @get:Rule
    val compose = createComposeRule()

    /** Built here: every catalog crop has date windows. */
    private val noDates = CropCatalog.crops.first().copy(windows = emptyList())

    @Test
    fun aSelectedCropWithoutDateRulesSaysSo() {
        compose.setContent { CalendarScreen(calendar = SeasonCalendarModel.layout(listOf(CropDates(noDates, emptyList())), 2026)) }
        compose.onNodeWithTag("row:${noDates.id.value}:none").assertTextEquals("Dates pas encore disponibles pour cette culture.")
    }
}
