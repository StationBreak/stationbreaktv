// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.playback.FailedAttempt
import tv.stationbreak.core.playback.LoadStats

/** The failed direct attempt and the channel number on the SBLIVE tune and flip lines (#417): numbers only. */
class TuneReportFailedAttemptTest {
    private val before = LoadStats(3, 40, 25, 512, "unknown", "0,98304", ioMs = 180)

    private fun tune(
        failed: FailedAttempt? = null,
        channel: Int? = null,
    ) = TuneReport.Tune(
        kind = TuneKind.Fresh,
        resolveMs = -1,
        firstFrameMs = 900,
        playingMs = 880,
        positionErrorMs = null,
        fallback = "loadFailed:ERROR_CODE_PARSING_CONTAINER_MALFORMED",
        lagMs = 0,
        route = "transcode",
        from = "direct",
        failedAttempt = failed,
        channel = channel,
    )

    @Test
    fun aTuneAfterAFailedDirectAttemptSaysWhatTheFailedFileCost() {
        val line = tune(FailedAttempt("mp4", before)).line()
        val fields = " failedContainer=mp4 failedLoads=3 failedOpensKb=0,98304 failedLoadKb=512 failedIoMs=180"
        assertTrue(line, line.contains(fields))
        assertTrue(line.contains("fallback=loadFailed:ERROR_CODE_PARSING_CONTAINER_MALFORMED"))
    }

    @Test
    fun aFailureBeforeAnyOpenStillNamesTheContainer() {
        val line = tune(FailedAttempt("mkv", null)).line()
        val fields = " failedContainer=mkv failedLoads=-1 failedOpensKb=-1 failedLoadKb=-1 failedIoMs=-1"
        assertTrue(line, line.contains(fields))
    }

    @Test
    fun aTuneThatDidNotFailHasNoFailedFields() {
        assertFalse(tune().line().contains("failed"))
    }

    @Test
    fun theChannelNumberIsOnTheTuneAndFlipLinesWhenKnown() {
        assertTrue(tune(channel = 7).line().endsWith(" ch=7"))
        val flip = TuneReport.Flip(300, 320, 200, 320, "playing", "direct", null, channel = 7).line()
        assertTrue(flip, flip.contains("outcome=playing ch=7 from=none"))
        assertFalse(tune().line().contains(" ch="))
        assertFalse(TuneReport.Flip(300, 320, 200, 320, "playing", "direct", null).line().contains(" ch="))
    }

    @Test
    fun aFlipThatEndedWithoutAPictureCanNameTheChannelToo() {
        val timing = FlipTiming(kotlin.time.Instant.fromEpochMilliseconds(0), 200)
        val line = timing.ended("slate", kotlin.time.Instant.fromEpochMilliseconds(500), 12).line()
        assertEquals(1, Regex(" ch=12 ").findAll(line).count())
    }
}
