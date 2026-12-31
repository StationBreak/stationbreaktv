// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.stan

import org.junit.Assert.assertEquals
import org.junit.Test

class StanBezelTest {
    @Test
    fun aStanOf180dpOrMoreGetsTheThinBezel() {
        assertEquals(StanBezel.Thin, StanBezel.forHeight(180f))
        assertEquals(StanBezel.Thin, StanBezel.forHeight(300f))
    }

    @Test
    fun aStanUnder180dpGetsTheBoldBezel() {
        assertEquals(StanBezel.Bold, StanBezel.forHeight(179.9f))
        assertEquals(StanBezel.Bold, StanBezel.forHeight(30f))
    }
}
