// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.itemOf
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program

/** #1215: the saved item starts loading before the listings read returns. */
class LiveChannelPrimeTest {
    @Test
    fun aSavedItemIsPrimedWhileTheListingsAreStillLoading() =
        runTest {
            val r = Rig(this)
            r.schedule.channel(CH7, 7, listOf(program(0, 60, 2)))
            r.schedule.onAirDelayMs = 5_000
            r.lastChannel.save(r.account, CH7, 7, itemOf(2))
            r.start()
            val prime =
                r.tune.calls
                    .filterIsInstance<Call.Prime>()
                    .single()
            assertEquals(itemOf(2), prime.item)
            assertTrue(prime.at < 5_000)
            assertTrue(r.tunes.isEmpty())
            r.at(5_000)
            assertTrue(r.tunes.first().at >= 5_000)
        }
}
