// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.model.ItemId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.time.Clock
import kotlin.time.Instant

/** The repair reads the day snapshots through the source's shared cache, so a cut a build read is read once. */
class SharedSnapshotsOfTest {
    private val library = CountingLibrary()
    private val store = RecordingStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)
    private val source = BuiltInScheduleSource(service, library) { selectionOf(LIBRARIES) }
    private val plainCut = Cut(NOON.toEpochMilliseconds(), extras = false, dayStartMs = 0L)
    private val filteredCut = Cut(NOON.toEpochMilliseconds() + TWO_HOURS_MS, extras = true, dayStartMs = 0L)
    private val other = setOf(ItemId("d0d0d0d0d0d0d0d0d0d0d0d0d0d0d0d0"))

    init {
        runBlocking { library.delegate.useAccount(ACCOUNT) }
        library.seed(fillingLibrary())
    }

    private fun shared(
        libraries: Set<ItemId> = LIBRARIES,
        vararg cuts: Cut,
    ) = runBlocking { source.sharedSnapshotsOf(ACCOUNT, libraries, cuts.toList()) }

    @Test
    fun aCutReadOnceIsKept_andTheExtrasFlagPicksTheMap() {
        val (plain, filtered) = shared(LIBRARIES, plainCut, filteredCut)
        assertEquals(setOf(plainCut.cutoffMs), plain.keys)
        assertEquals(setOf(filteredCut.cutoffMs), filtered.keys)
        assertEquals(2, source.snapshotReads())

        val (again, filteredAgain) = shared(LIBRARIES, plainCut, filteredCut)
        assertEquals(2, source.snapshotReads(), "kept: no further read")
        assertSame(plain.getValue(plainCut.cutoffMs), again.getValue(plainCut.cutoffMs))
        assertSame(filtered.getValue(filteredCut.cutoffMs), filteredAgain.getValue(filteredCut.cutoffMs))
    }

    @Test
    fun theSameCutWithAndWithoutExtrasAreTwoReads() {
        val both = listOf(plainCut, plainCut.copy(extras = true)).toTypedArray()
        val (plain, filtered) = shared(LIBRARIES, *both)
        assertEquals(2, source.snapshotReads())
        assertNotSame(plain.getValue(plainCut.cutoffMs), filtered.getValue(plainCut.cutoffMs))
    }

    @Test
    fun cutsOfOneCutoffAndExtrasAreReadOnce() {
        shared(LIBRARIES, plainCut, plainCut.copy(dayStartMs = 5L))
        assertEquals(1, source.snapshotReads())
    }

    @Test
    fun whatABuildReadIsNotReadAgain() {
        runBlocking { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
        val read = source.snapshotReads()
        val cutoffs = library.snapshotCutoffs.map { it.toEpochMilliseconds() }.distinct()
        val cuts = cutoffs.flatMap { listOf(Cut(it, false, 0L), Cut(it, true, 0L)) }.toTypedArray()

        shared(LIBRARIES, *cuts)

        assertEquals(read + cutoffs.size, source.snapshotReads(), "the build's variant is a hit, the other a read")
    }

    @Test
    fun anotherSetOfLibrariesReadsAgain() {
        shared(LIBRARIES, plainCut)
        shared(other, plainCut)
        assertEquals(2, source.snapshotReads())
    }

    @Test
    fun aMovedGenerationReadsAgain() {
        shared(LIBRARIES, plainCut)
        library.seed(movie(900, "Comedy", rating = "R"))
        shared(LIBRARIES, plainCut)
        assertEquals(2, source.snapshotReads())
    }
}
