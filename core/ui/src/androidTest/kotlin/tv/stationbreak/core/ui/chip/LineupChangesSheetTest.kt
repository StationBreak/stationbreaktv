// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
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
    ) : LineupChangesPort {
        val undone = mutableListOf<ChangeRow>()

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

    private fun awaitDisplayed(tag: String) {
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithTag(tag).assertIsDisplayed() }.isSuccess }
    }

    @Test
    fun eachRowSaysTheTitleTheActionAndUndoToATalkBackUser() {
        show(Port(ChangeList(listOf(hidden, moved, gone), fromPro = false)))
        awaitDisplayed(ChangesTags.row(0))
        compose
            .onNodeWithTag(ChangesTags.row(0))
            .assertContentDescriptionEquals("Golden Girls. Hidden · Whole series. Undo. 1 of 3")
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
        val sheet = compose.onNodeWithTag(ChangesTags.SHEET).fetchSemanticsNode().boundsInRoot
        val lowest =
            rows.indices
                .filter { runCatching { compose.onNodeWithTag(ChangesTags.row(it)).assertIsDisplayed() }.isSuccess }
                .maxOf {
                    compose
                        .onNodeWithTag(ChangesTags.row(it))
                        .fetchSemanticsNode()
                        .boundsInRoot.bottom
                }
        assertTrue("rows end at $lowest of ${sheet.bottom}", lowest > sheet.top + 0.7f * sheet.height)
    }
}
