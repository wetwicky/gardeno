package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.Crop
import io.github.wetwicky.gardeno.core.CropDates
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.PlantingMethod
import io.github.wetwicky.gardeno.core.SeasonCalendarModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A selected crop without date rules stays visible in the calendar and explains why. */
@RunWith(AndroidJUnit4::class)
class CropWithoutDatesTest {
    @get:Rule
    val compose = createComposeRule()

    /** Built here: every catalog crop has date windows. */
    private val noDates = Crop(CropId("crop-without-dates"), "Culture sans dates", listOf(PlantingMethod.DIRECT_SOW), "none")

    @Test
    fun aSelectedCropWithoutDateRulesSaysSo() {
        compose.setContent { CalendarScreen(calendar = SeasonCalendarModel.layout(listOf(CropDates(noDates, emptyList())), 2026)) }
        compose.onNodeWithTag("row:crop-without-dates:none").assertTextEquals("Dates pas encore disponibles pour cette culture.")
    }
}
