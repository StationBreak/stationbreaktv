// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    // Less than the sheet's 380 dp: its inner padding and edge line come off, so the row there is about 363 dp.
    private val sheetContentWidth = SheetMeasures.Width - 20.dp

    private fun showChannelsUpTo(width: Dp) =
        compose.setContent {
            StationBreakTheme {
                CapRow(
                    "Channels up to",
                    options,
                    1,
                    false,
                    true,
                    tag = "cap",
                    modifier = Modifier.width(width),
                    horizontalPadding = SheetMeasures.RowTextPadding,
                )
            }
        }

    private fun labelLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText("Channels up to")
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts.single()
    }

    /** #1320: "Channels up to" wrapped, leaving "to" alone. At the settings sheet's content width it is one line. */
    @Test
    fun theLabelIsOneWholeLineInTheSettingsSheet() {
        showChannelsUpTo(sheetContentWidth)

        assertEquals("one line", 1, labelLayout().lineCount)
        val layout = labelLayout()
        assertFalse(
            "not cut short: ${layout.size.width} px of ${layout.multiParagraph.intrinsics.maxIntrinsicWidth}",
            layout.hasVisualOverflow,
        )
    }

    /** Too narrow for the label and the options: the label stays one line (cut), and the options stay in the row. */
    @Test
    fun aNarrowRowCutsTheLabelNeverWrapsItAndKeepsTheOptionsInside() {
        showChannelsUpTo(300.dp)

        assertEquals("one line", 1, labelLayout().lineCount)
        val row =
            compose
                .onRoot()
                .fetchSemanticsNode()
                .size.width
        val right =
            compose
                .onNodeWithText("Teens")
                .fetchSemanticsNode()
                .boundsInRoot.right
        assertTrue("Teens ends at $right px inside a $row px row", right <= row)
    }
}
