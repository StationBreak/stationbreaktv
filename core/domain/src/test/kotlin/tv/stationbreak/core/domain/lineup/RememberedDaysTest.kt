// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** #589: what is remembered for a later lineup to take over from is bounded to what can still match. */
class RememberedDaysTest {
    private val hour = 3_600_000L
    private val noon = NOON.toEpochMilliseconds()
    private val days = LineupDays(TestCatalog, fillersOn = { true })
    private val lineup =
        lineupOf(
            starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))),
            starter("whodunit", 210, ChannelState.On, rules("Whodunit", Source.Genre("Crime"))),
            leftovers("odds-and-ends", 199, null),
        )

    private class Made(
        val scheduled: List<Scheduled>,
        val inputs: Map<ChannelId, LineupDays.DayInput>,
        val days: List<ChannelDay>,
    ) {
        /** A moment before any of these days has started. */
        val beforeStart: Long get() = scheduled.minOf { it.dayStartMs } - 1
    }

    private fun madeAt(atMs: Long): Made {
        val scheduled = days.scheduled(lineup, atMs, null)
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), fillingLibrary(), emptyMap(), emptyMap(), collectionsSynced = true)
            }
        return Made(scheduled, days.dayInputsOf(lineup, scheduled, atMs), days.days(lineup, scheduled, snapshots))
    }

    // A build from a library that has not synced yet: every day empty (#1414).
    private fun emptyAt(atMs: Long): Made {
        val scheduled = days.scheduled(lineup, atMs, null)
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), emptyList(), emptyMap(), emptyMap(), collectionsSynced = true)
            }
        return Made(scheduled, days.dayInputsOf(lineup, scheduled, atMs), days.days(lineup, scheduled, snapshots))
    }

    private fun RememberedDays.take(
        made: Made,
        generation: Long,
        nowMs: Long = made.beforeStart,
    ) = reusable(ACCOUNT, LIBRARIES, generation, made.scheduled, made.inputs, nowMs)

    private fun RememberedDays.file(
        made: Made,
        generation: Long,
        nowMs: Long = made.beforeStart,
    ) = remember(ACCOUNT, LIBRARIES, generation, made.inputs, made.days, nowMs)

    @Test
    fun aDayIsTakenOverFromTheSameGenerationOnly() {
        val today = madeAt(noon)
        val remembered = RememberedDays()
        remembered.file(today, 1)
        assertEquals(today.days.map { it.channel.id }.toSet(), remembered.take(today, 1).keys)
        assertTrue(remembered.take(today, 2).isEmpty(), "another content generation takes nothing")
    }

    // #1656: a build that takes nothing over says why, in channels, so a log line settles the cause.
    @Test
    fun theMissesSayWhyNothingWasTakenOver() {
        val today = madeAt(noon)
        val channels = today.days.size
        val remembered = RememberedDays()
        val unseen = ReuseMisses()
        remembered.reusable(ACCOUNT, LIBRARIES, 1, today.scheduled, today.inputs, noon, unseen)
        assertEquals("unseen=$channels changed=0 offAir=0", unseen.toString())

        // Built during the first sync (never on air, #1419), then asked for again from another generation.
        remembered.remember(ACCOUNT, LIBRARIES, 1, today.inputs, today.days, noon, builtAtMs = Long.MIN_VALUE)
        val offAir = ReuseMisses()
        remembered.reusable(ACCOUNT, LIBRARIES, 2, today.scheduled, today.inputs, noon, offAir)
        assertEquals("unseen=0 changed=0 offAir=$channels", offAir.toString())

        val changed = ReuseMisses()
        val other = today.inputs.mapValues { (_, input) -> input.copy(offset = input.offset + 1) }
        remembered.reusable(ACCOUNT, LIBRARIES, 1, today.scheduled, other, noon, changed)
        assertEquals("unseen=0 changed=$channels offAir=0", changed.toString())
    }

    @Test
    fun anotherGenerationOfTheSameLibraryDropsTheDaysOfTheOldOne() {
        val today = madeAt(noon)
        val remembered = RememberedDays()
        remembered.file(today, 1)
        remembered.file(today, 2)
        assertEquals(today.days.size, remembered.size, "the days of generation 1 can never match again")
        assertTrue(remembered.take(today, 1).isEmpty())
    }

    // #1214: the day on air is taken over whatever the library did since it was built.
    @Test
    fun aDayThatHasStartedIsTakenOverFromAnyGeneration() {
        val today = madeAt(noon)
        val remembered = RememberedDays()
        remembered.file(today, 1, nowMs = noon)
        assertEquals(today.days.map { it.channel.id }.toSet(), remembered.take(today, 2, nowMs = noon).keys)
        assertTrue(remembered.take(today, 2).isEmpty(), "before it starts, a day follows the library")
    }

    // #1414: an on-air day with nothing to air showed the viewer nothing, so it follows the library.
    @Test
    fun anEmptyBuildThatWasOnAirIsNotTakenOverFromAnotherGeneration() {
        val today = emptyAt(noon)
        assertTrue(today.days.all { it.pool.isEmpty() })
        val remembered = RememberedDays()
        remembered.file(today, 1, nowMs = noon)
        assertTrue(remembered.take(today, 2, nowMs = noon).isEmpty())
        assertEquals(today.days.size, remembered.take(today, 1, nowMs = noon).size, "the same library state still is")
    }

    @Test
    fun aBuildWithTitlesThatWasOnAirIsStillTakenOverFromAnotherGeneration() {
        val today = madeAt(noon)
        assertTrue(today.days.any { it.pool.isNotEmpty() })
        val remembered = RememberedDays()
        remembered.file(today, 1, nowMs = noon)
        assertEquals(today.days.map { it.channel.id }.toSet(), remembered.take(today, 2, nowMs = noon).keys)
    }

    @Test
    fun anotherGenerationKeepsTheDaysThatHaveStartedAndDropsTheRest() {
        val today = madeAt(noon)
        val tomorrow = madeAt(noon + 24 * hour)
        val remembered = RememberedDays()
        remembered.file(today, 1, nowMs = noon)
        remembered.file(tomorrow, 1, nowMs = noon)
        remembered.file(today, 2, nowMs = noon)
        assertEquals(today.days.size, remembered.size, "tomorrow of generation 1 can never match again")
        assertEquals(today.days.size, remembered.take(today, 3, nowMs = noon).size, "today stays")
    }

    @Test
    fun aDayBuiltBeforeItStartedFollowsTheLibraryOnceItStarts() {
        val tomorrow = madeAt(noon + 24 * hour)
        val remembered = RememberedDays()
        remembered.file(tomorrow, 1, nowMs = noon)
        val itsNoon = noon + 24 * hour
        assertTrue(remembered.take(tomorrow, 2, nowMs = itsNoon).isEmpty(), "the library moved before it started")
        assertEquals(tomorrow.days.size, remembered.take(tomorrow, 1, nowMs = itsNoon).size)
    }

    @Test
    fun aDayThatEndedAWholeDayBeforeTheOldestOfTheBuildIsDropped() {
        val remembered = RememberedDays()
        val today = madeAt(noon)
        val tomorrow = madeAt(noon + 24 * hour)
        val later = madeAt(noon + 72 * hour)
        remembered.file(today, 1)
        remembered.file(tomorrow, 1)
        assertEquals(2 * today.days.size, remembered.size, "today stays while tomorrow is built")
        remembered.file(later, 1)
        assertEquals(later.days.size, remembered.size.coerceAtMost(later.days.size), "old days are gone")
        assertTrue(remembered.take(today, 1).isEmpty())
        assertTrue(remembered.take(tomorrow, 1).isEmpty())
        assertEquals(later.days.size, remembered.take(later, 1).size)
    }

    @Test
    fun noMoreThanThreeDaysOfEachChannelAreKept() {
        val remembered = RememberedDays()
        for (d in 0..5) remembered.file(madeAt(noon + d * 24 * hour), 1)
        assertTrue(remembered.size <= 3 * lineup.channels.size, "${remembered.size} days kept")
    }

    @Test
    fun theDaysFinishedBeforeABuildStoppedAreWhatABuildReports() {
        val scheduled = days.scheduled(lineup, noon, null)
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), fillingLibrary(), emptyMap(), emptyMap(), collectionsSynced = true)
            }
        val finished = ArrayList<ChannelDay>()
        var asked = 0
        runCatching {
            days.days(
                lineup,
                scheduled,
                snapshots,
                beforeChannel = { if (++asked == 3) error("stop") },
                finished = { finished += it },
            )
        }
        assertEquals(2, finished.size, "two days were finished before the third was asked for")
        val full = days.days(lineup, scheduled, snapshots)
        for (day in finished) assertEquals(full.dayOf(day.channel.id.value).aired(), day.aired())
    }
}
