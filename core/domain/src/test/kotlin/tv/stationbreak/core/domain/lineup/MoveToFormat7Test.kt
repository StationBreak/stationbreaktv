// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.lineup.CuratedLibrary.boundaryMs
import tv.stationbreak.core.domain.lineup.repair.LostCheck
import tv.stationbreak.core.domain.lineup.repair.TodayRepairs
import tv.stationbreak.core.domain.lineup.repair.fixOf
import tv.stationbreak.core.domain.lineup.repair.repairOf
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.engine.lineup.rolled
import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.rules.Source
import tv.stationbreak.core.scheduler.Epochs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** The move to rules format 7 (ADR-0035): the marker, a custom channel's hold, and the repair record under a change. */
class MoveToFormat7Test {
    private val hour = 3_600_000L
    private val library = CountingLibrary().apply { seed(fillingLibrary()) }
    private val store = InMemoryLineupStore()

    // After the build date, so a marker can be recorded (`MoveMarkerClock`): a Thursday at noon.
    private val firstStart = Instant.parse("2026-12-10T12:00:00Z").toEpochMilliseconds()
    private var now = Instant.fromEpochMilliseconds(firstStart)

    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }

    private fun newService() = LineupService(store, library, clock, { 0 }, {}, TestCatalog)

    private val laughs = LineupIds.starter("laughs")

    // A stored lineup whose "laughs" channel is the viewer's own, at format [version]; every other rules file says
    // [version] too when [allAt] is set, so the file holds nothing at 6.
    private fun storeCustomAt(
        version: Int,
        allAt: Boolean = false,
    ): Lineup {
        // The lineup is planned by an older build's clock (before the build date), so no marker is recorded yet.
        val started = now
        at(Instant.parse("2026-10-19T12:00:00Z").toEpochMilliseconds())
        runBlocking { newService().refresh(ACCOUNT, LIBRARIES) }
        now = started
        val stored = LineupCodec.decode(peek()) as LineupCodec.Decoded.Loaded
        val own =
            stored.lineup.copy(
                channels =
                    stored.lineup.channels.map {
                        val source = it.source
                        when {
                            it.id == laughs && source is ChannelSource.Starter -> {
                                it.copy(source = ChannelSource.Custom(source.rules.copy(formatVersion = version)))
                            }

                            allAt && source is ChannelSource.Starter -> {
                                it.copy(source = source.mapRules { r -> r.copy(formatVersion = version) })
                            }

                            else -> {
                                it
                            }
                        }
                    },
            )
        runBlocking { store.save(ACCOUNT, LineupCodec.encode(own, stored.meta)) }
        return own
    }

    private fun Lineup.customVersion() = (channel(laughs).source as ChannelSource.Custom).rules.formatVersion

    private fun Lineup.channel(id: ChannelId) = channels.first { it.id == id }

    private fun peek(): ByteArray = runBlocking { (store.load(ACCOUNT) as StoredBytes.Present).bytes }

    private fun at(millis: Long) {
        now = Instant.fromEpochMilliseconds(millis)
    }

    private fun keyOf(
        held: Revisioned,
        atMs: Long,
    ) = LineupDays(TestCatalog, fillersOn = { true })
        .playKeyOf(held.lineup.channel(laughs), held.lineup, atMs, held.moveMarkerMs)

    @Test
    fun theFirstStartRecordsTheMarkerAndEveryLaterStartKeepsIt() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val held = checkNotNull(newService().loaded(ACCOUNT))
            assertEquals(firstStart, held.moveMarkerMs)
            assertEquals(firstStart, store.markerOf(ACCOUNT))
            at(firstStart + 2 * hour)
            assertEquals(firstStart, checkNotNull(newService().loaded(ACCOUNT)).moveMarkerMs)
            at(firstStart + 30 * hour)
            assertEquals(firstStart, checkNotNull(newService().loaded(ACCOUNT)).moveMarkerMs)
        }

    @Test
    fun aCustomChannelHoldsV5UntilTheBoundaryAndRestartsDoNotMoveItEarly() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))
            val lineup = held.lineup
            val marker = held.moveMarkerMs
            val boundary = service.nextBoundary(lineup, firstStart)
            assertEquals(5, lineup.rolled(firstStart, marker).customVersion(), "first start mid-day")
            assertSame(lineup, lineup.rolled(firstStart + 2 * hour, marker), "a restart mid-day, before the marker")
            assertEquals(5, lineup.rolled(boundary - 1, marker).customVersion())
            assertEquals(7, lineup.rolled(boundary, marker).customVersion(), "at the boundary")
            // TV off across the boundary: the first start the next afternoon reads it as 6 that day.
            at(boundary + 8 * hour)
            val later = checkNotNull(newService().loaded(ACCOUNT))
            assertEquals(7, later.lineup.rolled(boundary + 8 * hour, later.moveMarkerMs).customVersion())
        }

    // ADR-0035, upgrade safety: the build before this one read a channel at 5 as 6 once its day started after its
    // marker (`.move`), and saved that only when its background roll got to run. A channel it had not saved would read
    // as 5 until the new marker's boundary, and its day would be laid out again mid-programme; the legacy marker keeps
    // it at 6.
    @Test
    fun aChannelTheOldBuildReadAsSixButNeverSavedStaysSixTodayThenMovesToSeven() =
        runBlocking<Unit> {
            storeCustomAt(5)
            store.setLegacyMarker(ACCOUNT, firstStart - 48 * hour)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))
            assertEquals(6, held.lineup.customVersion(), "read as the old build read it, on the day of the update")
            val boundary = service.nextBoundary(held.lineup, firstStart)
            assertEquals(6, held.lineup.rolled(boundary - 1, held.moveMarkerMs).customVersion(), "until the boundary")
            assertEquals(7, held.lineup.rolled(boundary, held.moveMarkerMs).customVersion(), "then 7 at the new marker")
        }

    // The same hold for an edited starter (its own rules, at 5): the old build moved it as it moved a custom channel.
    @Test
    fun anEditedStarterTheOldBuildReadAsSixStaysSixTodayThenMovesToSeven() =
        runBlocking<Unit> {
            val own = storeCustomAt(5)
            val target = own.channels.first { it.source is ChannelSource.Starter }
            val starter = target.source as ChannelSource.Starter
            val at5 = starter.copy(edited = true, rules = starter.rules.copy(formatVersion = 5))
            val edited = own.copy(channels = own.channels.map { if (it.id == target.id) it.copy(source = at5) else it })
            val meta = (LineupCodec.decode(peek()) as LineupCodec.Decoded.Loaded).meta
            store.save(ACCOUNT, LineupCodec.encode(edited, meta))
            store.setLegacyMarker(ACCOUNT, firstStart - 48 * hour)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))

            fun Lineup.version() = (channel(target.id).source as ChannelSource.Starter).rules.formatVersion
            assertEquals(6, held.lineup.version(), "read as the old build read it, on the day of the update")
            val boundary = service.nextBoundary(held.lineup, firstStart)
            assertEquals(6, held.lineup.rolled(boundary - 1, held.moveMarkerMs).version(), "until the boundary")
            assertEquals(7, held.lineup.rolled(boundary, held.moveMarkerMs).version(), "then 7 at the new marker")
        }

    // The store drops the marker files with the lineup, so a session that forgot it asks for a fresh marker.
    @Test
    fun forgetMakesTheSessionAskTheStoreForTheMarkerAgain() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val service = newService()
            assertEquals(firstStart, checkNotNull(service.loaded(ACCOUNT)).moveMarkerMs)
            assertTrue(service.forget(ACCOUNT))
            assertNull(store.markerOf(ACCOUNT), "the store dropped it")
            at(firstStart + 3 * hour)
            service.refresh(ACCOUNT, LIBRARIES)
            assertEquals(firstStart + 3 * hour, checkNotNull(service.loaded(ACCOUNT)).moveMarkerMs)
        }

    @Test
    fun noLegacyMarkerMeansAFileAtFiveIsReadAsFiveToday() =
        runBlocking<Unit> {
            storeCustomAt(5)
            assertEquals(5, checkNotNull(newService().loaded(ACCOUNT)).lineup.customVersion())
        }

    // ADR-0035: a channel the build before this one moved to 6 airs as 6 through the day of this build's first start,
    // and as 7 from the next boundary, so the walk of a pass never changes under a programme that is on.
    @Test
    fun aCustomChannelAtV6HoldsItUntilTheBoundaryAndThenMovesToV7() =
        runBlocking<Unit> {
            storeCustomAt(6)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))
            val lineup = held.lineup
            val marker = held.moveMarkerMs
            val boundary = service.nextBoundary(lineup, firstStart)
            assertEquals(6, lineup.rolled(firstStart, marker).customVersion(), "first start mid-day")
            assertSame(lineup, lineup.rolled(boundary - 1, marker), "until the boundary")
            assertEquals(7, lineup.rolled(boundary, marker).customVersion(), "at the boundary")
            val days = LineupDays(TestCatalog, fillersOn = { true })
            val today = days.playKeyOf(lineup.channel(laughs), lineup, firstStart, marker)
            val tomorrow = days.playKeyOf(lineup.channel(laughs), lineup, boundary, marker)
            assertNotEquals(today, tomorrow, "the next day airs as 7")
        }

    @Test
    fun theRolledChannelIsSavedAtSixOnceAndTheFileKeepsTheOldKeySet() =
        runBlocking<Unit> {
            storeCustomAt(5)
            checkNotNull(newService().loaded(ACCOUNT))
            at(firstStart + 30 * hour)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))
            service.rollSoon(ACCOUNT, held)
            service.awaitRolls()
            val saved = (LineupCodec.decode(peek()) as LineupCodec.Decoded.Loaded).lineup
            assertEquals(7, saved.customVersion())
            assertEquals(
                saved.rolled(now.toEpochMilliseconds(), held.moveMarkerMs),
                saved.rolled(now.toEpochMilliseconds(), held.moveMarkerMs),
            )
        }

    @Test
    fun aMovedFileIsExactlyTheKeysAnOlderReaderKnowsAndEncodingIgnoresTheMarker() {
        val before = storeCustomAt(5)
        val moved = before.rolled(firstStart + 30 * hour, firstStart)
        assertEquals(7, moved.customVersion())
        val old = Json.parseToJsonElement(LineupCodec.encode(before).decodeToString()).jsonObject
        val new = Json.parseToJsonElement(LineupCodec.encode(moved).decodeToString()).jsonObject
        assertEquals(old.keys, new.keys, "the top-level keys")

        fun channelKeys(file: JsonObject) = file.getValue("channels").jsonArray.map { it.jsonObject.keys }
        assertEquals(channelKeys(old), channelKeys(new), "every channel's keys")
        assertTrue("move" !in new.keys && !LineupCodec.encode(moved).decodeToString().contains("moveMarker"))
        assertTrue(LineupCodec.encode(moved).contentEquals(LineupCodec.encode(moved)))
    }

    @Test
    fun theFileAsItStoodIsKeptBeforeTheFirstSaveThatHoldsRulesAt7() =
        runBlocking<Unit> {
            storeCustomAt(5, allAt = true)
            val old = peek().copyOf()
            checkNotNull(newService().loaded(ACCOUNT))
            at(firstStart + 30 * hour)
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))
            service.rollSoon(ACCOUNT, held)
            service.awaitRolls()
            assertEquals(7, (LineupCodec.decode(peek()) as LineupCodec.Decoded.Loaded).lineup.customVersion())
            val version = (LineupCodec.decode(old) as LineupCodec.Decoded.Loaded).fileVersion
            val kept = checkNotNull(store.keptCopy(ACCOUNT, CopyTag.rules7(version)))
            assertTrue(old.contentEquals(kept), "the old bytes")
        }

    // A clock that ran ahead at the first start left a marker in the future: it is kept, and nothing moves while the
    // clock is behind it; once the clock passes it, the days after it move.
    @Test
    fun aMarkerInTheFutureIsKeptAndNothingMovesUntilTheClockPassesIt() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val day = 24 * hour
            val marker = firstStart + 5 * day
            store.setMarker(ACCOUNT, marker)
            val held = checkNotNull(newService().loaded(ACCOUNT))
            assertEquals(marker, held.moveMarkerMs, "kept, not replaced by the earlier now")
            assertEquals(marker, store.markerOf(ACCOUNT))
            for (days in 0..4) {
                val later = firstStart + days * day + 6 * hour
                assertSame(held.lineup, held.lineup.rolled(later, marker), "the clock is behind the marker")
            }
            val past = held.lineup.rolled(marker + 30 * hour, marker)
            assertEquals(7, past.customVersion(), "past it, the days after move")
        }

    // The case shows in logs: a marker more than a day ahead is reported once; one within a day, or none, is not.
    @Test
    fun aMarkerMoreThanADayAheadIsReportedAndOneWithinADayIsNot() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val day = 24 * hour
            val events = mutableListOf<LineupEvent>()
            val reporting = { LineupService(store, library, clock, { 0 }, { events += it }, TestCatalog) }
            store.setMarker(ACCOUNT, firstStart + day)
            checkNotNull(reporting().loaded(ACCOUNT))
            assertEquals(emptyList(), events, "exactly a day ahead")
            store.setMarker(ACCOUNT, firstStart + day + 1)
            val service = reporting()
            checkNotNull(service.loaded(ACCOUNT))
            checkNotNull(service.loaded(ACCOUNT))
            assertEquals(listOf(LineupEvent.MoveMarkerInFuture), events, "once per session")
        }

    @Test
    fun aStoreWithNoMarkerMovesNothing() {
        storeCustomAt(5)
        at(Instant.parse("2026-10-19T12:30:00Z").toEpochMilliseconds())
        val held = runBlocking { checkNotNull(newService().loaded(ACCOUNT)) }
        assertNull(held.moveMarkerMs, "a clock before the build date records nothing")
        assertEquals(5, held.lineup.rolled(firstStart + 100 * hour, held.moveMarkerMs).customVersion())
        assertNull(store.markerOf(ACCOUNT))
        assertTrue(!MoveMarkerClock.canRecord(now.toEpochMilliseconds()))
    }

    // A session that asks the store for the marker and gets nothing never changes its mind: a failed answer is cached.
    @Test
    fun aFailedMarkerReadIsKeptForTheSessionAndALaterStartDoesNotMoveTodayMidDay() =
        runBlocking<Unit> {
            storeCustomAt(5)
            store.failWrites = true
            val service = newService()
            val held = checkNotNull(service.loaded(ACCOUNT))
            assertNull(held.moveMarkerMs)
            store.failWrites = false
            assertNull(checkNotNull(service.loaded(ACCOUNT)).moveMarkerMs, "the answer, a failure too, is kept")
            val keyBefore = keyOf(held, firstStart + hour)
            // A restart later the same day reads (records) it: today's day is not the marker's, so it does not change.
            at(firstStart + 3 * hour)
            val restarted = checkNotNull(newService().loaded(ACCOUNT))
            assertEquals(firstStart + 3 * hour, restarted.moveMarkerMs)
            assertEquals(keyBefore, keyOf(restarted, firstStart + 3 * hour), "today does not change mid-day")
        }

    // A record reset as the first call asks for the marker too, so the refresh after it plays the same day.
    @Test
    fun resetRecordAsTheFirstCallThenRefreshKeepsTheCustomChannelsDay() =
        runBlocking<Unit> {
            storeCustomAt(5)
            val first = checkNotNull(newService().loaded(ACCOUNT))
            val keyBefore = keyOf(first, firstStart + hour)
            at(firstStart + 2 * hour)
            val restarted = newService()
            restarted.resetRecord(ACCOUNT)
            restarted.refresh(ACCOUNT, LIBRARIES)
            val held = checkNotNull(restarted.loaded(ACCOUNT))
            assertEquals(firstStart, held.moveMarkerMs)
            assertEquals(keyBefore, keyOf(held, firstStart + 2 * hour))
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
        assertSame(record, record.withoutBuiltFixes(setOf(ChannelId("starter:none"))))
        assertSame(record, record.withoutBuiltFixes(emptySet()))
    }

    // The coming days of a channel that moves at the marker are laid out as 6, so the seq 0 fixes an older build
    // recorded over them go; today's day and the fixes of a repair stay.
    @Test
    fun theComingDaysFixesOfAMovingChannelGoAndTodaysStay() {
        val lineup = storeCustomAt(5)
        val rules = (lineup.channel(laughs).source as ChannelSource.Custom).rules
        val settings = rules.toSchedulerSettings()
        val today = Epochs.epochNumber(settings, firstStart)
        val comingDay = fixOf(channel = laughs.value, n = today + 1, seq = 0L)
        val todays = fixOf(channel = laughs.value, n = today, seq = 0L)
        val repairs = fixOf(channel = laughs.value, n = today + 1, seq = 3L)
        val other = fixOf(channel = "starter:other", n = today + 1, seq = 0L)
        val fixes = listOf(comingDay, todays, repairs, other)
        val record = TodayRepairs(emptyList(), fixes, LostCheck(1L, Long.MAX_VALUE), 0L)
        val after = record.withoutMovedDays(lineup, firstStart)
        assertEquals(listOf(todays, repairs, other), after.fixes)
        assertNull(after.lostCheck)
        assertSame(record, record.withoutMovedDays(lineup, firstStart + 3 * 24 * hour), "no later day: nothing goes")
        // The engine's day start and the scheduler's agree.
        assertEquals(Epochs.epochStart(settings, today + 1), service().nextBoundary(lineup, firstStart))
    }

    private fun service() = newService()

    @Test
    fun onlyAStarterWhoseRulesForTodayChangedIsSwitched() {
        val lineup = CuratedLibrary.lineup()
        val noon = Instant.parse("2026-10-19T12:00:00Z").toEpochMilliseconds()
        val laughsId = CuratedLibrary.laughsId
        val starter = lineup.channels.first { it.id == laughsId }.source as ChannelSource.Starter
        val changed = starter.rules.copy(sources = listOf(Source.Genre("Western")))

        fun with(source: ChannelSource.Starter) =
            lineup.copy(
                channels = lineup.channels.map { if (it.id == laughsId) it.copy(source = source) else it },
            )
        // At once (a non-keeper, or the rehinted path): today's rules change.
        assertEquals(setOf(laughsId), switchedToday(lineup, with(starter.withRulesNow(changed)), noon))
        // A keeper holds today's rules until the boundary: nothing changes today.
        val keeper = starter.copy(rules = changed).withPrevious(starter.rules, boundaryMs)
        assertEquals(emptySet(), switchedToday(lineup, with(keeper), noon))
        assertEquals(emptySet(), switchedToday(lineup, lineup, noon))
        assertTrue(boundaryMs > noon)
        assertNotEquals(starter.rules, changed)
    }

    // Stored days: the play key of a custom channel changes at the boundary the marker names, and not before.
    @Test
    fun aCustomChannelsDayKeyChangesAtTheBoundaryAndNotBefore() {
        val lineup = storeCustomAt(5)
        val days = LineupDays(TestCatalog, fillersOn = { true })
        val channel = lineup.channel(laughs)
        val boundary = newService().nextBoundary(lineup, firstStart)
        val today = days.playKeyOf(channel, lineup, firstStart, firstStart)
        assertEquals(today, days.playKeyOf(channel, lineup, firstStart + 2 * hour, firstStart))
        assertEquals(today, days.playKeyOf(channel, lineup, boundary - 1, firstStart))
        assertNotEquals(today, days.playKeyOf(channel, lineup, boundary, firstStart), "the next day airs as format 6")
        assertEquals(today, days.playKeyOf(channel, lineup, boundary, null), "no marker, no move")
        assertNotEquals(days.inputsOf(lineup, null, firstStart), days.inputsOf(lineup, null, null))
    }
}
