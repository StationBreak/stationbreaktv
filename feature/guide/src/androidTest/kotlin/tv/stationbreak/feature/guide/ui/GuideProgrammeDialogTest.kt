// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.guide.CellKind
import tv.stationbreak.feature.guide.GuideCell
import tv.stationbreak.feature.guide.ProgrammeAction
import tv.stationbreak.feature.guide.ProgrammeRequest

/** The "Watch this now?" dialog (SPEC Q21): its rows, where focus starts, its place on the canvas, and its keys. */
@RunWith(AndroidJUnit4::class)
class GuideProgrammeDialogTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val chosen = mutableListOf<ProgrammeAction>()
    private var closed = 0

    private fun request(
        held: Boolean,
        start: Long,
        end: Long,
    ) = ProgrammeRequest(
        CH7,
        7,
        "Test Channel 7",
        null,
        GuideCell(start, end, CellKind.Program, "Last Train to Vesper", null, null),
        held,
    )

    private fun show(
        request: ProgrammeRequest,
        pro: Boolean,
        playNow: Boolean = true,
        startOver: Boolean = false,
    ) {
        compose.setContent {
            StationBreakTheme {
                Box(Modifier.requiredSize(960.dp, 540.dp)) {
                    GuideProgrammeDialog(
                        request,
                        nowMs = NOW,
                        pro = pro,
                        playNow = playNow,
                        startOver = startOver,
                        onChoose = { chosen += it },
                        onClose = { closed++ },
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun press(key: Key) {
        compose.onRoot().performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }

    private fun row(i: Int) = compose.onNodeWithTag(GuideTags.programmeRow(i))

    @Test
    fun aViewerWithoutProSeesTheProChipAndStartsOnWatchChannel() {
        show(request(held = false, start = NOW + HOUR, end = NOW + 2 * HOUR), pro = false)

        compose.onNodeWithText("Watch this now?").assertExists()
        compose.onAllNodesWithText("PRO", useUnmergedTree = true).assertCountEquals(1)
        row(0).assertIsNotSelected()
        row(1).assertIsSelected()

        press(Key.DirectionCenter)
        assertEquals(listOf(ProgrammeAction.WatchChannel), chosen)
    }

    @Test
    fun aProViewerHasNoChipAndStartsOnPlayNow() {
        show(request(held = false, start = NOW + HOUR, end = NOW + 2 * HOUR), pro = true)

        compose.onAllNodesWithText("PRO", useUnmergedTree = true).assertCountEquals(0)
        row(0).assertIsSelected()

        press(Key.DirectionCenter)
        assertEquals(listOf(ProgrammeAction.PlayNow), chosen)
    }

    @Test
    fun theHeldDialogIsTitledWithTheShowAndStartsOnWatch() {
        show(request(held = true, start = NOW - HOUR, end = NOW + HOUR), pro = false, startOver = true)

        compose.onNodeWithText("Watch this now?").assertDoesNotExist()
        compose.onAllNodesWithText("Last Train to Vesper", useUnmergedTree = true).assertCountEquals(2)
        row(0).assertIsSelected()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf(ProgrammeAction.StartOver), chosen)
    }

    @Test
    fun rowsAreFortySixDpHighOnAFourHundredDpList() {
        show(request(held = false, start = NOW + HOUR, end = NOW + 2 * HOUR), pro = true)

        for (i in 0..2) {
            val bounds = row(i).getBoundsInRoot()
            assertEquals("row $i width", 400f, bounds.width.value, 1f)
            assertEquals("row $i height", 46f, bounds.height.value, 1.5f)
            assertTrue("row $i left ${bounds.left}", bounds.left.value in 135f..137f)
        }
        // Pitch 52 dp: a 46 dp row and a 6 dp gap.
        assertEquals(52f, (row(1).getBoundsInRoot().top - row(0).getBoundsInRoot().top).value, 1f)
        // The card ends at 556 dp, clear of the Now Playing tube at 577 dp.
        assertTrue(row(2).getBoundsInRoot().right.value <= 556f)
    }

    @Test
    fun theFocusStopsAtTheEndsAndBackCloses() {
        show(request(held = false, start = NOW + HOUR, end = NOW + 2 * HOUR), pro = true)

        press(Key.DirectionUp)
        row(0).assertIsSelected()
        repeat(5) { press(Key.DirectionDown) }
        row(2).assertIsSelected()

        press(Key.Back)
        assertEquals(1, closed)
        assertTrue(chosen.isEmpty())
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
        const val HOUR = 3_600_000L
    }
}
