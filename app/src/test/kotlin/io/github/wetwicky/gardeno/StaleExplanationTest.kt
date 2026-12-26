package io.github.wetwicky.gardeno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.FrostDate
import io.github.wetwicky.gardeno.core.GardenService
import java.time.MonthDay
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Opening an explanation for a line that no longer exists shows no sheet and stays closed. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class StaleExplanationTest {
    @get:Rule
    val compose = createComposeRule()

    private fun garden(vararg crops: String) = GardenService().apply {
        crops.forEach { select(CropId(it)) }
        setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
    }

    private fun line(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).also {
        compose.onNodeWithTag("screen:calendar").performScrollToNode(hasTestTag(tag))
    }

    @Test
    fun aSavedOpenLineThatNoLongerExistsShowsNoSheetAndStaysClosed() {
        val withTomatoes = garden("tomatoes", "garlic")
        val withoutTomatoes = garden("garlic")
        var service by mutableStateOf(withTomatoes)
        compose.setContent {
            CalendarScreen(
                calendar = service.seasonCalendar(2026),
                lastFrost = FrostDate.Manual(MonthDay.of(4, 29)),
                firstFrost = FrostDate.Manual(MonthDay.of(10, 14)),
            )
        }

        line("line:tomatoes:transplant").performClick()
        compose.onNodeWithTag("explain:dates").assertTextEquals("Repiquage : le 3 juin")

        service = withoutTomatoes
        compose.waitForIdle()
        compose.onNodeWithTag("explain:dates").assertDoesNotExist()

        service = withTomatoes
        compose.waitForIdle()
        line("line:tomatoes:transplant").assertIsDisplayed()
        compose.onNodeWithTag("explain:dates").assertDoesNotExist()
    }
}
