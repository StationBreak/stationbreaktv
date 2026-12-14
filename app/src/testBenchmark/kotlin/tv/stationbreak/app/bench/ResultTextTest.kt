// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // Sample channel counts; detekt skips only src/test.

package tv.stationbreak.app.bench

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.playback.PlayerEvent

class ResultTextTest {
    private fun delivered(
        mime: String?,
        channels: Int?,
        sink: Int?,
    ) = describeDelivered(PlayerEvent.AudioDelivered(mime, channels, sink, 1L))

    @Test
    fun theCodecIsTheMimeSubtypeWithNoDotsAndNoSlash() {
        assertEquals("true-hd 8ch (sink 6ch)", delivered("audio/true-hd", 8, 6))
        assertEquals("vnd-dts-hd 6ch (sink 6ch)", delivered("audio/vnd.dts.hd", 6, 6))
        assertEquals("raw 2ch (sink 2ch)", delivered("audio/raw", 2, 2))
    }

    @Test
    fun anUnknownValueIsAQuestionMark() {
        assertEquals("? ? (sink ?)", delivered(null, null, null))
    }
}
