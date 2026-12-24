// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.LibraryStatus
import tv.stationbreak.core.domain.SyncState
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import kotlin.time.Instant

/**
 * The guide opened before the first library download shows nothing; when the sync ends the days are there, though no
 * channel or number changed, so the lineup watch sees nothing. The guide loads the grid again.
 */
class GuideLibraryLandsTest : GuideRig() {
    private val syncing = LibraryStatus(SyncState.FirstSyncRunning(copied = 0, total = null), lastSuccess = null)
    private val synced = LibraryStatus(SyncState.Idle, lastSuccess = Instant.fromEpochMilliseconds(1_000))

    private fun emptyUntilTheLibraryLands() {
        val nothing = ScheduleWindow(emptyList(), complete = true)
        schedule.cachedAnswer = nothing
        schedule.asNeededAnswer = nothing
    }

    private fun theDaysLand() {
        schedule.cachedAnswer = null
        schedule.asNeededAnswer = null
    }

    @Test
    fun anEmptyGuideShowsTheDaysWhenTheFirstSyncEnds() =
        guideTest { vm ->
            libraryStatus.value = syncing
            emptyUntilTheLibraryLands()
            vm.open(CH7)
            runCurrent()
            assertEquals(GuideState.Empty, vm.snapshot.value.state)

            theDaysLand()
            libraryStatus.value = synced
            runCurrent()

            assertTrue("the guide still shows nothing", vm.snapshot.value.state is GuideState.Ready)
        }

    @Test
    fun aGuideWithAGridIsNotReloadedWhenASyncEnds() =
        guideTest { vm ->
            libraryStatus.value = synced
            vm.open(CH7)
            runCurrent()
            val calls = schedule.calls

            libraryStatus.value = synced.copy(lastSuccess = Instant.fromEpochMilliseconds(2_000))
            runCurrent()

            assertEquals(calls, schedule.calls)
        }

    @Test
    fun aSyncThatFailsLeavesAnEmptyGuideAlone() =
        guideTest { vm ->
            libraryStatus.value = syncing
            emptyUntilTheLibraryLands()
            vm.open(CH7)
            runCurrent()
            val calls = schedule.calls

            libraryStatus.value = LibraryStatus(SyncState.NeverSynced, lastSuccess = null)
            runCurrent()

            assertEquals(calls, schedule.calls)
            assertEquals(GuideState.Empty, vm.snapshot.value.state)
        }
}
