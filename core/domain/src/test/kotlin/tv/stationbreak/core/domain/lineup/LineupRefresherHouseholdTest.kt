// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.CanonicalId
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A saved hide or move of the household (#991) leaves the lineup behind, and the refresher plans it again. Nothing here
 * waits for a time to pass: each plan is waited for, and a change of nothing is shown by the store's own signal (what
 * the refresher listens to) not firing, read in order after the two changes that do.
 */
class LineupRefresherHouseholdTest {
    private val raw = CountingLibrary().apply { seed(fillingLibrary()) }
    private val overrides = InMemoryHouseholdOverrideStore()
    private val library = HouseholdOverlay(raw, overrides)
    private val job = Job()
    private val scope = CoroutineScope(job)
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(RecordingStore(), library, clock, { 0 }, {}, TestCatalog)
    private val title = CanonicalId.parse("1".repeat(32))

    init {
        runBlocking { raw.delegate.useAccount(ACCOUNT) }
        LineupRefresher(service, library, {
            LIBRARIES
        }, SyncActivity { MutableStateFlow(false) }, NO_CHANGES, householdChanges = overrides.changes) {}
            .start(scope)
    }

    @AfterTest
    fun stop() = job.cancel()

    private val reads get() = raw.snapshotCutoffs.size

    private suspend fun until(condition: () -> Boolean) = withTimeout(10_000L) { while (!condition()) delay(10) }

    // The read count once the plan in flight has finished: at least one read, and none new for a quiet spell.
    private suspend fun settledReads(): Int {
        until { reads >= 1 }
        var seen = reads
        var quiet = 0
        while (quiet < QUIET_POLLS) {
            delay(10)
            if (reads == seen) {
                quiet++
            } else {
                seen = reads
                quiet = 0
            }
        }
        return seen
    }

    @Test
    fun aHideOrAMovePlansTheLineupAgainAndAChangeOfNothingDoesNot() =
        runBlocking<Unit> {
            val signals = CopyOnWriteArrayList<LibraryAccount>()
            val listener = launch(start = CoroutineStart.UNDISPATCHED) { overrides.changes.collect { signals += it } }
            val first = settledReads()

            overrides.unhide(ACCOUNT, title)
            overrides.hide(ACCOUNT, title)
            until { reads > first }
            val second = settledReads()
            overrides.moveToBand(ACCOUNT, title, NumberBand.Kids)
            until { reads > second }
            until { signals.size >= 2 }
            listener.cancel()
            assertEquals(listOf(ACCOUNT, ACCOUNT), signals.toList(), "the change of nothing signalled nothing")
        }

    private companion object {
        const val QUIET_POLLS = 20
    }
}
