package io.github.wetwicky.gardeno

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf

/** Frost dates screen tests using the reference fixture and a fake location near Dorval. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class FrostDatesScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openFrostDates() {
        shadowOf(ApplicationProvider.getApplicationContext<GardenApp>()).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        compose.onNodeWithTag("tab:frost-dates").performClick()
    }

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
    }

    @Test
    fun noFrostDateIsUsedAtFirst() {
        node("frost:used-last").assertTextContains("aucune date choisie", substring = true)
    }

    @Test
    fun myLocationSuggestsTheTrudeauDatesWithStationStatisticAndPeriod() {
        node("action:use-location").performClick()

        node("frost:suggestion-station").assertTextContains("MONTREAL TRUDEAU (AIRPORT)", substring = true)
        node("frost:suggestion-distance").assertTextContains("Distance à vol d’oiseau : environ 6,8 km")
        node("frost:uncertainty-unavailable").assertTextContains("Marge d’erreur non disponible", substring = true)
        node("frost:suggestion-last").assertTextContains("Dernier gel : 29 avril — médiane 1947–2012")
        node("frost:suggestion-first").assertTextContains("Premier gel : 14 octobre — moyenne, normale 1991–2020")

        node("action:accept-suggestion").performClick()
        node("frost:used-last").assertTextContains("29 avril", substring = true)
        node("frost:used-first").assertTextContains("14 octobre", substring = true)
    }

    @Test
    fun confirmingAPlaceUsesItsStationDates() {
        node("field:place-search").performTextInput("ancienne lorette")
        node("place:F9").assertTextContains("L'Ancienne-Lorette — ville, L'Ancienne-Lorette (Capitale-Nationale)").performClick()

        node("frost:suggestion-station").assertTextContains("QUEBEC JEAN LESAGE (AIRPORT)", substring = true)
        node("action:accept-suggestion").performClick()
        node("frost:used-last").assertTextContains("11 mai", substring = true)
        node("frost:used-first").assertTextContains("5 octobre", substring = true)
    }

    @Test
    fun distantPlaceShowsAafcGridAndOffersTheStationAsAnAlternative() {
        node("field:place-search").performTextInput("Lieu Fictif")
        node("place:F8").performClick()

        node("frost:suggestion-grid").assertTextContains("Estimation AAFC : grille d’environ 10 km", substring = true)
        node("frost:suggestion-distance").assertTextContains("Distance à vol d’oiseau : environ 222,4 km")
        node("frost:uncertainty-unavailable").assertTextContains("AAFC ne publie pas de marge d’erreur", substring = true)
        node("frost:suggestion-last").assertTextContains("17 mai — moyenne, normale 1991–2020", substring = true)
        node("frost:suggestion-first").assertTextContains("2 octobre — moyenne, normale 1991–2020", substring = true)
        node("action:accept-station-alternative").assertIsDisplayed().performClick()
        node("frost:used-last").assertTextContains("20 mai", substring = true)
        node("frost:used-first").assertTextContains("20 septembre", substring = true)
    }

    @Test
    fun typedDatesWinOverTheSuggestion() {
        node("action:use-location").performClick()

        node("field:last-frost").performTextInput("02/05")
        node("field:first-frost").performTextInput("01/10")
        node("action:use-typed-dates").performClick()

        node("frost:used-last").assertTextContains("Dernier gel : 2 mai — date entrée")
        node("frost:used-first").assertTextContains("Premier gel : 1 octobre — date entrée")
    }

    @Test
    fun anImpossibleTypedDateIsRefusedAndChangesNothing() {
        node("field:last-frost").performTextInput("31/02")
        node("field:first-frost").performTextInput("14/10")
        node("action:use-typed-dates").performClick()

        node("frost:typed-error").assertIsDisplayed()
        node("frost:used-last").assertTextContains("aucune date choisie", substring = true)
    }
}
