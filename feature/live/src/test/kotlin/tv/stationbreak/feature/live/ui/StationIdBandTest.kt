// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class StationIdBandTest {
    @Test
    fun aChannelNumberIsInTheBandItsNumbersBelongTo() {
        assertEquals(StationIdBand.Tots, bandOf(10))
        assertEquals(StationIdBand.Kids, bandOf(40))
        assertEquals(StationIdBand.Teens, bandOf(70))
        assertEquals(StationIdBand.Adults, bandOf(120))
    }
}
