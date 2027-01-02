// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.StationBreakTheme

/** The Lineup changes screen as drawn (#991): its rows, what a screen reader hears, undo and the empty state. */
@RunWith(AndroidJUnit4::class)
class LineupChangesSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val hidden =
        ChangeRow("a".repeat(32), ChangeTitleKind.Series, ChangeWhat.Hidden, null, "Golden Girls", null)
    private val moved =
        ChangeRow("b".repeat(32), ChangeTitleKind.Movie, ChangeWhat.Moved, ChipBand.Kids, "Sky High", null)
    private val gone =
        ChangeRow("c".repeat(32), ChangeTitleKind.Gone, ChangeWhat.Explicit, null, null, null)

    private class Port(
        var list: ChangeList?,
        state: RebuildState = RebuildState.Pending,
    ) : LineupChangesPort {
        val undone = mutableListOf<ChangeRow>()
        val rebuilds = mutableListOf<String?>()
        val state = MutableStateFlow(state)

        override val rebuild: Flow<RebuildState> = this.state

        override suspend fun rebuild(pin: String?): RebuildReply {
            rebuilds += pin
            state.value = RebuildState.UpToDate
            return RebuildReply.Done
        }

        override suspend fun list(): ChangeList? = list

        override suspend fun undo(
            row: ChangeRow,
            pin: String?,
        ): ChipReply {
            undone += row
            list = list?.copy(rows = list!!.rows - row)
            return ChipReply.Saved
        }
    }

    private fun show(port: LineupChangesPort) {
        compose.setContent { StationBreakTheme { LineupChangesSheet(port, onDone = {}) } }
    }

    private fun isOffered() = runCatching { compose.onNodeWithTag(ChangesTags.REBUILD).assertIsEnabled() }.isSuccess

    private fun pressOnSheet(key: Key) {
        compose.onNodeWithTag(ChangesTags.SHEET).performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }

    private fun isDisplayed(tag: String) = runCatching { compose.onNodeWithTag(tag).assertIsDisplayed() }.isSuccess

    private fun awaitDisplayed(tag: String) {
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithTag(tag).assertIsDisplayed() }.isSuccess }
    }

    @Test
    fun eachRowSaysTheTitleTheActionAndUndoToATalkBackUser() {
        show(Port(ChangeList(listOf(hidden, moved, gone), fromPro = false)))
        awaitDisplayed(ChangesTags.row(0))
        compose
            .onNodeWithTag(ChangesTags.row(0))
            .assertContentDescriptionEquals("Golden Girls. Hidden · Whole series. Off the air. Undo. 1 of 3")
        compose
            .onNodeWithTag(ChangesTags.row(1))
            .assertContentDescriptionEquals("Sky High. Moved to Kids. Undo. 2 of 3")
        compose
            .onNodeWithTag(ChangesTags.row(2))
            .assertContentDescriptionEquals("A title that is no longer in your library. Marked explicit. Undo. 3 of 3")
    }

    @Test
    fun okOnARowUndoesIt() {
        val port = Port(ChangeList(listOf(hidden, moved), fromPro = false))
        show(port)
        awaitDisplayed(ChangesTags.row(0))
        compose.onNodeWithTag(ChangesTags.SHEET).performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitUntil(5_000) { port.undone.isNotEmpty() }
        assertEquals(listOf(hidden), port.undone)
    }

    @Test
    fun anEmptyListSaysSo() {
        show(Port(ChangeList(emptyList(), fromPro = false)))
        awaitDisplayed(ChangesTags.EMPTY)
    }

    // #1659: the list was held to about half the panel (3.5 rows) with the rest empty; it now runs down to the hints.
    @Test
    fun aLongListFillsThePanelDownToTheHints() {
        val rows =
            (0 until 30).map {
                val id = it.toString().padStart(32, '0')
                ChangeRow(id, ChangeTitleKind.Movie, ChangeWhat.Hidden, null, "Title $it", null)
            }
        show(Port(ChangeList(rows, fromPro = false)))
        awaitDisplayed(ChangesTags.row(0))
        val hintsTop =
            compose
                .onNodeWithTag(ChangesTags.HINTS)
                .fetchSemanticsNode()
                .boundsInRoot.top
        val shown = rows.indices.filter { isDisplayed(ChangesTags.row(it)) }
        val last = compose.onNodeWithTag(ChangesTags.row(shown.max())).fetchSemanticsNode().boundsInRoot
        assertTrue("the last row starts at ${last.top}, the hints at $hintsTop", hintsTop - last.top < 2 * last.height)
    }

    // #1659: a long title is cut with an ellipsis and leaves a gap before "Undo", not running into it.
    @Test
    fun aLongTitleLeavesAGapBeforeUndo() {
        val long = ChangeRow("d".repeat(32), ChangeTitleKind.Movie, ChangeWhat.Hidden, null, "Very ".repeat(40), null)
        show(Port(ChangeList(listOf(long), fromPro = false)))
        awaitDisplayed(ChangesTags.row(0))
        val name = compose.onNodeWithTag(ChangesTags.name(0), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val undo = compose.onNodeWithTag(ChangesTags.undo(0), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("name ends at ${name.right}, Undo starts at ${undo.left}", undo.left - name.right >= 8f)
    }

    // #1634: the rebuild action sits above the rows, says where it stands, and is dimmed when OK does nothing.
    @Test
    fun theRebuildActionSaysItsStateToATalkBackUser() {
        val port = Port(ChangeList(listOf(hidden), fromPro = false))
        show(port)
        awaitDisplayed(ChangesTags.REBUILD)
        val action = compose.onNodeWithTag(ChangesTags.REBUILD)
        action.assertIsEnabled()
        action.assertContentDescriptionEquals(
            "Rebuild rest of today. Apply your changes to today's guide now. What's on air keeps playing",
        )
        port.state.value = RebuildState.Running
        compose.waitForIdle()
        action.assertIsNotEnabled()
        action.assertContentDescriptionEquals("Rebuild rest of today. Rebuilding today's guide…")
        port.state.value = RebuildState.UpToDate
        compose.waitForIdle()
        action.assertIsNotEnabled()
        compose
            .onNodeWithTag(ChangesTags.REBUILD_STATUS, useUnmergedTree = true)
            .assertTextEquals("Today's guide already has your changes.")
    }

    // Up from the first row, then OK: the one rebuild goes out and the notice says it is done.
    @Test
    fun okOnTheRebuildActionRebuildsAndSaysSo() {
        val port = Port(ChangeList(listOf(hidden, moved), fromPro = false))
        show(port)
        awaitDisplayed(ChangesTags.row(0))
        // The action is on offer once the port's state has arrived.
        compose.waitUntil(5_000) { isOffered() }
        pressOnSheet(Key.DirectionUp)
        pressOnSheet(Key.DirectionCenter)
        compose.waitUntil(5_000) { port.rebuilds.isNotEmpty() }
        assertEquals(listOf<String?>(null), port.rebuilds)
        assertTrue(port.undone.isEmpty())
        awaitDisplayed(ChangesTags.NOTICE)
        compose.onNodeWithTag(ChangesTags.NOTICE).assertTextEquals("Today's guide is rebuilt.")
    }

    private fun assertOkOnTheRebuildActionDoesNothing(state: RebuildState) {
        val port = Port(ChangeList(listOf(hidden), fromPro = false), state)
        show(port)
        awaitDisplayed(ChangesTags.row(0))
        pressOnSheet(Key.DirectionUp)
        pressOnSheet(Key.DirectionCenter)
        compose.waitForIdle()
        assertTrue(port.rebuilds.isEmpty() && port.undone.isEmpty())
    }

    @Test
    fun okOnTheRebuildActionDoesNothingWhileItRuns() = assertOkOnTheRebuildActionDoesNothing(RebuildState.Running)

    @Test
    fun okOnTheRebuildActionDoesNothingWhenNothingWaits() = assertOkOnTheRebuildActionDoesNothing(RebuildState.UpToDate)

    // With no rows to undo the action is still there: the household may have just undone the last one.
    @Test
    fun theRebuildActionIsOfferedWithNoRows() {
        val port = Port(ChangeList(emptyList(), fromPro = false))
        show(port)
        awaitDisplayed(ChangesTags.EMPTY)
        pressOnSheet(Key.DirectionCenter)
        compose.waitUntil(5_000) { port.rebuilds.isNotEmpty() }
    }

    // The look, read from the pixels of what is drawn: amber (#FFB838) is the one focus colour, coral (#E8642C) none.
    // Drawn through the view, as PixelCopy (what captureToImage uses) is missing on the oldest emulator image.
    private fun count(
        tag: String,
        match: (Color) -> Boolean,
    ): Int {
        val box = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        var n = 0
        compose.runOnUiThread {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            for (y in box.top.toInt() until box.bottom.toInt().coerceAtMost(bitmap.height)) {
                for (x in box.left.toInt() until box.right.toInt().coerceAtMost(bitmap.width)) {
                    if (match(Color(bitmap.getPixel(x, y)))) n++
                }
            }
        }
        return n
    }

    private fun near(
        a: Color,
        b: Color,
    ) = kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue) < 0.12f

    private val amber = Color(0xFFFFB838)
    private val coral = Color(0xFFE8642C)

    @Test
    fun theUndoLabelIsAmberOnlyOnTheFocusedRow() {
        show(Port(ChangeList(listOf(hidden, moved), fromPro = false)))
        awaitDisplayed(ChangesTags.row(0))
        // The first row has the focus to start with.
        assertTrue("the focused row's Undo is amber", count(ChangesTags.undo(0)) { near(it, amber) } > 0)
        assertEquals("the other row's Undo is not", 0, count(ChangesTags.undo(1)) { near(it, amber) })
        pressOnSheet(Key.DirectionDown)
        assertEquals("a row that lost the focus is not", 0, count(ChangesTags.undo(0)) { near(it, amber) })
        assertTrue("the row that has it now is", count(ChangesTags.undo(1)) { near(it, amber) } > 0)
    }

    @Test
    fun noCoralIsDrawnOnTheSheetOnARowAtRebuildOrWhenEmpty() {
        val port = Port(ChangeList(listOf(hidden, moved), fromPro = true))
        show(port)
        awaitDisplayed(ChangesTags.row(0))
        assertEquals("on a row", 0, count(ChangesTags.SHEET) { near(it, coral) })
        pressOnSheet(Key.DirectionUp)
        assertEquals("on Rebuild", 0, count(ChangesTags.SHEET) { near(it, coral) })
        assertTrue("the focused row draws amber", count(ChangesTags.SHEET) { near(it, amber) } > 0)
    }

    @Test
    fun theEmptyListIsInTheSetLookToo() {
        show(Port(ChangeList(emptyList(), fromPro = false)))
        awaitDisplayed(ChangesTags.EMPTY)
        assertEquals(0, count(ChangesTags.SHEET) { near(it, coral) })
    }
}
