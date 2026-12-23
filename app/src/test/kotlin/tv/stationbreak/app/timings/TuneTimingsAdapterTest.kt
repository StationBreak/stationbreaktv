// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.timings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.ui.timings.FlipOutcome
import tv.stationbreak.core.ui.timings.FlipRetry
import tv.stationbreak.core.ui.timings.FlipRoute
import tv.stationbreak.core.ui.timings.FlipTiming
import tv.stationbreak.feature.live.RecentFlips
import tv.stationbreak.feature.live.TuneReport

/** The Tune timings port over a flip record: names map one to one, an unknown time is null, and only numbers pass. */
class TuneTimingsAdapterTest {
    private fun flip(
        outcome: String = "playing",
        firstFrameMs: Long? = 300,
        playingMs: Long? = 400,
        route: String? = "direct",
        fallback: String? = null,
    ) = TuneReport.Flip(firstFrameMs, playingMs, 400, 400, outcome, route, fallback)

    @Test
    fun everyOutcomeNameMapsAndAnUnknownOneIsOther() {
        val names = listOf("playing", "slate", "standin", "failed", "superseded", "abandoned")
        assertEquals(
            listOf(
                FlipOutcome.Playing,
                FlipOutcome.Slate,
                FlipOutcome.StandIn,
                FlipOutcome.Failed,
                FlipOutcome.Superseded,
                FlipOutcome.Abandoned,
            ),
            names.map { timingOf(flip(outcome = it)).outcome },
        )
        assertEquals(FlipOutcome.Other, timingOf(flip(outcome = "something-new")).outcome)
        // Each of the screen's outcomes but the catch-all is a name the flip log writes.
        assertEquals(FlipOutcome.entries.size - 1, names.size)
    }

    @Test
    fun routesMapAndAnythingElseIsNone() {
        assertEquals(FlipRoute.Direct, timingOf(flip(route = "direct")).route)
        assertEquals(FlipRoute.Stream, timingOf(flip(route = "stream")).route)
        assertEquals(FlipRoute.Transcode, timingOf(flip(route = "transcode")).route)
        assertEquals(null, timingOf(flip(route = null)).route)
        assertEquals(null, timingOf(flip(route = "none")).route)
    }

    @Test
    fun aRetryIsReadFromTheFixedStartOfTheFallbackNameAndNeverItsDiagnostic() {
        assertEquals(null, timingOf(flip(fallback = null)).retry)
        assertEquals(FlipRetry.SeekMiss, timingOf(flip(fallback = "seekMiss")).retry)
        assertEquals(FlipRetry.LoadFailed, timingOf(flip(fallback = "loadFailed")).retry)
        assertEquals(FlipRetry.LoadFailed, timingOf(flip(fallback = "loadFailed:Some_Diagnostic")).retry)
        assertEquals(null, timingOf(flip(fallback = "loadFailedish")).retry)
    }

    @Test
    fun aTimeThatIsNotKnownIsNullWhateverWayTheFlipSaysSo() {
        val unknown = timingOf(flip("failed", firstFrameMs = null, playingMs = null, route = null))
        assertEquals(FlipTiming(null, null, FlipOutcome.Failed, null, null), unknown)
        val notSeparate = timingOf(flip(firstFrameMs = TuneReport.NOT_SEPARATE, playingMs = TuneReport.NOT_SEPARATE))
        assertEquals(null, notSeparate.firstFrameMs)
        assertEquals(null, notSeparate.playingMs)
        // A real zero stays a zero.
        val zero = timingOf(flip(firstFrameMs = 0, playingMs = 0))
        assertEquals(0L, zero.firstFrameMs)
        assertEquals(0L, zero.playingMs)
    }

    @Test
    fun aFlipMapsToItsNumbers() {
        assertEquals(
            FlipTiming(300, 400, FlipOutcome.Playing, FlipRoute.Direct, null),
            timingOf(flip()),
        )
    }

    @Test
    fun withNoChannelRunningThereAreNoTimings() {
        val adapter = TuneTimingsAdapter(RecentFlips())
        assertTrue(adapter.recent().isEmpty())
    }
}
