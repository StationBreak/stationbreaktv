// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StationIdTimelineTest {
    private val long = StationIdTimeline(durationMs = 10_000L, reduced = false)

    @Test
    fun nothingShowsAtTheStartAndEverythingIsInByTheEndOfTheIntro() {
        val start = long.at(0L)
        assertEquals(0f, start.rule, 0f)
        assertEquals(0f, start.eyebrow, 0f)
        assertEquals(0f, start.kicker, 0f)
        assertEquals(1f, start.content, 0f)
        val held = long.at(2_100L)
        listOf(held.rule, held.eyebrow, held.mark, held.name, held.chip, held.bug, held.kicker).forEach {
            assertEquals(1f, it, 0f)
        }
    }

    @Test
    fun eachPartStartsAtItsOwnTimeInTheLockedOrder() {
        // 450 ms: the rule is done and the eyebrow is part way; the mark has just begun, the name has not.
        val at450 = long.at(450L)
        assertEquals(1f, at450.rule, 0f)
        assertEquals(0.4f, at450.eyebrow, 0.001f)
        assertEquals(0.1428f, at450.mark, 0.001f)
        assertEquals(0f, at450.name, 0f)
        // 1,400 ms: the chip and the bug are in and the kicker is only starting.
        val at1400 = long.at(1_400L)
        assertEquals(1f, at1400.chip, 0f)
        assertEquals(1f, at1400.bug, 0f)
        assertEquals(0f, at1400.kicker, 0f)
        assertTrue(long.at(1_750L).kicker in 0.4f..0.6f)
    }

    @Test
    fun theProgressLineComesInAfterTheIntroAndFillsAcrossTheHold() {
        assertEquals(0f, long.at(2_100L).progress, 0f)
        assertEquals(1f, long.at(2_600L).progress, 0f)
        // The hold is 2.1 s to 8.7 s (the content leaves over the last 1.3 s of 10 s).
        assertEquals(0f, long.at(2_100L).fill, 0f)
        assertEquals(0.5f, long.at(5_400L).fill, 0.001f)
        assertEquals(1f, long.at(8_700L).fill, 0f)
    }

    @Test
    fun theContentLeavesOverTheLastSecondThenTheGroundGoesToInk() {
        assertEquals(1f, long.at(8_700L).content, 0f)
        assertEquals(0.5f, long.at(9_200L).content, 0.001f)
        assertEquals(0f, long.at(9_700L).content, 0f)
        assertEquals(0f, long.at(9_700L).ground, 0f)
        assertEquals(0.5f, long.at(9_850L).ground, 0.001f)
        assertEquals(1f, long.at(10_000L).ground, 0f)
    }

    @Test
    fun aSlotUnderEightSecondsHasAShortIntroAndNoProgressLine() {
        val short = StationIdTimeline(durationMs = 7_900L, reduced = false)
        val done = short.at(900L)
        listOf(done.rule, done.eyebrow, done.mark, done.name, done.chip, done.kicker).forEach {
            assertEquals(1f, it, 0f)
        }
        assertEquals(0f, short.at(7_000L).progress, 0f)
        assertEquals(0f, short.at(7_000L).fill, 0f)
    }

    @Test
    fun reducedMotionFadesInAndOutIn300MsWithNoProgressLine() {
        val reduced = StationIdTimeline(durationMs = 10_000L, reduced = true)
        val half = reduced.at(150L)
        listOf(half.rule, half.eyebrow, half.mark, half.name, half.chip, half.kicker).forEach {
            assertEquals(0.5f, it, 0.001f)
        }
        assertEquals(1f, reduced.at(300L).name, 0f)
        assertEquals(0f, reduced.at(5_000L).progress, 0f)
        assertEquals(0.5f, reduced.at(9_850L).content, 0.001f)
        assertEquals(0f, reduced.at(10_000L).content, 0f)
        assertEquals(0f, reduced.at(10_000L).ground, 0f)
    }

    @Test
    fun aBumperThatHandsOverToTheSlateDoesNotLeaveByItself() {
        val opening = StationIdTimeline(durationMs = StationIdSequence.IDENT_MS, reduced = false, closing = false)
        val end = opening.at(StationIdSequence.IDENT_MS)
        assertEquals(1f, end.content, 0f)
        assertEquals(0f, end.ground, 0f)
        assertEquals(0f, end.progress, 0f)
    }

    @Test
    fun theFirstBeatGivesWayToTheSecondInTheMiddleOfAFullBreak() {
        val full = StationIdTimeline(durationMs = 15_000L, reduced = false)

        assertEquals(1f, full.at(6_600L).first, 0f)
        assertEquals(0f, full.at(6_600L).second, 0f)
        assertEquals(0.5f, full.at(6_850L).first, 0.001f)
        assertEquals(0f, full.at(7_000L).first, 0f)
        assertEquals(0f, full.at(7_000L).second, 0f)
        assertEquals(1f, full.at(7_450L).second, 0f)
        assertEquals(1f, full.at(14_000L).second, 0f)
    }

    @Test
    fun aShortBreakAReducedOneAndALongGapsIdentNeverSwap() {
        val noSwap =
            listOf(
                StationIdTimeline(durationMs = 7_000L, reduced = false),
                StationIdTimeline(durationMs = 15_000L, reduced = true),
                StationIdTimeline(durationMs = 8_000L, reduced = false, closing = false),
            )

        noSwap.forEach { timeline ->
            assertEquals(1f, timeline.at(7_200L).first, 0f)
            assertEquals(0f, timeline.at(7_200L).second, 0f)
        }
    }

    @Test
    fun theDotBreathesAndTheHighlightLapsOnlyWhileTheAmbientLifeRuns() {
        assertEquals(1f, StationIdTimeline.dotPulse(1_000L), 0f)
        assertEquals(0.5f, StationIdTimeline.dotPulse(2_200L), 0.001f)
        assertEquals(1f, StationIdTimeline.dotPulse(2_200L + 400L), 0.001f)
        assertEquals(0f, StationIdTimeline.dotPulse(2_200L + 1_200L), 0.001f)
        assertEquals(1f, StationIdTimeline.dotPulse(13_400L), 0f)
        assertEquals(NO_TRAVELER, StationIdTimeline.travelerAt(2_199L), 0f)
        assertEquals(0f, StationIdTimeline.travelerAt(2_200L), 0f)
        assertEquals(0.5f, StationIdTimeline.travelerAt(2_200L + 2_500L), 0.001f)
        assertEquals(0f, StationIdTimeline.travelerAt(2_200L + 5_000L), 0f)
        assertEquals(NO_TRAVELER, StationIdTimeline.travelerAt(13_400L), 0f)
    }

    @Test
    fun reducedMotionHasNoBreathNoHighlightAndNoSwap() {
        val frame = StationIdTimeline(durationMs = 15_000L, reduced = true).at(5_000L)

        assertEquals(1f, frame.dot, 0f)
        assertEquals(NO_TRAVELER, frame.traveler, 0f)
        assertEquals(0f, frame.second, 0f)
    }
}
