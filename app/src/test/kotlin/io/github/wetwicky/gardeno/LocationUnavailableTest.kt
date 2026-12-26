package io.github.wetwicky.gardeno

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** ADR 0003: when location is refused or unavailable, place search and typed dates remain usable. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class LocationUnavailableTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openFrostDates() {
        compose.onNodeWithTag("tab:frost-dates").performClick()
    }

    private fun node(tag: String) = compose.onNodeWithTag(tag).also {
        compose.onNodeWithTag("screen:frost-dates").performScrollToNode(hasTestTag(tag))
    }

    private fun assertTheRestOfTheScreenStillWorks() {
        node("frost:location-unavailable").assertIsDisplayed()
        node("field:place-search").assertIsDisplayed()
        node("field:last-frost").assertIsDisplayed()
        compose.onNodeWithTag("frost:suggestion-station").assertDoesNotExist()
    }

    @Test
    fun aRefusedLocationPermissionSaysSoAndKeepsPlaceSearchAndTypedDates() {
        node("action:use-location").performClick()
        compose.onNodeWithTag("frost:location-unavailable").assertDoesNotExist()
        compose.runOnIdle { answerThePermissionDialog(PackageManager.PERMISSION_DENIED) }

        assertTheRestOfTheScreenStillWorks()
    }

    @Test
    @Config(application = NoLocationGardenApp::class, qualifiers = "fr-rCA")
    fun aLocationThatCannotBeFoundSaysSoAndKeepsPlaceSearchAndTypedDates() {
        shadowOf(compose.activity.application).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)

        node("action:use-location").performClick()

        assertTheRestOfTheScreenStillWorks()
    }

    /** Robolectric shows no permission dialog: it records the request, and the test answers it as the gardener would. */
    @Suppress("DEPRECATION") // the platform callback is what ComponentActivity forwards to the Activity Result registry
    private fun answerThePermissionDialog(result: Int) {
        val request = shadowOf(compose.activity).lastRequestedPermission
        check(Manifest.permission.ACCESS_COARSE_LOCATION in request.requestedPermissions) { "no coarse location request" }
        compose.activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, intArrayOf(result))
    }
}
