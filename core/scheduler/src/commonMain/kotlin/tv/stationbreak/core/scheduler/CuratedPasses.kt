// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.model.ordering.fnv1a64
import tv.stationbreak.core.model.ordering.mulHigh
import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.SchedulerSettings
import tv.stationbreak.core.model.schedule.TitleKeeps

/**
 * Curated passes (rules format 6, and 7 with the fair walk; docs/rules-format.md, "Curated passes, version 6", and
 * docs/adr/0034-curated-passes-format-6.md). A day is a pure function of the settings, the pool, the side inputs and
 * the epoch index: nothing is stored, and day `n + 1` never needs day `n`.
 */
internal object CuratedPasses {
    /** An epoch index, not a date; a constant of the format that no client may change. */
    const val ORIGIN = 20_760L

    /** A curated day in a file that says 6 takes fewer items than this (the list as given), so sums stay below 2^53. */
    const val ITEM_LIMIT = 1 shl 24

    // `fnv1a64` of "stationbreak.curated.pass.v6" keeps a pass seed apart from a version 5 day seed.
    internal val TAG: ULong = fnv1a64("stationbreak.curated.pass.v6".encodeToByteArray())

    // Passes apply when L > 1.5 epochs, that is 2 * L > 3 * epochMs.
    private const val THRESHOLD_TWICE = 3L
    private const val LADDER_PARTS = 4L

    /**
     * The cycle of the pass the day is in, and the run the day starts at. [length] (`L`), [rung] (`Lr`),
     * [periodEpochs] (`P`), [pass] (`p`), [pos] and the walk's [groups] are read by the tests only.
     */
    @Suppress("LongParameterList") // The plan's facts, one for one.
    class Plan(
        val cycle: List<Run>,
        val startRun: Int,
        val length: Long,
        val rung: Long,
        val periodEpochs: Long,
        val pass: Long,
        val pos: Long,
        val groups: List<WalkGroup>,
    )

    /**
     * One group's runs, formed without the seed. [length] is the slots of the runs that fit an epoch, weight not
     * applied; [series] is true for a series group (its episodes pair).
     */
    private class PassGroup(
        val id: CanonicalId,
        val items: List<ScheduleItem>,
        val series: Boolean,
        val weight: Int,
        val runs: List<Run>,
        val length: Long,
    )

    /**
     * The plan of day [n], or null when the day is laid out the version 5 way: the policy is
     * [CuratedPolicy.PerDay], or the pass is 1.5 epochs or shorter. [pool] is the pool of the day after the trim
     * window; [keeps] are the same keeps, which only the period reads. [onStep] is a test seam (see [walkGroups]).
     */
    @Suppress("LongParameterList") // The day's inputs, one for one, and the test seam.
    fun of(
        settings: SchedulerSettings,
        pool: List<ScheduleItem>,
        n: Long,
        groups: GroupRules,
        keeps: TitleKeeps,
        onStep: ((WalkStep) -> Unit)? = null,
    ): Plan? {
        if (!settings.curatedPolicy.playsPasses) return null
        val pairUpToMs = checkNotNull(settings.curated) { "The curated order needs its tuning" }.pairUpToMs
        val epochMs = settings.epochMs
        val passGroups = passGroups(settings, pool, groups, pairUpToMs)
        var length = 0L
        var rung = 0L
        for (group in passGroups) {
            length += group.weight * group.length
            val cap = if (group.series) keeps[group.id] else null
            rung += group.weight * (if (cap == null) group.length else maxOf(cap, group.length))
        }
        return if (length * 2 <= THRESHOLD_TWICE * epochMs) {
            null
        } else {
            planOf(settings, passGroups, n, length, rung, onStep)
        }
    }

    @Suppress("LongParameterList") // The pass's inputs, one for one, and the test seam.
    private fun planOf(
        settings: SchedulerSettings,
        passGroups: List<PassGroup>,
        n: Long,
        length: Long,
        rung: Long,
        onStep: ((WalkStep) -> Unit)?,
    ): Plan {
        val epochMs = settings.epochMs
        val periods = period(rung, epochMs)
        val k = n - ORIGIN
        val pass = k.floorDiv(periods)
        val pos = (k.mod(periods) * epochMs).mod(length)
        val passSeed = Epochs.seedN(Seed(settings.seed.value xor TAG), pass)
        val walk = ArrayList<WalkGroup>(passGroups.size)
        for (group in passGroups) walk.add(walkGroupOf(group, passSeed))
        val fairPassMs = length.takeIf { settings.curatedPolicy == CuratedPolicy.PassesFair }
        val cycle = walkGroups(walk, settings, onStep, fairPassMs).filter { Timeline.slotMs(settings, it) <= epochMs }
        return Plan(cycle, Timeline.startRunAt(settings, cycle, pos), length, rung, periods, pass, pos, walk)
    }

    /** The period `P` in epochs: `m = ceil(Lr / E)` rounded up to a multiple of a quarter of its top power of two. */
    internal fun period(
        rung: Long,
        epochMs: Long,
    ): Long {
        val m = (rung + epochMs - 1) / epochMs
        val step = maxOf(1L, m.takeHighestOneBit() / LADDER_PARTS)
        return (m + step - 1) / step * step
    }

    private fun passGroups(
        settings: SchedulerSettings,
        pool: List<ScheduleItem>,
        groups: GroupRules,
        pairUpToMs: Long,
    ): List<PassGroup> =
        membersOf(pool, groups).map { (id, items) ->
            val kind = groups.kind(items.first())
            sortGroup(items, kind)
            val runs = formRuns(items, kind == GroupKind.Series, pairUpToMs)
            var length = 0L
            for (run in runs) {
                val slot = Timeline.slotMs(settings, run)
                if (slot <= settings.epochMs) length += slot
            }
            PassGroup(id, items, kind == GroupKind.Series, groupWeight(items, groups), runs, length)
        }

    // The group's runs rotated to start at run mulHigh(key, runCount), repeated once per unit of weight.
    private fun walkGroupOf(
        group: PassGroup,
        passSeed: ULong,
    ): WalkGroup {
        val key = Orderings.shuffleKey(passSeed, group.id)
        val count = group.runs.size
        val first = mulHigh(key, count.toULong()).toInt()
        val rotated = ArrayList<Run>(count * group.weight)
        repeat(group.weight) { for (offset in 0 until count) rotated.add(group.runs[(first + offset) % count]) }
        return WalkGroup(group.id, key, group.items, group.weight, group.series, rotated)
    }
}
