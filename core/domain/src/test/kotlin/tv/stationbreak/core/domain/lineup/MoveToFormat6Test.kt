// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.StoredBytes
import tv.stationbreak.core.domain.lineup.CuratedLibrary.boundaryMs
import tv.stationbreak.core.domain.lineup.repair.LostCheck
import tv.stationbreak.core.domain.lineup.repair.TodayRepairs
import tv.stationbreak.core.domain.lineup.repair.fixOf
import tv.stationbreak.core.domain.lineup.repair.repairOf
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.engine.lineup.rolled
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** The move to rules format 6 (ADR-0034): the marker, a custom channel's hold, and the repair record under a change. */
class MoveToFormat6Test {
    private val hour = 3_600_000L
    private val library = CountingLibrary().apply { seed(fillingLibrary()) }
    private val store = InMemoryLineupStore()
    private var now = NOON

    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }

    private fun newService() = LineupService(store, library, clock, { 0 }, {}, TestCatalog)

    private val laughs = LineupIds.starter("laughs")

    // A stored lineup whose "laughs" channel is the viewer's own, at format [version].
    private fun storeCustomAt(version: Int): Lineup {
        runBlocking { newService().refresh(ACCOUNT, LIBRARIES) }
        val stored = LineupCodec.decode(peek()) as LineupCodec.Decoded.Loaded
        val own =
            stored.lineup.copy(
                channels =
                    stored.lineup.channels.map {
                        val source = it.source
                        if (it.id == laughs && source is ChannelSource.Starter) {
                            it.copy(source = ChannelSource.Custom(source.rules.copy(formatVersion = version)))
                        } else {
                            it
                        }
                    },
            )
        runBlocking { store.save(ACCOUNT, LineupCodec.encode(own, stored.meta)) }
        return own
    }

    private fun Lineup.customVersion() = (channel(laughs).source as ChannelSource.Custom).rules.formatVersion

    private fun Lineup.channel(id: tv.stationbreak.core.model.ChannelId) = channels.first { it.id == id }

    private fun peek(): ByteArray = runBlocking { (store.load(ACCOUNT) as StoredBytes.Present).bytes }

    private fun at(millis: Long) {
        now = Instant.fromEpochMilliseconds(millis)
    }

    @Test
    fun theFirstStartRecordsTheMarkerAndEveryLaterStartKeepsIt() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val first = NOON.toEpochMilliseconds()
            at(first)
            val held = checkNotNull(newService().loaded(ACCOUNT))
            assertEquals(first, held.lineup.moveMarkerMs)
            assertEquals(first, store.markerOf(ACCOUNT))
            // A restart later the same day, and one the next afternoon: the same instant.
            at(first + 2 * hour)
            assertEquals(first, checkNotNull(newService().loaded(ACCOUNT)).lineup.moveMarkerMs)
            at(first + 30 * hour)
            assertEquals(first, checkNotNull(newService().loaded(ACCOUNT)).lineup.moveMarkerMs)
        }

    @Test
    fun aCustomChannelHoldsV5UntilTheBoundaryAndRestartsDoNotMoveItEarly() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val first = NOON.toEpochMilliseconds()
            at(first)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT)).lineup
            val boundary = service.nextBoundary(held, first)
            assertEquals(5, held.rolled(first).customVersion(), "first start mid-day")
            assertSame(held, held.rolled(first + 2 * hour), "a restart mid-day, before the marker")
            assertEquals(5, held.rolled(boundary - 1).customVersion())
            assertEquals(6, held.rolled(boundary).customVersion(), "at the boundary")
            // TV off across the boundary: the first start the next afternoon reads it as 6 that day.
            at(boundary + 8 * hour)
            val later = checkNotNull(newService().loaded(ACCOUNT)).lineup
            assertEquals(6, later.rolled(boundary + 8 * hour).customVersion())
        }

    @Test
    fun theRolledChannelIsSavedAtSixOnce() =
        runBlocking<Unit> {
            storeCustomAt(5)
            at(NOON.toEpochMilliseconds())
            checkNotNull(newService().loaded(ACCOUNT))
            at(NOON.toEpochMilliseconds() + 30 * hour)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))
            service.rollSoon(ACCOUNT, held)
            service.awaitRolls()
            val saved = (LineupCodec.decode(peek()) as LineupCodec.Decoded.Loaded).lineup
            assertEquals(6, saved.customVersion())
            assertNull(saved.moveMarkerMs, "the marker is never in the lineup file")
            assertSame(saved.rolled(now.toEpochMilliseconds()), saved.rolled(now.toEpochMilliseconds()))
        }

    @Test
    fun aStoreWithNoMarkerMovesNothing() {
        val lineup = storeCustomAt(5)
        val decoded = LineupCodec.decode(peek()) as LineupCodec.Decoded.Loaded
        assertNull(decoded.lineup.moveMarkerMs)
        val later = NOON.toEpochMilliseconds() + 100 * hour
        assertEquals(lineup.customVersion(), decoded.lineup.rolled(later).customVersion())
    }

    // The repair record: a switch at once drops the seq 0 fixes only, and the lost-block check runs again.
    @Test
    fun aNonKeeperSwitchDropsSeq0FixesAndKeepsTheRest() {
        val own = fixOf(seq = 0L)
        val kept = fixOf(seq = 3L, blockStartMs = fixOf().blockStartMs + hour)
        val otherChannel = fixOf(channel = "starter:other", seq = 0L)
        val repair = repairOf(seq = 3L)
        val record = TodayRepairs(listOf(repair), listOf(own, kept, otherChannel), LostCheck(1L, Long.MAX_VALUE), 3L)
        val after = record.withoutBuiltFixes(setOf(laughs))
        assertEquals(listOf(kept, otherChannel), after.fixes)
        assertEquals(listOf(repair), after.selection, "a selection repair stays")
        assertNull(after.lostCheck, "the lost-block check runs again")
        assertSame(
            record,
            record.withoutBuiltFixes(
                setOf(
                    tv.stationbreak.core.model
                        .ChannelId("starter:none"),
                ),
            ),
        )
        assertSame(record, record.withoutBuiltFixes(emptySet()))
    }

    @Test
    fun onlyAStarterWhoseRulesForTodayChangedIsSwitched() {
        val lineup = CuratedLibrary.lineup()
        val noon = NOON.toEpochMilliseconds()
        val starter = lineup.channels.first { it.id == CuratedLibrary.laughsId }.source as ChannelSource.Starter
        val changed = starter.rules.copy(sources = listOf(Source.Genre("Western")))

        val laughsId = CuratedLibrary.laughsId

        fun with(source: ChannelSource.Starter) =
            lineup.copy(
                channels = lineup.channels.map { if (it.id == laughsId) it.copy(source = source) else it },
            )
        // At once (a non-keeper, or the rehinted path): today's rules change.
        assertEquals(setOf(CuratedLibrary.laughsId), switchedToday(lineup, with(starter.withRulesNow(changed)), noon))
        // A keeper holds today's rules until the boundary: nothing changes today.
        val keeper = starter.copy(rules = changed).withPrevious(starter.rules, boundaryMs)
        assertEquals(emptySet(), switchedToday(lineup, with(keeper), noon))
        assertEquals(emptySet(), switchedToday(lineup, lineup, noon))
        assertTrue(boundaryMs > noon)
        assertNotEquals(starter.rules, changed)
    }

    // Stored days: the play key of a custom channel changes at the boundary the marker names, and not before; a
    // restart keeps the same key for the same moment.
    @Test
    fun aCustomChannelsDayKeyChangesAtTheBoundaryAndNotBefore() {
        val first = NOON.toEpochMilliseconds()
        val lineup = storeCustomAt(5).copy(moveMarkerMs = first)
        val days = LineupDays(TestCatalog)
        val channel = lineup.channel(laughs)
        val boundary = newService().nextBoundary(lineup, first)
        val today = days.playKeyOf(channel, lineup, first)
        assertEquals(today, days.playKeyOf(channel, lineup, first + 2 * hour), "the same day, the same key")
        assertEquals(today, days.playKeyOf(channel, lineup, boundary - 1))
        assertNotEquals(today, days.playKeyOf(channel, lineup, boundary), "the next day airs as format 6")
        val noMarker = lineup.copy(moveMarkerMs = null)
        assertEquals(today, days.playKeyOf(channel, noMarker, boundary), "no marker, no move")
        assertNotEquals(days.inputsOf(lineup, null), days.inputsOf(noMarker, null))
    }
}
