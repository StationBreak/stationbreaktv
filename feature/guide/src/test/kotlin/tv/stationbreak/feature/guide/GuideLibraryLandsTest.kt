// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.LibraryStatus
import tv.stationbreak.core.domain.SyncState
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import kotlin.time.Instant

/**
 * The guide opened before the first library download shows nothing. The sync ends first, and the refresh that follows
 * rebuilds the days some seconds later (#1699), with no channel or number changed for the lineup watch to see. The
 * guide loads the grid again when days are kept, not when the sync ends.
 */
class GuideLibraryLandsTest : GuideRig() {
    private val syncing = LibraryStatus(SyncState.FirstSyncRunning(copied = 0, total = null), lastSuccess = null)
    private val synced = LibraryStatus(SyncState.Idle, lastSuccess = Instant.fromEpochMilliseconds(1_000))

    private fun emptyUntilTheDaysAreRebuilt() {
        val nothing = ScheduleWindow(emptyList(), complete = true)
        schedule.cachedAnswer = nothing
        schedule.asNeededAnswer = nothing
    }

    private fun theRebuiltDaysAreKept() {
        schedule.cachedAnswer = null
        schedule.asNeededAnswer = null
        fake.kept.tryEmit(Unit)
    }

    @Test
    fun anEmptyGuideStaysEmptyWhenTheSyncEndsAndShowsTheDaysOnceTheyAreKept() =
        guideTest { vm ->
            libraryStatus.value = syncing
            emptyUntilTheDaysAreRebuilt()
            vm.open(CH7)
            runCurrent()
            assertEquals(GuideState.Empty, vm.snapshot.value.state)

            // The sync ends: the days are not rebuilt yet (the refresh runs about 25 s), so there is nothing to show.
            libraryStatus.value = synced
            runCurrent()
            assertEquals(GuideState.Empty, vm.snapshot.value.state)

            theRebuiltDaysAreKept()
            runCurrent()

            assertTrue("the guide still shows nothing", vm.snapshot.value.state is GuideState.Ready)
        }

    // The first read found nothing, and days were kept before the guide showed that: the build reads them.
    @Test
    fun daysKeptAfterTheFirstReadAreNotMissed() =
        guideTest { vm ->
            schedule.cachedAnswer = ScheduleWindow(emptyList(), complete = true)
            vm.open(CH7)
            runCurrent()

            assertTrue("the guide shows nothing", vm.snapshot.value.state is GuideState.Ready)
        }

    @Test
    fun daysKeptWhileChannelsAreManagedLoadTheGridWhenTheyClose() =
        guideTest { vm ->
            emptyUntilTheDaysAreRebuilt()
            vm.open(CH7)
            runCurrent()
            vm.channelsOpened()

            theRebuiltDaysAreKept()
            runCurrent()
            assertEquals(GuideState.Empty, vm.snapshot.value.state)
            vm.channelsClosed()
            runCurrent()

            assertTrue("the guide still shows nothing", vm.snapshot.value.state is GuideState.Ready)
        }

    @Test
    fun aGuideWithAGridIsNotReloadedWhenDaysAreKept() =
        guideTest { vm ->
            vm.open(CH7)
            runCurrent()
            val calls = schedule.calls

            fake.kept.tryEmit(Unit)
            runCurrent()

            assertEquals(calls, schedule.calls)
        }

    @Test
    fun theSnapshotSaysItIsFillingOnlyWhileTheFirstSyncRuns() =
        guideTest { vm ->
            libraryStatus.value = syncing
            vm.open(CH7)
            runCurrent()
            assertTrue(vm.snapshot.value.filling)

            libraryStatus.value = synced
            runCurrent()
            assertFalse(vm.snapshot.value.filling)
        }
}
