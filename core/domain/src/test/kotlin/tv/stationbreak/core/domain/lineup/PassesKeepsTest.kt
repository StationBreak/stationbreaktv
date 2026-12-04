// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Ordering
import tv.stationbreak.core.rules.Source
import tv.stationbreak.core.rules.Timing
import tv.stationbreak.core.scheduler.Epochs
import tv.stationbreak.core.scheduler.buildWindowedDay
import tv.stationbreak.core.scheduler.layoutTail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A share-capped curated channel at rules format 6 (#1278): the period of a pass counts the capped series at its cap,
 * so the built day of a lineup (`ChannelDay`), the tail a repair lays out and a direct scheduler call must all be given
 * the same keeps. The day pool is windowed already, so the keeps may not window it a second time.
 */
class PassesKeepsTest {
    private val series = id(900)
    private val minute = 60_000L

    // 40 episodes of 45 minutes, kept to 20 hours (26 episodes, 19.5 hours), and 28 one-hour films and a 15-minute one:
    // L is 47.75 hours, but with the series at its cap it is 48.25, which crosses the second epoch (P = 3, not 2).
    private val episodes = (1..40).map { episode(it) }
    private val films = (1..28).map { film(2000 + it, 60) } + film(2100, 15)
    private val epochPool = (episodes + films).sortedBy { it.id.value }
    private val keeps = TitleKeeps.of(mapOf(series to 20 * 60 * minute))

    private val unaligned = Timing(null, false, null, null, null, null, timing().broadcastDay)
    private val rules =
        rules("Passes", Source.Genre("Comedy"), timing = unaligned)
            .copy(formatVersion = 6, ordering = Ordering(OrderingMode.Curated))
    private val settings = rules.toSchedulerSettings()
    private val channel = starter("passes", 110, ChannelState.On, rules)

    private fun episode(number: Int) =
        ScheduleItem(
            id(1000 + number),
            ScheduleItemKind.Episode,
            45 * minute,
            ADDED_MS,
            null,
            null,
            null,
            series,
            1,
            number,
        )

    private fun film(
        number: Int,
        minutes: Long,
    ) = ScheduleItem(id(number), ScheduleItemKind.Movie, minutes * minute, ADDED_MS, null, null, null, null, null, null)

    private fun dayOf(
        n: Long,
        keeps: TitleKeeps,
    ) = ChannelDay.of(channel, "Passes", settings, n, epochPool, NO_FILMS, null, null, keeps, emptySet())

    @Test
    fun aFileAtSixPlaysPasses() {
        assertEquals(CuratedPolicy.Passes, settings.curatedPolicy)
    }

    @Test
    fun theBuiltDayTheRepairTailAndTheSchedulerAgreeOnThePeriod() {
        var differsWithoutKeeps = 0
        for (n in 20_800L..20_839L) {
            val day = dayOf(n, keeps)
            assertEquals(26, day.pool.count { it.seriesId == series }, "the window keeps 26 of 40 episodes")
            val start = Epochs.epochStart(settings, n)
            val built = day.day.blocks
            val direct = buildWindowedDay(settings, day.pool, n, NO_FILMS, TitleWeights.NONE, keeps).blocks
            val none = TitleWeights.NONE
            val tail = layoutTail(settings, day.pool, n, NO_FILMS, none, start, emptySet(), emptyList(), day.keeps)
            assertEquals(direct, built, "day $n: the lineup's day is the scheduler's")
            assertEquals(direct, tail, "day $n: the repair tail from the day start is the day")
            val bare = buildWindowedDay(settings, day.pool, n, NO_FILMS, TitleWeights.NONE, TitleKeeps.NONE).blocks
            if (bare != direct) differsWithoutKeeps++
        }
        // Without the keeps the period is 2 and not 3: the control that this test can tell the two apart.
        assertNotEquals(0, differsWithoutKeeps, "the keeps change some days")
    }

    @Test
    fun theKeepsAreNotAppliedToTheWindowedPoolAgain() {
        val day = dayOf(20_800L, keeps)
        val again = buildWindowedDay(settings, day.pool, 20_800L, NO_FILMS, TitleWeights.NONE, keeps)
        assertEquals(day.pool.map(ScheduleItem::id), again.pool.map(ScheduleItem::id))
    }

    // The days file keeps no keeps, so a day that plays passes is never restored from it: it would work out its period
    // without the caps (the control below: the restored day differs), so it is a miss and the day is built again.
    @Test
    fun aDayThatPlaysPassesIsNotRestoredFromDiskButAVersion5DayIs() {
        val lineupDays = LineupDays(TestCatalog)
        val n = 20_800L
        val events = mutableListOf<DaySnapshotEvent>()
        val days = PersistedDays(MemoryDayStore(), "app", { events += it }, PersistedDays.HOLDS)

        fun roundTrip(
            rules: ChannelRules,
            capped: TitleKeeps,
        ): Pair<ChannelDay, List<ChannelDay>?> {
            val settings = rules.toSchedulerSettings()
            val built = ChannelDay.of(channel, "Day", settings, n, epochPool, NO_FILMS, null, null, capped, emptySet())
            val scheduled = listOf(Scheduled(channel, settings, n))
            val key = days.keyOf(ACCOUNT, LIBRARIES, 1L, 0, "inputs", 1, scheduled)
            assertTrue(runBlocking { days.save(ACCOUNT, key, listOf(built)) })
            return built to runBlocking { days.load(ACCOUNT, key, scheduled, lineupDays::restore) }
        }

        val (built6, restored6) = roundTrip(rules, keeps)
        assertNull(restored6, "a day that plays passes is a miss")
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Keeps), events.last())
        // The control: restored with no keeps, the same day is not the built one (so the guard is needed).
        val again = Scheduled(channel, built6.settings, n)
        val bare = lineupDays.restore(again, built6.pool, NO_FILMS, null, built6.weights, null)
        assertNotEquals(built6.day.blocks, bare.day.blocks, "no keeps, another period")

        val (built5, restored5) = roundTrip(rules.copy(formatVersion = 5), keeps)
        assertEquals(built5.day.blocks, restored5?.single()?.day?.blocks, "a version 5 day restores from disk")
        assertTrue(events.last() is DaySnapshotEvent.Hit)
    }
}
