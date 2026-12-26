package io.github.wetwicky.gardeno

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.GardenService
import java.time.MonthDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** ADR 0008: bars and month labels sit on their days, and the axis and rows scroll together. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class CalendarGeometryTest {
    @get:Rule
    val compose = createComposeRule()

    private fun showTomatoesAndGarlic() {
        val service = GardenService().apply {
            select(CropId("tomatoes"))
            select(CropId("garlic"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        compose.setContent { CalendarScreen(calendar = service.seasonCalendar(2026)) }
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag("line:garlic:plant"))
    }

    private fun left(tag: String): Dp = compose.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot().left
    private fun month(label: String): Dp = compose.onNodeWithText(label).getUnclippedBoundsInRoot().left

    private fun assertDp(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 0.5f)

    @Test
    fun barsAndMonthLabelsSitOnTheirDays() {
        showTomatoesAndGarlic()

        assertDp(DayWidth * 175, left("bar:garlic:plant") - left("bar:tomatoes:indoor-start"))
        assertDp(DayWidth * 42, left("bar:tomatoes:transplant") - left("bar:tomatoes:indoor-start"))
        assertDp(DayWidth * 21, left("bar:tomatoes:indoor-start") - month("avr."))
        assertDp(DayWidth * 13, left("bar:garlic:plant") - month("oct."))
    }

    @Test
    fun theMonthAxisAndTheRowsScrollTogether() {
        showTomatoesAndGarlic()
        val before = left("bar:garlic:plant")

        compose.onNodeWithTag("line:garlic:plant").performTouchInput {
            val y = bottom - 6.dp.toPx()
            swipe(start = Offset(right - 1f, y), end = Offset(left + 1f, y))
        }
        compose.waitForIdle()

        assertNotEquals(before.value, left("bar:garlic:plant").value, 0.5f)
        assertDp(DayWidth * 13, left("bar:garlic:plant") - month("oct."))
        assertDp(DayWidth * 175, left("bar:garlic:plant") - left("bar:tomatoes:indoor-start"))
    }
}
