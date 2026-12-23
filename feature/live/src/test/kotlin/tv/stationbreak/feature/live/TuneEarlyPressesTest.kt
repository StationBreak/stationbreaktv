// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Early presses (made before the first sitting) handed on, then replaced by the guide's tune: one line per press. */
class TuneEarlyPressesTest {
    private fun Rig.supersededByTune(): List<TuneReport.PressDropped> {
        val dropped = reports.filterIsInstance<TuneReport.PressDropped>()
        return dropped.filter { it.reason == "superseded-by-tune" }
    }

    @Test
    fun earlyPressesThatWaitedOutTheSettleHaveTheirFlipLineAndNoDroppedLine() =
        runTest {
            // Three taps, each well past the settle after the one before: the first two have their flip line when the
            // sitting lands, the third (the tail) when the tune replaces it.
            val r = coldLaunchWithEarlyPresses(listOf(0, 5, 5), tuneAfter = 1, settle = 40)
            assertEquals(emptyList<TuneReport>(), r.supersededByTune())
            assertEquals(listOf("superseded", "superseded", "superseded"), r.earlyFlipLines())
        }

    @Test
    fun twoEqualEarlyPressesAreTwoPressesNotOne() =
        runTest {
            // Two taps in the same instant (equal direction and instant): the second is the tail and has its flip line;
            // the first was absorbed inside the settle, wrote none, and is dropped by the tune. Not both skipped.
            val r = coldLaunchWithEarlyPresses(listOf(0, 0), tuneAfter = 1, settle = 40)
            assertEquals(1, r.supersededByTune().size)
            assertEquals(listOf("superseded"), r.earlyFlipLines())
        }
}
