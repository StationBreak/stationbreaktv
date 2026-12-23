// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The Cap row (#1152, #1151): every option stays visible, the filled one is spoken, and an off row says it is off. */
@RunWith(AndroidJUnit4::class)
class CapRowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val options = listOf("Tots", "Kids", "Teens")

    private fun show(
        selected: Int?,
        enabled: Boolean,
        focused: Boolean = false,
    ) = compose.setContent {
        StationBreakTheme { CapRow("Cap", options, selected, focused, enabled, tag = "cap") }
    }

    @Test
    fun allThreeLabelsAreShownWhateverIsSelected() {
        show(selected = 1, enabled = true)

        options.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun theSelectedOptionIsSpokenAsTheState() {
        show(selected = 2, enabled = true)

        val state = compose.onNodeWithTag("cap").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Teens", state)
    }

    @Test
    fun anOffRowIsDimmedForAScreenReaderAndShowsNoSelection() {
        show(selected = null, enabled = false, focused = true)

        compose.onNodeWithTag("cap").assertIsNotEnabled()
        options.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        // A disabled row is never selected, whatever the screen says of focus.
        val selected = compose.onNodeWithTag("cap").fetchSemanticsNode().config[SemanticsProperties.Selected]
        assertEquals(false, selected)
    }

    @Test
    fun everyOptionIsOneLineInANarrowRow() {
        compose.setContent {
            StationBreakTheme {
                CapRow("Channels up to", options, 1, false, true, tag = "cap", modifier = Modifier.width(300.dp))
            }
        }

        val heights =
            options.map {
                compose
                    .onNodeWithText(it)
                    .fetchSemanticsNode()
                    .size.height
            }
        assertEquals("the options are one height, none wrapped: $heights", 1, heights.toSet().size)
    }

    @Test
    fun theLabelIsOneLineInTheSettingsSheet() { // #1320: "Channels up to" wrapped, leaving "to" alone
        compose.setContent {
            StationBreakTheme {
                CapRow(
                    "Channels up to",
                    options,
                    1,
                    false,
                    true,
                    tag = "cap",
                    modifier = Modifier.width(SheetMeasures.Width),
                    horizontalPadding = SheetMeasures.RowTextPadding,
                )
            }
        }

        val label =
            compose
                .onNodeWithText("Channels up to")
                .fetchSemanticsNode()
                .size.height
        val option =
            compose
                .onNodeWithText("Kids")
                .fetchSemanticsNode()
                .size.height
        // An option is one line plus its padding, so a label taller than it is on two lines.
        assertTrue("the label is one line: label $label px, option $option px", label <= option)
    }
}
