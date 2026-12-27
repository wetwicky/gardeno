package io.github.wetwicky.gardeno

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsToggleable
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The accessible name of a selection checkbox identifies the crop,
 * so a screen reader does not announce an unnamed checkbox. The whole row is the checkbox: one merged
 * semantics node, Role.Checkbox, whose text starts with the crop name, and no second toggleable node
 * inside it (a wired inner Checkbox would be an unnamed checkbox).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "fr-rCA")
class AccessibleNameTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun row(id: String) = compose.onNodeWithTag("crop:$id").also {
        compose.onNodeWithTag("screen:catalog").performScrollToNode(hasTestTag("crop:$id"))
    }

    private fun assertNoToggleableInside(id: String) =
        compose.onAllNodes(isToggleable() and hasAnyAncestor(hasTestTag("crop:$id"))).assertCountEquals(0)

    @Test
    fun theTomatoesRowIsOneCheckboxNamedTomatoes() {
        row("tomatoes").assertIsToggleable().assertTextContains("Tomates")
        assertEquals(Role.Checkbox, row("tomatoes").fetchSemanticsNode().config[SemanticsProperties.Role])
        assertNoToggleableInside("tomatoes")
    }

    @Test
    fun theLaitueRowIsOneCheckboxNamedLaitue() {
        row("lettuce").assertIsToggleable().assertTextContains("Laitue")
        assertEquals(Role.Checkbox, row("lettuce").fetchSemanticsNode().config[SemanticsProperties.Role])
        assertNoToggleableInside("lettuce")
    }
}
