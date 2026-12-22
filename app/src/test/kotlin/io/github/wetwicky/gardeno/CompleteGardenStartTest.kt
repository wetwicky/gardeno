package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.Fixtures
import java.time.MonthDay
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A garden that already has crops and both frost dates when the app starts (what US-APP-05 will restore). */
class CompleteGardenApp : GardenApp() {
    override val container: AppContainer by lazy {
        AppContainer(Fixtures.stations(), Fixtures.places(), nearDorval).apply {
            gardenService.select(CropId("tomatoes"))
            gardenService.setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
    }
}

/** ADR 0010: crops and both frost dates start on the Calendrier, now that the screen exists (US-APP-04). */
@RunWith(AndroidJUnit4::class)
@Config(application = CompleteGardenApp::class)
class CompleteGardenStartTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun aColdStartWithACompleteGardenOpensTheCalendrier() {
        compose.onNodeWithTag("screen:calendrier").assertIsDisplayed()
        compose.onNodeWithTag("tab:calendrier").assertIsSelected()
        compose.onNodeWithTag("bar:tomatoes:transplant", useUnmergedTree = true).assertExists()
    }
}
