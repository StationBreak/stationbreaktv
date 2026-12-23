// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Early presses and the guide's tune when the lineup read fails, succeeds or mixes presses: one line each. */
class TuneEarlyPressesLogTest {
    private fun Rig.droppedReasons() = reports.filterIsInstance<TuneReport.PressDropped>().map { it.reason }

    @Test
    fun aFailedLineupReadClearsTheQueueAndEveryPressHasOneLine() =
        runTest {
            // The read made for the handed-on presses fails (reads 2 and 3 are the refresh and the presses'); the tune
            // that follows finds nothing queued, so it adds no dropped line.
            val r =
                coldLaunchWithEarlyPresses(listOf(0, 5), tuneAfter = 30, settle = 60) {
                    schedule.airingsFailOn = setOf(2, 3)
                }
            assertEquals(emptyList<String>(), r.droppedReasons())
            assertEquals(listOf("superseded", "failed"), r.earlyFlipLines())
        }

    @Test
    fun aLaterTuneAfterASuccessfulReadAddsNoLineForTheEarlyPresses() =
        runTest {
            // The presses were applied by a read that finished before the tune: they left their lines then, and the
            // tune finds none of them queued or logged (a fresh press later is its own press).
            val r = coldLaunchWithEarlyPresses(listOf(0, 5), tuneAfter = 30, settle = 60)
            assertEquals(emptyList<String>(), r.droppedReasons())
            assertEquals(2, r.earlyFlipLines().size)
        }

    @Test
    fun loggedAndAbsorbedEarlyPressesEachHaveExactlyOneLine() =
        runTest {
            // Taps at 0, 5, 5 and 10 s: the first and third waited out the settle (a line each), the second was
            // absorbed by the third (none of its own, dropped by the tune); the fourth is the tail (line: the tune).
            val r = coldLaunchWithEarlyPresses(listOf(0, 5, 0, 5), tuneAfter = 1, settle = 60)
            assertEquals(listOf("superseded-by-tune"), r.droppedReasons())
            assertEquals(listOf("superseded", "superseded", "superseded"), r.earlyFlipLines())
        }
}
