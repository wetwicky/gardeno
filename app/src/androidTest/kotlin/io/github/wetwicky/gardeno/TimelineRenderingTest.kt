package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.GardenService
import java.time.MonthDay
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** US-APP-09 on a device (ADR 0008): the timeline is really drawn, garlic is one bar that can be scrolled into view, on its days. */
@RunWith(AndroidJUnit4::class)
class TimelineRenderingTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun garlicIsOneVisibleBarOf22DaysAlignedWithTheOctoberLabel() {
        val service = GardenService().apply {
            select(CropId("tomatoes"))
            select(CropId("garlic"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        compose.setContent { CalendarScreen(calendar = service.seasonCalendar(2026)) }

        compose.onNodeWithTag("screen:calendrier").performScrollToNode(hasTestTag("line:garlic:plant"))
        compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true).performScrollTo().assertIsDisplayed().assertWidthIsEqualTo(DayWidth * 22)
        compose.onNodeWithText("oct.").assertIsDisplayed()
        val gap = compose.onNodeWithTag("bar:garlic:plant", useUnmergedTree = true).getUnclippedBoundsInRoot().left -
            compose.onNodeWithText("oct.").getUnclippedBoundsInRoot().left
        assertEquals((DayWidth * 13).value, gap.value, 1f)
    }
}
