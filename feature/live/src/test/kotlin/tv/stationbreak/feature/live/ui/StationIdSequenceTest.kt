// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationIdSequenceTest {
    @Test
    fun aGapOfTwentySecondsOrMoreGetsTheSlate() {
        assertFalse(StationIdSequence.hasSlate(19_999L))
        assertTrue(StationIdSequence.hasSlate(20_000L))
    }

    @Test
    fun aShortGapIsTheIdentForAllOfIt() {
        assertEquals(IdLayers(1f, 0f, 0f), StationIdSequence.layersAt(0L, 12_000L))
        assertEquals(IdLayers(1f, 0f, 0f), StationIdSequence.layersAt(11_999L, 12_000L))
    }

    @Test
    fun aLongGapHoldsTheIdentThenCrossFadesOutIn300AndInIn500() {
        val gap = 120_000L
        assertEquals(IdLayers(1f, 0f, 0f), StationIdSequence.layersAt(7_700L, gap))
        val mid = StationIdSequence.layersAt(7_850L, gap)
        assertEquals(0.5f, mid.ident, 0.001f)
        assertEquals(0.3f, mid.slate, 0.001f)
        assertEquals(0f, StationIdSequence.layersAt(8_000L, gap).ident, 0f)
        val done = StationIdSequence.layersAt(8_200L, gap)
        assertEquals(1f, done.slate, 0f)
        assertEquals(1f, done.slateRise, 0f)
        assertEquals(IdLayers(0f, 1f, 1f), StationIdSequence.layersAt(60_000L, gap))
    }
}
