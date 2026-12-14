// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.LibraryStatus
import tv.stationbreak.core.domain.SyncState
import java.util.Collections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * #1214: the day on air does not change once it was built (ADR-0023 D1). A library change that lands after it (the
 * rest of a first sync, a collection pass, a background pass) waits for the next day: a refresh after it, or a new
 * process, gives today exactly as it was, and the next day is built from the library as it is then.
 */
class DayOnAirStaysTest {
    private val library = CountingLibrary()
    private val lineups = RecordingStore()
    private val disk = MemoryDayStore()
    private var now = NOON
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }

    init {
        runBlocking { library.delegate.useAccount(ACCOUNT) }
        library.seed(fillingLibrary())
    }

    /** One process's service and source over the shared stores. */
    private inner class Process(
        of: CountingLibrary = library,
    ) {
        val builds: MutableList<DayBuild> = Collections.synchronizedList(mutableListOf())
        val events: MutableList<DaySnapshotEvent> = Collections.synchronizedList(mutableListOf())
        val service = LineupService(lineups, of, clock, { 0 }, {}, LineupSeams(TestCatalog, derived = disk))
        val source =
            BuiltInScheduleSource(
                service,
                of,
                built = { builds += it },
                persisted = PersistedDays(disk, "1:100", { events += it }),
            ) { selectionOf(LIBRARIES) }

        fun refresh() = runBlocking { service.refresh(ACCOUNT, LIBRARIES) }

        fun days(at: Instant = NOON): List<ChannelDay> =
            runBlocking { source.channelDays(ACCOUNT, LIBRARIES, at).also { source.awaitSaves() } }
    }

    // What a viewer sees of each channel's day: its pool and its blocks, by channel.
    private fun shown(days: List<ChannelDay>) = days.associate { it.channel.id.value to it.aired() }

    // An item first seen after today was built, though the server added it long ago (createdAt before the cut-off):
    // the case of a first sync whose last pages land after the first build.
    private fun aLateComedy() = library.seed(movie(900, "Comedy", rating = "R"))

    private fun airs900(days: List<ChannelDay>) = days.any { day -> day.pool.any { it.id == id(900) } }

    @Test
    fun aRefreshAfterALibraryChangeKeepsTodayAsItWasBuilt() {
        val process = Process().apply { refresh() }
        val first = process.days()
        aLateComedy()
        process.refresh()

        val second = process.days()

        assertEquals(shown(first), shown(second))
        assertFalse(airs900(second), "the late item waits for the next day")
        assertTrue(airs900(process.days(TOMORROW)), "and is in the next day's build")
    }

    @Test
    fun aNewProcessAfterALibraryChangeKeepsTodayAsItWasBuilt() {
        val first = Process().apply { refresh() }.days()
        aLateComedy()

        val next = Process()
        next.refresh()
        val days = next.days()

        assertEquals(shown(first), shown(days))
        assertFalse(airs900(days))
        assertTrue(airs900(next.days(TOMORROW)))
        // The kept day is written under the new library state: the process after this one reads it from disk.
        val third = Process()
        assertEquals(shown(first), shown(third.days()))
        assertEquals("disk", third.builds.single().snapshot)
    }

    // What the player is told for every channel: the programme on air and the rest of today after it (the blocks of
    // the next day may follow the library).
    private fun player(process: Process) =
        process.days().map { day ->
            val told = runBlocking { process.source.onAir(day.channel.id, NOON, next = 20) }
            told?.copy(next = told.next.filter { it.startMs < day.epochEndMs })
        }

    @Test
    fun thePlayerIsToldTheSameDayAcrossALibraryChange() {
        val process = Process().apply { refresh() }
        val before = player(process)
        aLateComedy()
        process.refresh()

        assertEquals(before, player(process))
    }

    @Test
    fun aDayBuiltBeforeItStartedFollowsALibraryChangeThatLandsBeforeIt() {
        val process = Process().apply { refresh() }
        process.days(TOMORROW)
        aLateComedy()
        process.refresh()
        now = TOMORROW

        assertTrue(airs900(process.days(TOMORROW)), "in memory")
        assertTrue(airs900(Process().days(TOMORROW)), "and after a relaunch")
    }

    // A file written before its day started is written again once a process finds the day on air, so a relaunch after
    // a later library change still finds the day as it was shown.
    @Test
    fun aDayReadFromAFileWrittenBeforeItStartedIsKeptAfterALibraryChange() {
        now = BEFORE_DAY_START
        val first = Process().apply { refresh() }.days()
        now = NOON
        assertEquals(shown(first), shown(Process().days()))
        aLateComedy()

        val after = Process().apply { refresh() }.days()

        assertEquals(shown(first), shown(after))
        assertFalse(airs900(after))
    }

    @Test
    fun aFileBuiltWhileItsDayWasOnAirIsNotWrittenAgainOnAHit() {
        Process().apply { refresh() }.days()
        val next = Process()
        next.days()
        assertEquals(listOf<DaySnapshotEvent>(), next.events.filter { it !is DaySnapshotEvent.Hit })
    }

    // #1414: the first build ran before the first sync, so every day is empty. It showed the viewer nothing, so the
    // library that fills in after it is not held back until the next day.
    @Test
    fun anEmptyDayBuiltBeforeTheFirstSyncFollowsTheLibraryOnceItFills() {
        val empty = CountingLibrary()
        runBlocking { empty.delegate.useAccount(ACCOUNT) }
        val sparse = Process(empty)
        sparse.refresh()
        assertTrue(sparse.days().all { it.pool.isEmpty() }, "nothing has synced")

        empty.seed(fillingLibrary())
        val fresh = Process(empty)
        fresh.refresh()
        assertTrue(fresh.days().any { it.pool.isNotEmpty() }, "in a new process, from disk")
        sparse.refresh()
        assertTrue(sparse.days().any { it.pool.isNotEmpty() }, "in the same process, from memory")
    }

    // #1419: the first build ran while the first sync was part way through, so its days are not empty but may be thin.
    // They are not held as on air: once the sync finishes, today is built from the synced library.
    @Test
    fun aDayBuiltDuringTheFirstSyncFollowsTheLibraryOnceItFinishes() {
        library.delegate.setStatus(ACCOUNT, LibraryStatus(SyncState.FirstSyncRunning(copied = 42, total = null), null))
        val during = Process().apply { refresh() }
        assertTrue(during.days().any { it.pool.isNotEmpty() }, "the first pages have synced")
        aLateComedy()
        library.delegate.setStatus(ACCOUNT, LibraryStatus(SyncState.Idle, NOON))

        assertTrue(airs900(Process().apply { refresh() }.days()), "in a new process, from disk")
        during.refresh()
        assertTrue(airs900(during.days()), "in the same process, from memory")
    }

    // Once the first sync has finished, a build is held as ever: a later sync waits for the next day.
    @Test
    fun aDayBuiltAfterTheFirstSyncStaysAcrossALaterSync() {
        library.delegate.setStatus(ACCOUNT, LibraryStatus(SyncState.Idle, NOON))
        val process = Process().apply { refresh() }
        val first = process.days()
        library.delegate.setStatus(ACCOUNT, LibraryStatus(SyncState.FirstSyncRunning(copied = 0, total = null), NOON))
        aLateComedy()
        process.refresh()

        assertEquals(shown(first), shown(process.days()))
        assertEquals(shown(first), shown(Process().apply { refresh() }.days()))
    }

    private companion object {
        val TOMORROW: Instant = Instant.fromEpochMilliseconds(NOON.toEpochMilliseconds() + 86_400_000L)

        // An hour before NOON's day starts (06:00 at the lineup's offset).
        val BEFORE_DAY_START: Instant = Instant.parse("2026-10-19T05:00:00Z")
    }
}
