// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.StationBreakTheme

/** The Hide or move sheet in the Set look (SPEC Q24, #1985): the Settings panel, Set rows and the PRO chip. */
@RunWith(AndroidJUnit4::class)
class TitleChipSheetUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val subject = ChipSubject("item", null, "Last Train to Vesper", null)

    private fun show(rows: List<ChipRow>) {
        val menu = ChipMenu(ChipState.Normal, null, rows, listOf(ChipBand.Kids))
        val port =
            object : TitleChipPort {
                override suspend fun offer(subject: ChipSubject) =
                    ChipOffer(listOf(ChipScope.Item), mapOf(ChipScope.Item to menu), ChipScope.Item)

                override suspend fun apply(
                    subject: ChipSubject,
                    scope: ChipScope,
                    action: ChipDo,
                    pin: String?,
                ) = ChipReply.Saved

                override val marks = emptyFlow<Map<String, ChipMark>>()
            }
        compose.setContent {
            StationBreakTheme {
                // The design canvas, so the emulator's own window size cannot squeeze the rows.
                Box(Modifier.requiredSize(CANVAS_WIDTH_DP.dp, CANVAS_HEIGHT_DP.dp)) {
                    TitleChipSheet(port, subject, onDone = {}, onSeePro = {})
                }
            }
        }
    }

    @Test
    fun theMenuIsTheSettingsPanelWithSetRowsAndSubLines() {
        show(listOf(ChipRow.Hide, ChipRow.MoveToBand, ChipRow.MarkExplicit))
        compose.waitUntil(TIMEOUT_MS) { hasRows() }

        compose.onNodeWithText("Last Train to Vesper").assertIsDisplayed()
        compose.onNodeWithText("HIDE OR MOVE").assertIsDisplayed()
        compose.onNodeWithText("Takes it out of your lineup", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(ChipTags.row(0)).assertIsSelected()
        val sheet = compose.onNodeWithTag(ChipTags.SHEET).getBoundsInRoot()
        assertTrue("sheet width ${sheet.width.value}", sheet.width.value >= SetSheet.Width.value)
        for (i in 0..2) {
            val row = compose.onNodeWithTag(ChipTags.row(i)).getBoundsInRoot()
            assertTrue("row $i height ${row.height.value}", row.height.value >= MIN_ROW_DP)
        }
    }

    @Test
    fun aFreeViewersProRowsShowThePROChip() {
        show(listOf(ChipRow.Hide, ChipRow.MoveToBandPro, ChipRow.MarkExplicitPro))
        compose.waitUntil(TIMEOUT_MS) { hasRows() }

        compose.onAllNodesWithText("PRO", useUnmergedTree = true).assertCountEquals(2)
    }

    private fun hasRows() = compose.onAllNodesWithTag(ChipTags.row(0)).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val MIN_ROW_DP = 46f
        const val CANVAS_WIDTH_DP = 960
        const val CANVAS_HEIGHT_DP = 540
    }
}
