// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.engine.lineup.LineupEdit
import tv.stationbreak.core.model.ChannelId
import java.util.Collections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * One hide must not rebuild the day on air (#1656): the channels that never carried the title keep the days they were
 * shown, and only the hidden title's later slots change (ADR-0023 D1, #1611).
 */
class BuiltInScheduleSourceHideTest {
    private val raw = CountingLibrary().apply { seed(fillingLibrary()) }
    private val overrides = InMemoryHouseholdOverrideStore()
    private val library = HouseholdOverlay(raw, overrides)
    private val lineups = RecordingStore()
    private val disk = MemoryDayStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }

    init {
        runBlocking { raw.delegate.useAccount(ACCOUNT) }
    }

    /** One process's service and source over the shared stores. */
    private inner class Process {
        val builds: MutableList<DayBuild> = Collections.synchronizedList(mutableListOf())
        val events: MutableList<DaySnapshotEvent> = Collections.synchronizedList(mutableListOf())
        val service = LineupService(lineups, library, clock, { 0 }, {}, LineupSeams(TestCatalog, derived = disk))
        val source =
            BuiltInScheduleSource(
                service,
                library,
                built = { builds += it },
                persisted = PersistedDays(disk, "1:100", { events += it }),
            ) { selectionOf(LIBRARIES) }

        fun days(): List<ChannelDay> {
            val days = runBlocking { source.channelDays(ACCOUNT, LIBRARIES, NOON) }
            runBlocking { source.awaitSaves() }
            return days
        }
    }

    private fun carrying(days: List<ChannelDay>): Set<ChannelId> =
        days.filter { day -> day.pool.any { it.id == TITLE } }.mapTo(HashSet()) { it.channel.id }

    @Test
    fun aHideTakesTheDaysOnAirOverInTheSameProcess() {
        val first = Process()
        runBlocking { first.service.refresh(ACCOUNT, LIBRARIES) }
        val before = first.days()
        assertTrue(carrying(before).isNotEmpty() && carrying(before).size < before.size, "on some channels, not all")

        runBlocking {
            overrides.hide(ACCOUNT, TITLE)
            first.service.refresh(ACCOUNT, LIBRARIES)
        }
        val after = first.days()

        assertEquals(describe(before), describe(after), "the day on air is not built again")
        assertEquals(before.size, first.builds.last().reused)
    }

    @Test
    fun aHideTakesTheDaysOnAirFromDiskInANewProcess() {
        val first = Process()
        runBlocking { first.service.refresh(ACCOUNT, LIBRARIES) }
        val before = first.days()
        runBlocking { overrides.hide(ACCOUNT, TITLE) }

        val next = Process()
        runBlocking { next.service.refresh(ACCOUNT, LIBRARIES) }
        val after = next.days()

        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Generation), next.events.first())
        assertEquals(describe(before), describe(after), "the day on air is not built again")
        assertEquals(before.size, next.builds.last().reused)
    }

    // #1657: switching a channel off leaves the days other channels were shown.
    @Test
    fun switchingAChannelOffLeavesTheDaysOfTheOthersAsTheyWereShown() {
        val first = Process()
        runBlocking { first.service.refresh(ACCOUNT, LIBRARIES) }
        val before = first.days()
        val off = before.first().channel.id

        runBlocking { first.service.edit(ACCOUNT, LineupEdit.SwitchOff(off)) }
        val after = first.days()

        val others = before.filter { it.channel.id != off }
        assertEquals(describe(others), describe(after.filter { it.channel.id != off }), "the others as they were")
    }

    // #1657 on a device: the library moved since the days were built, and the days on air were carried over. A switch
    // that changes what a leftovers channel reads must not build that channel's day on air from the new library.
    @Test
    fun switchingAChannelOffAfterALibraryChangeLeavesTheDaysOnAirOfTheOthers() {
        val first = Process()
        runBlocking { first.service.refresh(ACCOUNT, LIBRARIES) }
        val before = first.days()
        raw.seed(movie(900, "Comedy", rating = "R"), movie(901, "Crime", rating = "R"))
        runBlocking { first.service.refresh(ACCOUNT, LIBRARIES) }
        assertEquals(describe(before), describe(first.days()), "carried over on air, before any switch")
        val off = before.first().channel.id

        runBlocking { first.service.edit(ACCOUNT, LineupEdit.SwitchOff(off)) }
        val after = first.days()

        val others = before.filter { it.channel.id != off }
        assertEquals(describe(others), describe(after.filter { it.channel.id != off }), "the others as they were")
    }

    private companion object {
        val TITLE = id(100)
    }
}
