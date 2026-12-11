// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.model.ItemId
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** #269: a run whose server clock is more than a day from the device's purges nothing; one that agrees purges. */
class ServerClockPurgeTest {
    private val rig = StayCurrentRig()
    private val both = SyncPlan(incremental = true, reconcile = true)

    @After
    fun close() = rig.close()

    private suspend fun anOldTombstoneAndTheRunDay() {
        rig.firstSyncDone()
        rig.repository.upsertItems(ALICE, MOVIES, stamp = null, rewalk = false, listOf(item("extra")))
        rig.repository.tombstone(ALICE, listOf(ItemId("extra")))
        rig.clock.instant += 10.days
        rig.repository.finishSync(ALICE)
        rig.clock.instant += 21.days
    }

    private suspend fun extraIsStored() = rig.repository.stored(ALICE).any { it.item.id.value == "extra" }

    @Test
    fun aServerClockADayAwayFromTheDeviceSkipsThePurgeAndAnAgreeingOneDoesNot() =
        runBlocking {
            anOldTombstoneAndTheRunDay()
            rig.server.fake.serverClockOffset = (-25).hours

            rig.runner.run(both)

            assertTrue(extraIsStored())
            assertEquals(PurgeOutcome.Skipped(PurgeSkip.ClockDisagreesWithServer), rig.runner.lastPurge)

            rig.server.fake.serverClockOffset = 2.hours
            rig.runner.run(both)

            assertFalse(extraIsStored())
            assertEquals(PurgeOutcome.Purged(tombstones = 1, versions = 0), rig.runner.lastPurge)
        }

    @Test
    fun noServerClockReadingStillPurges() =
        runBlocking {
            anOldTombstoneAndTheRunDay()

            rig.runner.run(both)

            assertFalse(extraIsStored())
            assertEquals(PurgeOutcome.Purged(tombstones = 1, versions = 0), rig.runner.lastPurge)
        }
}
