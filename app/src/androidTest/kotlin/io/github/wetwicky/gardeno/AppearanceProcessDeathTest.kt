package io.github.wetwicky.gardeno

import android.content.Context
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/** Run the whole class with Android Test Orchestrator so each test has a fresh app process. */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class AppearanceProcessDeathTest {
    @get:Rule
    val compose = createEmptyComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun test1_selectCozy() {
        context.getSharedPreferences("app-settings", Context.MODE_PRIVATE).edit().clear().commit()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("action:settings").performClick()
            compose.onNodeWithTag("appearance:cozy").performClick()
        }
    }

    @Test
    fun test2_afterProcessDeathCozyRemainsSelected() {
        assertEquals("COZY", context.getSharedPreferences("app-settings", Context.MODE_PRIVATE).getString("map-appearance", null))
        assertEquals(MapAppearance.COZY, AppPreferences(context).mapAppearance())
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("action:settings").performClick()
            compose.onNodeWithTag("appearance:cozy").assertIsSelected()
        }
    }
}
