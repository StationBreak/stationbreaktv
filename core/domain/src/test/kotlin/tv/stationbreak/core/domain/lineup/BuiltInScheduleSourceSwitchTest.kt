// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.engine.lineup.LineupEdit
import java.util.Collections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A switch on or off must not move the days other channels were shown (#1657, ADR-0023 D1): what a leftovers or
 * curated channel reads of the others changes, and its day on air stays until the next day.
 */
class BuiltInScheduleSourceSwitchTest {
    private val raw = CountingLibrary().apply { seed(fillingLibrary()) }
    private val library = raw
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

    // The switch back on: the others keep the days they were shown, as for the switch off.
    @Test
    fun switchingAChannelBackOnLeavesTheDaysOfTheOthersAsTheyWereShown() {
        val first = Process()
        runBlocking { first.service.refresh(ACCOUNT, LIBRARIES) }
        val before = first.days()
        val off = before.first().channel.id
        runBlocking { first.service.edit(ACCOUNT, LineupEdit.SwitchOff(off)) }
        first.days()

        runBlocking { first.service.edit(ACCOUNT, LineupEdit.SwitchOn(off)) }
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
}
