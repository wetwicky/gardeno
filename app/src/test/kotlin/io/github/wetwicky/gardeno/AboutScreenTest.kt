package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.LinkAnnotation
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * About screen credits the bundled data sources with the consultation and update dates of the shipped files.
 * The Robolectric fixture says: consulted 15 January 2026; CTQ updated 1 October 2025; MAMH updated 10 January 2026.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class AboutScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openAbout() {
        compose.onNodeWithTag("action:about").performClick()
    }

    private fun credit(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:about").performScrollToNode(hasTestTag(tag))
    }

    // Expected attribution notices with the fixture consultation and update dates.
    @Test
    fun theEcccFrostNormalsAreCreditedUnderTheOpenGovernmentLicence() {
        credit("credit:eccc-normals").assertTextEquals(
            "Environnement et Changement climatique Canada, Normales climatiques canadiennes 1991-2020, " +
                "https://climate.weather.gc.ca/climate_normals/index_f.html (consulté le 15 janvier 2026). " +
                "Créé à partir de données d'Environnement et Changement climatique Canada. " +
                "Contient de l'information visée par la Licence du gouvernement ouvert – Canada " +
                "(https://ouvert.canada.ca/fr/licence-du-gouvernement-ouvert-canada). " +
                "Données modifiées par gardeno (extraction, conversion). " +
                "Les dates médianes et à 10 % couvrent toute la période d'observation de chaque station, pas seulement 1991-2020.",
        )
    }

    @Test
    fun theAafcGridIsCreditedWithItsDatasetsAndLicence() {
        credit("credit:aafc-frost-grid").assertTextContains("Agriculture et Agroalimentaire Canada", substring = true)
        credit("credit:aafc-frost-grid").assertTextContains("normales 1991–2020", substring = true)
        credit("credit:aafc-frost-grid").assertTextContains("consulté le 23 décembre 2026", substring = true)
        credit("credit:aafc-frost-grid").assertTextContains("Licence du gouvernement ouvert", substring = true)
    }

    @Test
    fun theCommissionDeToponymieIsCreditedWithItsUpdateAndConsultationDates() {
        credit("credit:ctq-toponymes").assertTextEquals(
            "COMMISSION DE TOPONYMIE. Toponymes officiels, [Jeu de données], dans Données Québec, 2016, mis à jour le 1 octobre 2025. " +
                "[https://www.donneesquebec.ca/recherche/dataset/toponymes-officiels], (consulté le 15 janvier 2026). " +
                "Contenu soumis à la licence CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/).",
        )
    }

    @Test
    fun theMamhIsCreditedWithItsUpdateAndConsultationDates() {
        credit("credit:mamh-municipalites").assertTextEquals(
            "MINISTÈRE DES AFFAIRES MUNICIPALES ET DE L'HABITATION. Répertoire des municipalités du Québec, [Jeu de données], " +
                "dans Données Québec, 2016, mis à jour le 10 janvier 2026. " +
                "[https://www.donneesquebec.ca/recherche/dataset/repertoire-des-municipalites-du-quebec], (consulté le 15 janvier 2026). " +
                "Contenu soumis à la licence CC BY 4.0.",
        )
    }

    @Test
    fun theScreenSaysTheDataIsModifiedAndNotEndorsed() {
        credit("about:disclaimer").assertTextEquals(
            "Données filtrées, jointes et converties par gardeno; elles ne sont pas officielles. " +
                "Données fournies « telles quelles », sans garantie. " +
                "Les organismes cités n'approuvent ni ne parrainent gardeno.",
        )
    }

    private fun linksIn(tag: String): List<String> =
        credit(tag).fetchSemanticsNode().config[SemanticsProperties.Text]
            .flatMap { it.getLinkAnnotations(0, it.length) }
            .map { (it.item as LinkAnnotation.Url).url }

    @Test
    fun theLicenceAndDatasetLinksOfEachCreditCanBeOpened() {
        assertEquals(
            listOf(
                "https://climate.weather.gc.ca/climate_normals/index_f.html",
                "https://ouvert.canada.ca/fr/licence-du-gouvernement-ouvert-canada",
            ),
            linksIn("credit:eccc-normals"),
        )
        assertEquals(
            listOf(
                "https://open.canada.ca/data/en/dataset/d316cd06-04ae-4275-917d-788ae75c1b2b",
                "https://open.canada.ca/data/en/dataset/4075eb76-af48-40fa-aedb-977fc863078d",
                "https://open.canada.ca/en/open-government-licence-canada",
            ),
            linksIn("credit:aafc-frost-grid"),
        )
        assertEquals(
            listOf(
                "https://www.donneesquebec.ca/recherche/dataset/toponymes-officiels",
                "https://creativecommons.org/licenses/by/4.0/",
            ),
            linksIn("credit:ctq-toponymes"),
        )
        assertEquals(
            listOf("https://www.donneesquebec.ca/recherche/dataset/repertoire-des-municipalites-du-quebec"),
            linksIn("credit:mamh-municipalites"),
        )
    }

    @Test
    fun backReturnsToTheStartDestination() {
        compose.onNodeWithTag("screen:about").assertIsDisplayed()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithTag("screen:catalog").assertIsDisplayed()
    }
}
