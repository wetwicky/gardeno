package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * US-APP-27: « À propos » credits the sources of the bundled data, with the dates of the files the app carries.
 * The Robolectric fixture says: consulted 15 January 2026; CTQ updated 1 October 2025; MAMH updated 10 January 2026.
 */
@RunWith(AndroidJUnit4::class)
class AboutScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openAbout() {
        compose.onNodeWithTag("action:a-propos").performClick()
    }

    private fun credit(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:a-propos").performScrollToNode(hasTestTag(tag))
    }

    @Test
    fun theEcccFrostNormalsAreCreditedUnderTheOpenGovernmentLicence() {
        credit("credit:eccc-normals")
            .assertTextContains("Environnement et Changement climatique Canada, Normales climatiques canadiennes 1991-2020", substring = true)
            .assertTextContains("https://climate.weather.gc.ca/climate_normals/index_f.html (consulté le 15 janvier 2026)", substring = true)
            .assertTextContains("Contient de l'information visée par la Licence du gouvernement ouvert – Canada", substring = true)
            .assertTextContains("https://ouvert.canada.ca/fr/licence-du-gouvernement-ouvert-canada", substring = true)
            .assertTextContains("pas seulement 1991-2020", substring = true)
    }

    @Test
    fun theCommissionDeToponymieIsCreditedWithItsUpdateAndConsultationDates() {
        credit("credit:ctq-toponymes")
            .assertTextContains("COMMISSION DE TOPONYMIE. Toponymes officiels", substring = true)
            .assertTextContains("mis à jour le 1er octobre 2025", substring = true)
            .assertTextContains("https://www.donneesquebec.ca/recherche/dataset/toponymes-officiels", substring = true)
            .assertTextContains("(consulté le 15 janvier 2026)", substring = true)
            .assertTextContains("CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/)", substring = true)
    }

    @Test
    fun theMamhIsCreditedWithItsUpdateAndConsultationDates() {
        credit("credit:mamh-municipalites")
            .assertTextContains("MINISTÈRE DES AFFAIRES MUNICIPALES ET DE L'HABITATION. Répertoire des municipalités du Québec", substring = true)
            .assertTextContains("mis à jour le 10 janvier 2026", substring = true)
            .assertTextContains("https://www.donneesquebec.ca/recherche/dataset/repertoire-des-municipalites-du-quebec", substring = true)
            .assertTextContains("(consulté le 15 janvier 2026)", substring = true)
            .assertTextContains("CC BY 4.0", substring = true)
    }

    @Test
    fun theScreenSaysTheDataIsModifiedAndNotEndorsed() {
        credit("about:disclaimer")
            .assertTextContains("Données filtrées, jointes et converties par gardeno; elles ne sont pas officielles.", substring = true)
            .assertTextContains("n'approuvent ni ne parrainent gardeno", substring = true)
    }

    @Test
    fun backReturnsToTheStartDestination() {
        compose.onNodeWithTag("screen:a-propos").assertIsDisplayed()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithTag("screen:catalogue").assertIsDisplayed()
    }
}
