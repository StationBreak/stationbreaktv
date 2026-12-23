// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.RemoteKey

/** The Tune timings screen's numbers and keys (#553): the summary, the time words, the row order and the focus. */
class TuneTimingsTest {
    private fun flip(
        playingMs: Long?,
        firstFrameMs: Long? = playingMs?.let { it / 2 },
        outcome: FlipOutcome = FlipOutcome.Playing,
    ) = FlipTiming(firstFrameMs, playingMs, outcome, FlipRoute.Direct, null)

    private fun summaryOf(times: List<Long?>) = summarize(times.map { flip(it) })

    @Test
    fun anEmptyLogHasNothingToSummarise() {
        assertEquals(TuneSummary(0, null, null), summarize(emptyList()))
    }

    @Test
    fun oneFlipIsItsOwnMedianAndSlowest() {
        assertEquals(TuneSummary(1, 400, 400), summaryOf(listOf(400)))
    }

    @Test
    fun anOddCountTakesTheMiddleTimeWhateverTheOrder() {
        assertEquals(TuneSummary(3, 500, 900), summaryOf(listOf(900, 100, 500)))
    }

    @Test
    fun anEvenCountTakesTheMeanOfTheTwoInTheMiddle() {
        assertEquals(TuneSummary(4, 450, 900), summaryOf(listOf(900, 100, 500, 400)))
        assertEquals(TuneSummary(2, 150, 200), summaryOf(listOf(100, 200)))
    }

    @Test
    fun aFlipWithNoTimeIsKeptButNotTimed() {
        val failed = flip(null, outcome = FlipOutcome.Failed)
        val summary = summarize(listOf(flip(300), failed, flip(500), failed))
        assertEquals(TuneSummary(4, 400, 500), summary)
        assertEquals(TuneSummary(2, null, null), summarize(listOf(failed, failed)))
    }

    @Test
    fun aTimeBelowZeroIsNotKnownSoItIsLeftOut() {
        // The port gives null for these, but a stray -1 (the log's "not separate") must never skew the summary.
        assertEquals(TuneSummary(3, 400, 400), summaryOf(listOf(-1, 400, -1)))
    }

    @Test
    fun aZeroTimeIsAKnownTime() {
        assertEquals(TuneSummary(2, 100, 200), summaryOf(listOf(0, 200)))
    }

    @Test
    fun aFullLogOfFiftySummarisesAllOfThem() {
        val times = (1L..50L).map { it * 10 }
        val summary = summarize(times.map { flip(it) })
        assertEquals(TuneSummary(50, 255, 500), summary)
    }

    @Test
    fun theNewestComesFirst() {
        val a = flip(100)
        val b = flip(200)
        val c = flip(300)
        assertEquals(listOf(c, b, a), newestFirst(listOf(a, b, c)))
        assertEquals(emptyList<FlipTiming>(), newestFirst(emptyList()))
    }

    @Test
    fun aTimeReadsInMillisecondsUnderASecondAndInTenthsOfASecondAbove() {
        assertEquals("0 ms", formatMs(0))
        assertEquals("430 ms", formatMs(430))
        assertEquals("999 ms", formatMs(999))
        assertEquals("1.0 s", formatMs(1_000))
        assertEquals("1.8 s", formatMs(1_849))
        assertEquals("1.9 s", formatMs(1_850))
        assertEquals("12.3 s", formatMs(12_300))
    }

    @Test
    fun everyOutcomeHasItsOwnWords() {
        val words = FlipOutcome.entries.map { outcomeWords(it) }
        assertEquals(FlipOutcome.entries.size, words.toSet().size)
        assertEquals(R.string.tune_outcome_playing, outcomeWords(FlipOutcome.Playing))
        assertEquals(R.string.tune_outcome_slate, outcomeWords(FlipOutcome.Slate))
        assertEquals(R.string.tune_outcome_standin, outcomeWords(FlipOutcome.StandIn))
        assertEquals(R.string.tune_outcome_failed, outcomeWords(FlipOutcome.Failed))
        assertEquals(R.string.tune_outcome_superseded, outcomeWords(FlipOutcome.Superseded))
        assertEquals(R.string.tune_outcome_abandoned, outcomeWords(FlipOutcome.Abandoned))
        assertEquals(R.string.tune_outcome_other, outcomeWords(FlipOutcome.Other))
    }

    @Test
    fun everyRouteAndRetryHasItsOwnWords() {
        assertEquals(
            FlipRoute.entries.size,
            FlipRoute.entries
                .map { routeWords(it) }
                .toSet()
                .size,
        )
        assertEquals(
            FlipRetry.entries.size,
            FlipRetry.entries
                .map { retryWords(it) }
                .toSet()
                .size,
        )
        assertNotEquals(routeWords(FlipRoute.Direct), routeWords(FlipRoute.Stream))
    }

    @Test
    fun theListOpensOnTheNewestAndTheFocusStopsAtTheEnds() {
        assertEquals(TuneStep(0), tuneStep(0, 3, RemoteKey.Up))
        assertEquals(TuneStep(1), tuneStep(0, 3, RemoteKey.Down))
        assertEquals(TuneStep(2), tuneStep(2, 3, RemoteKey.Down))
        assertEquals(TuneStep(1), tuneStep(2, 3, RemoteKey.Up))
    }

    @Test
    fun anEmptyListKeepsTheFocusAtZero() {
        assertEquals(TuneStep(0), tuneStep(0, 0, RemoteKey.Down))
        assertEquals(TuneStep(0), tuneStep(0, 0, RemoteKey.Up))
    }

    @Test
    fun backClosesAndEveryOtherKeyDoesNothing() {
        assertEquals(TuneStep(1, close = true), tuneStep(1, 3, RemoteKey.Back))
        assertEquals(true, tuneStep(0, 0, RemoteKey.Back).close)
        for (key in listOf(RemoteKey.Select, RemoteKey.Left, RemoteKey.Right)) {
            assertEquals(TuneStep(1), tuneStep(1, 3, key))
        }
    }
}
