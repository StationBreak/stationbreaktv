// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // Scripted times and sample values; detekt skips only src/test.

package tv.stationbreak.app.bench

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.playback.PlayControl
import tv.stationbreak.core.playback.Route
import tv.stationbreak.core.playback.TuneResult

/** #355: the line says what reached the audio sink, and that never decides whether audio was heard. */
class PlaybackResultDeliveredTest {
    private fun result(watch: Watch = Watch(0, 0, 12_000)): PlaybackResult {
        val resolved = BenchTestData.resolved(Route.DIRECT_PLAY, null as MediaStreamInfo?)
        val played = TuneResult.Played(resolved, 300, 400, null, null, PlayControl.None)
        return PlaybackResult.from("video", played, watch, Route.DIRECT_PLAY, 30_000)
    }

    @Test
    fun theLineSaysWhatReachedTheSinkAndADashWhenNothingDid() {
        val delivered = Watch(0, 0, 12_000, "true-hd 8ch (sink 6ch)")
        val line = result(watch = delivered).toJsonLine()
        assertTrue(line, line.contains("\"audioDelivered\":\"true-hd 8ch (sink 6ch)\""))
        assertEquals("—", result().audioDelivered)
    }

    @Test
    fun whatWasDeliveredDoesNotDecideAudioOk() {
        // The clock is the only audio test there is (#355): the delivered format is a fact on the line, not a verdict.
        assertTrue(result(watch = Watch(0, 0, 12_000, "true-hd 8ch (sink 6ch)")).audioOk)
        assertFalse(result(watch = Watch(0, 0, 2_000, "true-hd 8ch (sink 6ch)")).audioOk)
    }
}
