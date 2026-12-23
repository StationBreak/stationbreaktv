// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import tv.stationbreak.core.model.CanonicalId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/** A saved hide or move of the household (#991) leaves the lineup behind, and the refresher plans it again. */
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

    @Test
    fun aHideOrAMovePlansTheLineupAgainAndAChangeOfNothingDoesNot() =
        runBlocking<Unit> {
            until { reads >= 1 }
            delay(250)
            val first = reads
            overrides.unhide(ACCOUNT, title)
            delay(250)
            assertEquals(first, reads, "nothing changed: nothing planned")

            overrides.hide(ACCOUNT, title)
            until { reads > first }
            delay(250)
            val second = reads
            overrides.moveToBand(ACCOUNT, title, NumberBand.Kids)
            until { reads > second }
        }
}
