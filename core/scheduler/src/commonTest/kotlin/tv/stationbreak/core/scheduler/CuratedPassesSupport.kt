// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.FilmCollections
import tv.stationbreak.core.model.schedule.LeftoverPolicy
import tv.stationbreak.core.model.schedule.ScheduleContent.Program
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.SchedulerSettings
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** An epoch index a little after the format's origin: where a real channel's first days are. */
internal const val SIM_START = 20_791L

/** A curated channel on the passes policy (what a file that says 6 will give), a 24-hour epoch. */
internal fun passSettings(
    aligned: Boolean,
    seed: Seed = Seed(77uL),
    leftover: LeftoverPolicy = LeftoverPolicy.Spread,
    policy: CuratedPolicy = CuratedPolicy.Passes,
    epochHours: Int = 24,
): SchedulerSettings =
    testSettings(
        OrderingMode.Curated,
        seed = seed,
        alignToGrid = aligned,
        epochHours = epochHours,
        leftover = leftover,
        curatedPolicy = policy,
    )

/** One day: the internal `buildDay` with the side inputs spelled out. */
@Suppress("LongParameterList") // The day's inputs, one for one.
internal fun passDay(
    settings: SchedulerSettings,
    items: List<ScheduleItem>,
    n: Long,
    weights: TitleWeights = TitleWeights.NONE,
    keeps: TitleKeeps = TitleKeeps.NONE,
    films: FilmCollections = noFilms(),
): Day = buildDay(settings, items, n, films, weights, keeps)

internal fun Day.programIds(): List<CanonicalId> = blocks.mapNotNull { (it.content as? Program)?.itemId }

/** Days [from] up to [from] + [count] - 1, in sequence. */
@Suppress("LongParameterList") // The sim's inputs, one for one.
internal fun passDays(
    settings: SchedulerSettings,
    items: List<ScheduleItem>,
    count: Int,
    from: Long = SIM_START,
    weights: TitleWeights = TitleWeights.NONE,
    keeps: TitleKeeps = TitleKeeps.NONE,
): List<Day> = (0 until count).map { passDay(settings, items, from + it, weights, keeps) }

/** The invariants of every sim: the day is whole, never empty, and never the day before again. */
internal fun assertWholeDays(days: List<Day>) {
    for ((index, day) in days.withIndex()) {
        assertTrue(day.programIds().isNotEmpty(), "day ${day.n} has no programme")
        assertEquals(day.startMs, day.blocks.first().startMs)
        assertEquals(day.endMs, day.blocks.last().endMs)
        for (i in 1 until day.blocks.size) assertEquals(day.blocks[i - 1].endMs, day.blocks[i].startMs, "day ${day.n}")
        val before = days.getOrNull(index - 1)?.programIds()
        if (before != null) assertNotEquals(before, day.programIds(), "day ${day.n} repeats the day before")
    }
}

/** The share of [pool] that airs at least once in [days], in percent. */
internal fun coveragePercent(
    days: List<Day>,
    pool: List<ScheduleItem>,
): Int = days.flatMap { it.programIds() }.toSet().size * 100 / pool.size
