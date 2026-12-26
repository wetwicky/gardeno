package io.github.wetwicky.gardeno

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.wetwicky.gardeno.core.CropCatalog
import io.github.wetwicky.gardeno.core.CropId
import io.github.wetwicky.gardeno.core.DataSource
import io.github.wetwicky.gardeno.core.Fixtures
import io.github.wetwicky.gardeno.core.FrostDate
import io.github.wetwicky.gardeno.core.GardenService
import io.github.wetwicky.gardeno.core.IcsExport
import io.github.wetwicky.gardeno.core.NearestStationFrostSource
import io.github.wetwicky.gardeno.core.SourceDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.MonthDay
import java.util.Locale
import java.util.UUID

/** Verifies English and French localization, fallback, locale-aware formatting/sorting, and RTL/pseudo-locale rendering. */
@RunWith(RobolectricTestRunner::class)
class LocalizationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun everyCropIdAndFlagResolvesToNonEmptyStringInEnAndFr() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        listOf(Locale.CANADA, Locale.CANADA_FRENCH).forEach { locale ->
            val ctx = base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocale(locale) })
            CropCatalog.crops.forEach { crop ->
                assertTrue(ctx.getString(cropNameRes(crop.id)).isNotBlank())
                if (crop.hasTip) assertTrue(ctx.getString(requireNotNull(cropTipRes(crop.id))).isNotBlank())
                if (crop.hasSuccessionAdvice) assertTrue(ctx.getString(requireNotNull(cropSuccessionRes(crop.id))).isNotBlank())
            }
        }
    }

    @Test
    @Config(qualifiers = "en-rCA")
    fun englishCatalogSortsCropsAlphabeticallyByLocalizedNameAndDisplaysEnglishMethods() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val sorted = sortCropsForLocale(CropCatalog.crops, base, Locale.CANADA)
        val ids = sorted.map { it.id.value }
        assertTrue(ids.indexOf("beets") < ids.indexOf("broccoli"))
        assertTrue(ids.indexOf("broccoli") < ids.indexOf("garlic"))
        assertTrue(ids.indexOf("garlic") < ids.indexOf("tomatoes"))
        assertTrue(ids.indexOf("tomatoes") < ids.indexOf("zucchini"))

        compose.setContent {
            MaterialTheme {
                CatalogScreen(
                    crops = CropCatalog.crops,
                    selectedCropIds = emptySet(),
                    onCropToggled = {},
                )
            }
        }
        compose.onNodeWithTag("crop:beets").assertIsDisplayed()
        compose.onNodeWithTag("crop:beets").assertTextContains("Beets", substring = true)
        compose.onNodeWithTag("crop:beets").assertTextContains("Direct sow", substring = true)
    }

    @Test
    @Config(qualifiers = "en-rCA")
    fun englishCalendarExplanationSheetAndIcsExportRenderInEnglish() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val service = GardenService().apply {
            select(CropId("tomatoes"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        val calendar = service.seasonCalendar(2026)

        val ics = requireNotNull(
            IcsExport.generate(calendar, UUID.fromString("00000000-0000-0000-0000-000000000001"), AndroidIcsTextProvider(base)),
        )
        assertTrue(ics.contains("PRODID:-//Gardeno//Planting Calendar//EN\r\n"))
        assertTrue(ics.contains("SUMMARY:Tomatoes — Transplant\r\n"))

        compose.setContent {
            MaterialTheme {
                CalendarScreen(
                    calendar = calendar,
                    lastFrost = FrostDate.Manual(MonthDay.of(4, 29)),
                    firstFrost = FrostDate.Manual(MonthDay.of(10, 14)),
                )
            }
        }
        compose.onNodeWithTag("calendar:season").assertTextContains("Season 2026")
        compose.onNodeWithTag("line:tomatoes:transplant:2026-06-03").performClick()
        compose.onNodeWithTag("explain:crop").assertTextContains("Tomatoes")
        compose.onNodeWithTag("explain:dates").assertTextContains("Transplant: June 3")
        compose.onNodeWithTag("explain:rule").assertTextContains("Last frost April 29 + 5 weeks")
        compose.onNodeWithTag("explain:source").assertTextContains("Tomatoes", substring = true)
    }

    @Test
    @Config(qualifiers = "en-rCA")
    fun englishAboutScreenDisplaysOglCanadaNotice() {
        val sources = listOf(
            SourceDates(DataSource.ECCC_NORMALS, consulted = LocalDate.of(2026, 1, 15)),
            SourceDates(DataSource.AAFC_FROST_GRID, consulted = LocalDate.of(2026, 1, 15)),
        )
        compose.setContent { MaterialTheme { AboutScreen(sources) } }
        compose.onNodeWithTag("credit:eccc-normals")
            .assertTextContains("Contains information licensed under the Open Government Licence – Canada.", substring = true)
    }

    @Test
    @Config(qualifiers = "de-rDE")
    fun unsupportedLocaleFallsBackToEnglishDefaultResources() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Catalog", base.getString(R.string.tab_catalog))
        assertEquals("Frost dates", base.getString(R.string.tab_frost_dates))
        assertEquals("Calendar", base.getString(R.string.tab_calendar))
    }

    @Test
    @Config(qualifiers = "en-rCA")
    fun englishFrostSuggestionFormatsDistanceWithDotDecimalSeparator() {
        val suggestion = NearestStationFrostSource(Fixtures.stations()).suggestAt(Fixtures.NEAR_DORVAL_LAT, Fixtures.NEAR_DORVAL_LON)!!
        val state = GardenUiState(
            crops = CropCatalog.crops,
            calendar = GardenService().seasonCalendar(2026),
            selectedCropIds = emptySet(),
            hasFrostData = true,
            suggestion = suggestion,
        )
        compose.setContent {
            MaterialTheme {
                FrostDatesScreen(
                    state = state,
                    onUseMyLocation = {},
                    onPlaceQuery = {},
                    onPlaceChosen = {},
                    onAcceptSuggestion = {},
                    onAcceptStationAlternative = {},
                    onTypedDates = { _, _ -> },
                )
            }
        }
        compose.onNodeWithTag("frost:suggestion-distance").assertTextContains("6.8", substring = true)
    }

    @Test
    @Config(qualifiers = "en-rXA")
    fun pseudoLocaleEnXaRendersMainScreensWithoutCrash() {
        val service = GardenService().apply {
            select(CropId("tomatoes"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        compose.setContent {
            MaterialTheme {
                CalendarScreen(
                    calendar = service.seasonCalendar(2026),
                    lastFrost = FrostDate.Manual(MonthDay.of(4, 29)),
                    firstFrost = FrostDate.Manual(MonthDay.of(10, 14)),
                )
            }
        }
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        compose.onNodeWithTag("line:tomatoes:transplant:2026-06-03").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ar-rXB")
    fun rtlPseudoLocaleArXbRendersMainScreensWithoutCrash() {
        val service = GardenService().apply {
            select(CropId("tomatoes"))
            setManualFrost(MonthDay.of(4, 29), MonthDay.of(10, 14))
        }
        compose.setContent {
            MaterialTheme {
                CalendarScreen(
                    calendar = service.seasonCalendar(2026),
                    lastFrost = FrostDate.Manual(MonthDay.of(4, 29)),
                    firstFrost = FrostDate.Manual(MonthDay.of(10, 14)),
                )
            }
        }
        compose.onNodeWithTag("screen:calendar").assertIsDisplayed()
        compose.onNodeWithTag("line:tomatoes:transplant:2026-06-03").assertIsDisplayed()
    }
}
