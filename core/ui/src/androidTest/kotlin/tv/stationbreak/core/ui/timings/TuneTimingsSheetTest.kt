// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.StationBreakTheme

/** The Tune timings screen as drawn (#553): opens, says when empty, lists the newest first, Back closes. */
@RunWith(AndroidJUnit4::class)
class TuneTimingsSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val oldest = FlipTiming(300, 400, FlipOutcome.Playing, FlipRoute.Direct, null)
    private val middle = FlipTiming(null, null, FlipOutcome.Failed, null, null)
    private val newest = FlipTiming(900, 1_800, FlipOutcome.Playing, FlipRoute.Transcode, FlipRetry.LoadFailed)

    private var done = 0

    private fun show(flips: List<FlipTiming>) {
        compose.setContent { StationBreakTheme { TuneTimingsSheet({ flips }, onDone = { done++ }) } }
    }

    private fun awaitDisplayed(tag: String) {
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithTag(tag).assertIsDisplayed() }.isSuccess }
    }

    @Test
    fun itOpensWithItsTitleAndTheNoteThatNothingLeavesTheTv() {
        show(emptyList())
        awaitDisplayed(TuneTimingsTags.SHEET)
        compose.onNodeWithTag(TuneTimingsTags.TITLE).assertTextEquals("Channel change times")
        compose
            .onNodeWithTag(TuneTimingsTags.NOTE)
            .assertTextEquals("Starts empty each time live TV starts. Nothing here leaves this TV.")
    }

    @Test
    fun anEmptyLogSaysSoAndHasNoSummary() {
        show(emptyList())
        awaitDisplayed(TuneTimingsTags.EMPTY)
        compose
            .onNodeWithTag(TuneTimingsTags.EMPTY)
            .assertTextEquals("No channel changes yet. They show up here as you change channel.")
        compose.onNodeWithTag(TuneTimingsTags.SUMMARY).assertDoesNotExist()
    }

    @Test
    fun theRowsListTheNewestFirstWithWhatAScreenReaderHears() {
        show(listOf(oldest, middle, newest))
        awaitDisplayed(TuneTimingsTags.row(0))
        compose
            .onNodeWithTag(TuneTimingsTags.SUMMARY)
            .assertTextEquals("Changes kept: 3 · Typical 1.1 s · Slowest 1.8 s")
        compose
            .onNodeWithTag(TuneTimingsTags.row(0))
            .assertContentDescriptionEquals(
                "Played · 1.8 s. First picture 900 ms · Converted by the server · " +
                    "Second try: first load failed. 1 of 3",
            )
        compose.onNodeWithTag(TuneTimingsTags.row(1)).assertContentDescriptionEquals("Did not play. 2 of 3")
        compose
            .onNodeWithTag(TuneTimingsTags.row(2))
            .assertContentDescriptionEquals("Played · 400 ms. First picture 300 ms · Played as stored. 3 of 3")
    }

    @Test
    fun backClosesIt() {
        show(listOf(oldest))
        awaitDisplayed(TuneTimingsTags.row(0))
        compose.onNodeWithTag(TuneTimingsTags.SHEET).performKeyInput { pressKey(Key.Back) }
        compose.waitUntil(5_000) { done > 0 }
        assertEquals(1, done)
    }

    @Test
    fun downMovesToTheNextRowAndOkDoesNotClose() {
        show(listOf(oldest, newest))
        awaitDisplayed(TuneTimingsTags.row(0))
        compose.onNodeWithTag(TuneTimingsTags.SHEET).performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionCenter)
        }
        compose.waitForIdle()
        assertEquals(0, done)
    }
}
