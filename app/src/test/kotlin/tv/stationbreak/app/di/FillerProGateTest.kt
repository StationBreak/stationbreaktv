// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.FakeProEntitlement

/** #1842: the filler gate the module hands the lineup service follows the viewer's Pro, read at each call. */
class FillerProGateTest {
    @Test
    fun theGateFollowsPro_atEachCall() {
        val pro = FakeProEntitlement(initial = false)
        val on = LineupModule.fillersOnWith(pro)

        assertFalse(on())
        pro.set(true)
        assertTrue(on())
        pro.set(false)
        assertFalse(on())
    }
}
