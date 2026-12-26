package io.github.wetwicky.gardeno

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A garden.json that cannot be read, for example cut short by a crash during an older write. */
class UnreadableGardenApp : FixtureGardenApp() {
    override fun onCreate() {
        super.onCreate()
        gardenFile().apply { parentFile!!.mkdirs() }.writeText("{ not json")
    }
}

/** ADR 0004: an unreadable garden.json gives an empty garden and a message instead of a crash. */
@RunWith(AndroidJUnit4::class)
@Config(application = UnreadableGardenApp::class, qualifiers = "fr-rCA")
class GardenResetTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun anUnreadableGardenStartsEmptyOnTheCatalogWithTheResetMessage() {
        compose.onNodeWithTag("message:garden-reset").assertIsDisplayed().assertTextEquals(
            "Les données enregistrées du jardin n'ont pas pu être lues. Vos cultures et vos dates de gel sont à choisir de nouveau.",
        )
        compose.onNodeWithTag("screen:catalog").assertIsDisplayed()
    }
}

/** No message when the garden was read normally. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class GardenNotResetTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun aNormalStartShowsNoResetMessage() {
        compose.onNodeWithTag("message:garden-reset").assertDoesNotExist()
    }
}
