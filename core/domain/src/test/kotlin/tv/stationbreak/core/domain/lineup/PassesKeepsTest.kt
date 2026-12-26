// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.lineup.repair.repairOf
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

    // The days file keeps the keeps (#1289), so a day that plays passes restores from it with the period it was built
    // with. The control: restored with no keeps, the same day is not the built one.
    @Test
    fun aDayThatPlaysPassesRestoresFromDiskWithItsKeeps() {
        val lineupDays = LineupDays(TestCatalog, fillersOn = { true })
        val n = 20_800L
        val events = mutableListOf<DaySnapshotEvent>()
        val days = PersistedDays(MemoryDayStore(), "app", { events += it }, PersistedDays.HOLDS)

        fun roundTrip(rules: ChannelRules): Pair<ChannelDay, List<ChannelDay>?> {
            val settings = rules.toSchedulerSettings()
            val built = ChannelDay.of(channel, "Day", settings, n, epochPool, NO_FILMS, null, null, keeps, emptySet())
            val scheduled = listOf(Scheduled(channel, settings, n, moveMarkerMs = null))
            val key = days.keyOf(ACCOUNT, LIBRARIES, 1L, 0, "inputs", 1, scheduled)
            assertTrue(runBlocking { days.save(ACCOUNT, key, listOf(built)) })
            return built to runBlocking { days.load(ACCOUNT, key, scheduled, lineupDays::restore) }
        }

        val (built6, restored6) = roundTrip(rules)
        assertTrue(events.last() is DaySnapshotEvent.Hit, "a day that plays passes is a hit")
        val restored = checkNotNull(restored6).single()
        assertEquals(keeps.entries, restored.keeps.entries)
        assertEquals(built6.pool, restored.pool, "the window is not applied again")
        assertEquals(built6.day.blocks, restored.day.blocks)
        val again = Scheduled(channel, built6.settings, n, moveMarkerMs = null)
        val bare = lineupDays.restore(again, built6.pool, NO_FILMS, null, built6.weights, null, TitleKeeps.NONE)
        assertNotEquals(built6.day.blocks, bare.day.blocks, "no keeps, another period")

        val (built5, restored5) = roundTrip(rules.copy(formatVersion = 5))
        assertEquals(built5.day.blocks, restored5?.single()?.day?.blocks, "a version 5 day restores from disk")
    }

    @Test
    fun theRepairTailOfARestoredDayEqualsTheBuiltDaysTail() {
        val lineupDays = LineupDays(TestCatalog, fillersOn = { true })
        var differs = 0
        for (n in 20_800L..20_839L) {
            val built = dayOf(n, keeps)
            val restored =
                lineupDays.restore(
                    Scheduled(channel, settings, n, moveMarkerMs = null),
                    built.pool,
                    NO_FILMS,
                    null,
                    built.weights,
                    emptySet(),
                    built.keeps,
                )
            val from = Epochs.epochStart(settings, n) + 6 * 60 * minute
            val tail = { d: ChannelDay, k: TitleKeeps -> tailFrom(d.pool, n, from, k) }
            assertEquals(tail(built, built.keeps), tail(restored, restored.keeps), "day $n: the tails are the same")
            if (tail(built, TitleKeeps.NONE) != tail(built, built.keeps)) differs++
        }
        assertNotEquals(0, differs, "the control: the keeps change some tails")
    }

    // A day that plays passes is never made from its record alone (no keeps to give it), so its cut is read as a built
    // day's is; any other repaired day whose cut nothing else reads still is.
    @Test
    fun aRepairedDayThatPlaysPassesIsBuiltNotMadeFromItsRecord() {
        val otherRules = rules("Other", Source.Genre("Drama"))
        val other = starter("other", 120, ChannelState.On, otherRules)
        val passes = Scheduled(channel, settings, 20_800L, moveMarkerMs = null)
        val plain = Scheduled(other, otherRules.toSchedulerSettings(), 20_801L, moveMarkerMs = null)
        val records = listOf(passes, plain).associate { it.channel.id to record(it) }
        val (cuts, unbuilt) = cutsAndUnbuilt(listOf(passes, plain), emptySet(), records)
        assertTrue(passes.cut in cuts, "the passes day's cut is read")
        assertEquals(setOf(other.id), unbuilt)
    }

    private fun tailFrom(
        pool: List<ScheduleItem>,
        n: Long,
        from: Long,
        keeps: TitleKeeps,
    ) = layoutTail(settings, pool, n, NO_FILMS, TitleWeights.NONE, from, emptySet(), emptyList(), keeps)

    private fun record(s: Scheduled) = DayRecord(repairOf(s.channel.id.value, s.n), emptyList(), "d", 1L)
}
