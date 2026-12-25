// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.engine.lineup.LineupEdit
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleSnapshot
import java.util.Collections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The snapshots a day build reads are kept across lineup revisions and dropped when the library changes (#392), and a
 * build whose lineup revision has been replaced stops and hands its callers to the build that replaced it.
 */
class BuiltInScheduleSourceSnapshotTest {
    /** A library whose snapshot reads at a build's cut-off wait for [gate]; the refresh's read at [NOON] does not. */
    private class GatedLibrary(
        val inner: CountingLibrary,
    ) : LibraryRepository by inner {
        @Volatile var gate: CompletableDeferred<Unit>? = null
        val entered = CompletableDeferred<Unit>()

        override suspend fun ruleSnapshot(
            account: LibraryAccount,
            libraries: Set<ItemId>,
            cutoff: Instant,
        ): RuleSnapshot {
            val held = gate
            if (held != null && cutoff != NOON) {
                entered.complete(Unit)
                held.await()
            }
            return inner.ruleSnapshot(account, libraries, cutoff)
        }

        override suspend fun ruleSnapshots(
            account: LibraryAccount,
            selections: List<Set<ItemId>>,
            cutoff: Instant,
        ): List<RuleSnapshot> {
            val held = gate
            if (held != null && cutoff != NOON) {
                entered.complete(Unit)
                held.await()
            }
            return inner.ruleSnapshots(account, selections, cutoff)
        }
    }

    private val counting = CountingLibrary()
    private val library = GatedLibrary(counting)
    private val store = RecordingStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val builds = Collections.synchronizedList(mutableListOf<DayBuild>())
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)
    private var chosen: Set<ItemId> = LIBRARIES

    // A service of its own over the same store: a service takes one schedule source.
    private fun anotherService() = LineupService(store, library, clock, { 0 }, {}, TestCatalog)

    private val source = BuiltInScheduleSource(service, library, built = { builds += it }) { selectionOf(chosen) }

    init {
        runBlocking { counting.delegate.useAccount(ACCOUNT) }
        counting.seed(fillingLibrary())
    }

    private fun refresh() = runBlocking { service.refresh(ACCOUNT, LIBRARIES) }

    // A new revision whose days differ (a renumber or a refresh that changed nothing would keep them).
    private suspend fun switchOff(key: String = "laughs") {
        assertIs<Saved.Ok<*>>(service.edit(ACCOUNT, LineupEdit.SwitchOff(LineupIds.starter(key))))
    }

    private fun days(at: Instant = NOON) = runBlocking { source.channelDays(ACCOUNT, chosen, at) }

    // A day that has not started by the clock (NOON): it follows the library, where the day on air does not (#1214).
    private val tomorrow = Instant.fromEpochMilliseconds(NOON.toEpochMilliseconds() + 86_400_000L)

    @Test
    fun aNewRevisionBuildsFromTheSnapshotAlreadyRead() {
        refresh()
        val first = days()
        runBlocking { switchOff() }
        val second = days()

        assertEquals(1, source.snapshotReads(), "one read serves both revisions")
        assertEquals(2, builds.size, "but the days were built for each")
        assertNotSame(first, second)
    }

    // Spec 26, Part 4 §2: an add's walk writes its pages with no generation bump, so before it lands the snapshots
    // that name its library are dropped.
    @Test
    fun theSnapshotsThatNameALibrary_areEvicted_andReadAgain() {
        // Tomorrow's days: a day on air is kept when a switch changes what it reads (#1657), so it would read nothing.
        refresh()
        days(tomorrow)
        source.evictSnapshotsNaming(ACCOUNT, ItemId("d0d0d0d0d0d0d0d0d0d0d0d0d0d0d0d0"))
        runBlocking { switchOff() }
        days(tomorrow)
        assertEquals(1, source.snapshotReads(), "no kept snapshot names that library")

        source.evictSnapshotsNaming(ACCOUNT, LIBRARIES.single())
        runBlocking { switchOff("whodunit") }
        days(tomorrow)
        assertEquals(2, source.snapshotReads(), "read again")
    }

    @Test
    fun aChangeToTheLibraryMakesTheNextBuildReadAgain() {
        refresh()
        days(tomorrow)
        counting.seed(movie(900, "Comedy", rating = "R"))
        refresh()
        days(tomorrow)

        assertEquals(2, source.snapshotReads(), "the sync moved the content generation")
    }

    // #487: every sync completes a pass, and one that changed nothing moves the pass instant and not the generation.
    @Test
    fun aCompletedCollectionPassThatChangedNothingLeavesTheSnapshotKept() {
        refresh()
        days()
        counting.delegate.completeCollectionPass(ACCOUNT, Instant.parse("2026-10-19T11:00:00Z"))
        refresh()
        days()

        assertEquals(1, source.snapshotReads(), "the pass wrote nothing, so the generation did not move")
    }

    @Test
    fun aChangeOfCollectionsSyncedMakesTheNextBuildReadAgain() {
        refresh()
        days(tomorrow)
        // Off and on again, as the first full pass of a cache rebuilt under the same process turns it true.
        counting.delegate.setCollectionsSynced(ACCOUNT, false)
        counting.delegate.setCollectionsSynced(ACCOUNT, true)
        refresh()
        days(tomorrow)

        assertEquals(2, source.snapshotReads(), "collectionsSynced changed with no row written")
    }

    @Test
    fun anotherChoiceOfLibrariesReadsItsOwnSnapshot() {
        refresh()
        days()
        chosen = setOf(ItemId("d0d0d0d0d0d0d0d0d0d0d0d0d0d0d0d0"))
        days()
        chosen = LIBRARIES
        days()

        assertEquals(2, source.snapshotReads(), "one read for each choice, and the first choice is still kept")
    }

    @Test
    fun aBuildForARevisionThatWasReplacedStopsAndItsCallersGetTheNewDays() =
        runBlocking {
            refresh()
            val gate = CompletableDeferred<Unit>()
            library.gate = gate
            // Undispatched: it has joined (or started) the revision 1 build, which waits on its snapshot, on return.
            val old = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            withTimeout(WAIT_MS) { library.entered.await() }
            switchOff()
            val current = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            gate.complete(Unit)

            val oldResult = withTimeout(WAIT_MS) { old.await() }
            val currentResult = withTimeout(WAIT_MS) { current.await() }
            assertSame(currentResult, oldResult, "the caller of the replaced revision got the current revision's days")
            assertEquals(1, builds.size, "the stale build did not go on to a full build of its own")
            assertEquals(1, source.snapshotReads(), "and both builds used the one read")
            assertEquals(0, source.inFlightCount())
        }

    // Spec 21: a renumber changes no day, so the build in flight is still the one wanted and goes on to the end.
    @Test
    fun aBuildWhoseLineupWasRenumberedGoesOnAndItsCallersSeeTheNewNumber() =
        runBlocking {
            refresh()
            val gate = CompletableDeferred<Unit>()
            library.gate = gate
            val old = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            withTimeout(WAIT_MS) { library.entered.await() }
            val laughs = LineupIds.starter("laughs")
            assertIs<Saved.Ok<*>>(service.edit(ACCOUNT, LineupEdit.SetNumber(laughs, 150)))
            val current = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            gate.complete(Unit)

            val oldResult = withTimeout(WAIT_MS) { old.await() }
            val currentResult = withTimeout(WAIT_MS) { current.await() }
            assertSame(currentResult, oldResult, "both callers got the days as the lineup is now")
            assertEquals(150, currentResult.first { it.channel.id == laughs }.channel.number)
            assertEquals(1, builds.size, "the one build ran to the end")
            assertEquals(1, source.joined.get(), "the second caller joined it")
            assertEquals(0, source.inFlightCount())
        }

    @Test
    fun aCallerThatJoinedTheStaleBuildAlsoGetsTheCurrentRevisionsDays() =
        runBlocking {
            refresh()
            val gate = CompletableDeferred<Unit>()
            library.gate = gate
            val starter = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            val joiner = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            withTimeout(WAIT_MS) { library.entered.await() }
            assertEquals(1, source.joined.get(), "the second caller joined the revision 1 build")
            switchOff()
            val current = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            gate.complete(Unit)

            val expected = withTimeout(WAIT_MS) { current.await() }
            assertSame(expected, withTimeout(WAIT_MS) { starter.await() })
            assertSame(expected, withTimeout(WAIT_MS) { joiner.await() })
            assertEquals(1, builds.size)
        }

    @Test
    fun aSyncDuringAReadLeavesItToItsWaitersAndTheNextBuildReadsTheNewState() =
        runBlocking {
            refresh()
            val gate = CompletableDeferred<Unit>()
            library.gate = gate
            val old = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            withTimeout(WAIT_MS) { library.entered.await() }
            // A sync writes: the content generation moves, so the read in flight is for a state that is gone.
            counting.seed(movie(901, "Comedy", rating = "R"))
            refresh()
            val current = async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            gate.complete(Unit)

            val expected = withTimeout(WAIT_MS) { current.await() }
            assertSame(expected, withTimeout(WAIT_MS) { old.await() })
            assertEquals(2, source.snapshotReads(), "the old read and the new one")
            assertEquals(0, source.cancelledSnapshotReads(), "the old read was left to finish for its waiter")
            assertEquals(1, builds.size)
            assertEquals(0, source.inFlightCount())
        }

    @Test
    fun aRunOfSyncsDuringAReadLeavesNoBuildWaitingOnAnother() =
        runBlocking {
            refresh()
            val gate = CompletableDeferred<Unit>()
            library.gate = gate
            val callers = mutableListOf<Deferred<List<ChannelDay>>>()
            callers += async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            withTimeout(WAIT_MS) { library.entered.await() }
            repeat(3) { n ->
                counting.seed(movie(950 + n, "Comedy", rating = "R"))
                refresh()
                callers += async(start = CoroutineStart.UNDISPATCHED) { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            }
            gate.complete(Unit)

            val results = callers.map { withTimeout(WAIT_MS) { it.await() } }
            assertTrue(results.all { it === results.first() }, "every caller got the days of the current revision")
            val reads = source.snapshotReads()
            assertTrue(reads in 1..4, "at most one read per state of the library: $reads")
            assertEquals(0, source.cancelledSnapshotReads())
            assertEquals(0, source.inFlightCount())
        }

    @Test
    fun aBuildReportsWhereItsTimeWent() {
        refresh()
        var thread = 0L
        var process = 100L
        var gcs = 7L
        var allocated = 10L * 1024
        val told = mutableListOf<DayBuild>()
        val probes =
            BuildProbes(
                threadCpuNanos = { thread.also { thread += 3_000_000L } },
                processCpuMs = { process.also { process += 5L } },
                gcCount = { gcs.also { gcs += 2L } },
                gcBlockMs = { 40L },
                allocatedBytes = { allocated.also { allocated += 3L * 1024 } },
            )
        val timed =
            BuiltInScheduleSource(anotherService(), library, built = { told += it }, probes = probes) {
                selectionOf(chosen)
            }
        runBlocking { timed.channelDays(ACCOUNT, chosen, NOON) }
        val build = told.single()

        assertEquals(3L, build.poolsCpuMs, "one pair of thread readings around the pool work")
        assertEquals(5L, build.snapshotsProcCpuMs)
        assertEquals(5L, build.poolsProcCpuMs)
        assertEquals(4L, build.gcCount, "read at the start, after the snapshots and at the end, 2 apart")
        assertEquals(0L, build.gcBlockMs)
        assertEquals("miss", build.snapshot)
        assertEquals(3L, build.allocKb, "read at the start and the end of the build, 3 KB apart")
        assertTrue(build.evaluations > 0, "the build says how many pools it evaluated: ${build.evaluations}")
    }

    @Test
    fun aBuildFromKeptSnapshotsSaysHit() {
        refresh()
        days()
        runBlocking { switchOff() }
        days()
        assertEquals(listOf("miss", "hit"), builds.map { it.snapshot })
    }

    @Test
    fun clocksThatCannotTellGiveMinusOne() {
        refresh()
        val told = mutableListOf<DayBuild>()
        val probes = BuildProbes({ -1L })
        val blind =
            BuiltInScheduleSource(anotherService(), library, built = { told += it }, probes = probes) {
                selectionOf(chosen)
            }
        runBlocking { blind.channelDays(ACCOUNT, chosen, NOON) }
        val b = told.single()
        assertEquals(
            listOf(-1L, -1L, -1L, -1L, -1L, -1L),
            listOf(b.poolsCpuMs, b.snapshotsProcCpuMs, b.poolsProcCpuMs, b.gcCount, b.gcBlockMs, b.allocKb),
        )
    }

    private companion object {
        const val WAIT_MS = 10_000L
    }
}
