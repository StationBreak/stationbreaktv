// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ordering.mulHigh
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.SchedulerSettings

/** The jitter of a group's first pass: its key modulo 90 minutes of airtime, in milliseconds. */
private const val JITTER_MS = 5_400_000L

/** A pass counts airtime in sixths of a millisecond, so that a weight of 2 or 3 divides it without a remainder loss. */
private const val PASS_SCALE = 6L

/** The saturation rule of the fair walk: a group is saturated when `units * gap` is above 3/4 of the pass. */
private const val SATURATED_NUM = 3L
private const val SATURATED_DEN = 4L

/** The gap of a saturated group is 3/5 (0.6) of the pass divided by its turns. */
private const val SPREAD_NUM = 3L
private const val SPREAD_DEN = 5L

/** Nothing has aired yet: the `last(g)` of a group that has not had a turn. */
private const val NEVER = Long.MIN_VALUE

/** Operands below 2^32 have products below 2^64, so the 128-bit compare is not needed. */
private const val SMALL_OPERAND_BITS = 32

/**
 * One group of the curated walk: its [id], its [key] (`splitmix64(seed_n + fnv1a64(id))`), its [queue] already in
 * the order it airs (rotated to start at `key mod size`; unused when [fixed] is set, where it only lists the members),
 * its [weight] (1 to 3) and whether its episodes [pairs].
 */
internal class WalkGroup(
    val id: CanonicalId,
    val key: ULong,
    val queue: List<ScheduleItem>,
    val weight: Int,
    val pairs: Boolean,
    /** Version 6: the group's runs, already formed, rotated and repeated by weight; null in a per-day walk. */
    val fixed: List<Run>? = null,
) {
    /** The turns the group has: its runs when they are fixed, else its items. */
    val units: Int get() = fixed?.size ?: queue.size
}

/**
 * One step of the walk as a test sees it (docs/rules-format/vectors/key-order-v3.json, `walk`): the [clock] before the
 * step, the groups [ready] then (empty when the step is [relaxed], taking the longest gap), the [chosen] group, its
 * [run], the [slotMs] the run takes on the clock and the group's pass before and after.
 */
@Suppress("LongParameterList") // One field per column of the vectors' walk trace.
internal class WalkStep(
    val clock: Long,
    val ready: List<CanonicalId>,
    val relaxed: Boolean,
    val chosen: CanonicalId,
    val run: List<CanonicalId>,
    val slotMs: Long,
    val passBefore: Long,
    val passAfter: Long,
)

/**
 * The runs of the `curated` order (docs/rules-format.md, "curated") for [pool] on the day with the seed [seedN]:
 * every group of the pool takes turns, the group with the least airtime first, no group again within
 * `curated.repeatGapMs` while another can go, episodes of at most `curated.pairUpToMs` in pairs. Whole numbers
 * only; the result is a function of the pool as a set, the seed, the group rules and the settings.
 */
internal fun curatedRuns(
    pool: List<ScheduleItem>,
    seedN: ULong,
    groups: GroupRules,
    settings: SchedulerSettings,
    onStep: ((WalkStep) -> Unit)? = null,
): List<Run> {
    val members = membersOf(pool, groups)
    val walkGroups = ArrayList<WalkGroup>(members.size)
    for ((id, items) in members) walkGroups.add(walkGroupOf(id, items, seedN, groups))
    return walkGroups(walkGroups, settings, onStep)
}

private fun walkGroupOf(
    id: CanonicalId,
    items: ArrayList<ScheduleItem>,
    seedN: ULong,
    groups: GroupRules,
): WalkGroup {
    val kind = groups.kind(items.first())
    sortGroup(items, kind)
    val key = Orderings.shuffleKey(seedN, id)
    val size = items.size
    val start = (key % size.toULong()).toInt()
    val queue = ArrayList<ScheduleItem>(size)
    for (offset in 0 until size) queue.add(items[(start + offset) % size])
    return WalkGroup(id, key, queue, groupWeight(items, groups), kind == GroupKind.Series)
}

/** The pool's groups: group ID to members, in no order. */
internal fun membersOf(
    pool: List<ScheduleItem>,
    groups: GroupRules,
): HashMap<CanonicalId, ArrayList<ScheduleItem>> {
    val members = HashMap<CanonicalId, ArrayList<ScheduleItem>>()
    for (item in pool) members.getOrPut(groups.groupId(item)) { ArrayList() }.add(item)
    return members
}

/** Puts a group's members in the order of its queue before the rotation: step 2 of the walk. */
internal fun sortGroup(
    items: ArrayList<ScheduleItem>,
    kind: GroupKind,
) {
    when (kind) {
        GroupKind.Series -> items.sortWith(Orderings.inGroupKey)
        GroupKind.Collection -> items.sortWith(Orderings.releaseKey)
        GroupKind.Single -> Unit
    }
}

/** The weight of a group: the largest weight of a member's title (step 3 of the walk). */
internal fun groupWeight(
    items: List<ScheduleItem>,
    groups: GroupRules,
): Int {
    var weight = 1
    for (item in items) {
        val w = groups.weights[item.seriesId ?: item.id]
        if (w > weight) weight = w
    }
    return weight
}

/** The pairing rule: two episodes of a series pair when both are at most [pairUpToMs] long. */
private fun pairs(
    first: ScheduleItem,
    second: ScheduleItem,
    pairUpToMs: Long,
): Boolean = first.runtimeMs <= pairUpToMs && second.runtimeMs <= pairUpToMs

/**
 * The runs of a group in its queue order [items], left to right, with the pairing rule of the walk. The seed has no
 * part in it: a per-day walk pairs from a rotated queue instead (see [WalkState.take]).
 */
internal fun formRuns(
    items: List<ScheduleItem>,
    pairing: Boolean,
    pairUpToMs: Long,
): List<Run> {
    val runs = ArrayList<Run>(items.size)
    var at = 0
    while (at < items.size) {
        val paired = pairing && at + 1 < items.size && pairs(items[at], items[at + 1], pairUpToMs)
        runs.add(Run(if (paired) listOf(items[at], items[at + 1]) else listOf(items[at])))
        at += if (paired) 2 else 1
    }
    return runs
}

/**
 * The walk over groups that are already built. Heaps keep a step to O(log g) (see [GroupHeap]). [onStep] is a test
 * seam: it is null in the app, and a step is only described when it is set.
 *
 * [fairPassMs] is null for the version 6 walk (a group's tab advances by `runtimeMs * 6 / weight`) and the pass
 * length `L` in milliseconds for the version 7 walk (docs/rules-format.md, "The fair walk, version 7"): every group's
 * runs are [WalkGroup.fixed], its j-th run has the tab `(j * JIT + jit) / u`, and a saturated group has its own gap.
 */
internal fun walkGroups(
    groups: List<WalkGroup>,
    settings: SchedulerSettings,
    onStep: ((WalkStep) -> Unit)? = null,
    fairPassMs: Long? = null,
): List<Run> {
    val tuning = checkNotNull(settings.curated) { "The curated order needs its tuning" }
    val state = WalkState(groups, tuning.repeatGapMs, fairPassMs)
    val ready = GroupHeap(state, HeapOrder.Pass)
    val waiting = WaitingGroups(state)
    var remaining = 0
    for (index in groups.indices) {
        remaining += groups[index].units
        if (groups[index].units > 0) ready.push(index)
    }
    val runs = ArrayList<Run>()
    var clock = 0L
    while (remaining > 0) {
        // A group that aired long enough ago is ready again; the one that aired longest ago is the first to be.
        waiting.wake(clock, ready)
        val readyNow = if (onStep != null) ready.members().map { groups[it].id } else emptyList()
        val relaxed = ready.size == 0
        val chosen = if (relaxed) waiting.takeLongestAgo() else ready.pop()
        val passBefore = state.passOf(chosen)
        val run = groups[chosen].fixed?.let { it[state.next[chosen]++] } ?: state.take(chosen, tuning.pairUpToMs)
        runs.add(run)
        remaining -= if (groups[chosen].fixed != null) 1 else run.items.size
        state.last[chosen] = clock
        val slot = Timeline.slotMs(settings, run)
        if (!state.fair) state.pass[chosen] += run.runtimeMs * PASS_SCALE / state.groups[chosen].weight
        if (onStep != null) {
            val ids = run.items.map { it.id }
            onStep(WalkStep(clock, readyNow, relaxed, groups[chosen].id, ids, slot, passBefore, state.passOf(chosen)))
        }
        clock += slot
        if (state.next[chosen] < state.groups[chosen].units) waiting.push(chosen)
    }
    return runs
}

/**
 * The saturation rule of the fair walk: a group with [units] turns (`u`) in a pass of [passMs] (`L`) keeps the gap
 * [gapMs] when `u * gap <= 0.75 * L`, else the gap `0.6 * L / u`: a pool that cannot keep its gap is spread evenly
 * instead. Bounds: `u` is below 3 * 2^24 (ITEM_LIMIT items, weight 3), `gap` is at most 86.4e6 and `L` below 4.4e15,
 * so every product here is below 2^61 and fits in a Long.
 */
internal fun fairGapMs(
    units: Int,
    passMs: Long,
    gapMs: Long,
): Long {
    val turns = units.toLong()
    val saturated = turns * gapMs * SATURATED_DEN > SATURATED_NUM * passMs
    return if (saturated) SPREAD_NUM * passMs / (SPREAD_DEN * turns) else gapMs
}

/**
 * Compares the fractions `a / u` and `b / v` (a, b, u, v not negative) by cross-multiplication: the sign of
 * `a * v - b * u`. Bounds: `a = j * JIT + jit` is below 2^49 (j below 3 * 2^24, JIT 5.4e6) and `u` below 2^26, so a
 * product is below 2^75, which a Long cannot hold for the largest pools (it can while `u` is at most 2^20, every real
 * pool). The product is compared as 128 bits, high half first, so no input overflows.
 */
internal fun compareFractions(
    a: Long,
    u: Long,
    b: Long,
    v: Long,
): Int {
    val left = a.toULong() * v.toULong()
    val right = b.toULong() * u.toULong()
    // Every operand below 2^32: both products fit in 64 bits, so the high halves are zero (speed only).
    if ((a or u or b or v) ushr SMALL_OPERAND_BITS == 0L) return left.compareTo(right)
    val leftHigh = mulHigh(a.toULong(), v.toULong())
    val rightHigh = mulHigh(b.toULong(), u.toULong())
    return if (leftHigh != rightHigh) leftHigh.compareTo(rightHigh) else left.compareTo(right)
}

private class WalkState(
    val groups: List<WalkGroup>,
    repeatGapMs: Long,
    fairPassMs: Long?,
) {
    val fair = fairPassMs != null
    val pass = LongArray(groups.size)
    val last = LongArray(groups.size)
    val next = IntArray(groups.size)

    /** Each group's jitter, `key mod 5,400,000`. */
    val jitter = LongArray(groups.size)

    /** Each group's own repeat gap: the tuning's, or the saturation rule's in the fair walk. */
    val gap = LongArray(groups.size)

    init {
        for (index in groups.indices) {
            val group = groups[index]
            jitter[index] = (group.key % JITTER_MS.toULong()).toLong()
            pass[index] = jitter[index] * PASS_SCALE / group.weight
            last[index] = NEVER
            gap[index] = repeatGapMs
            if (fairPassMs != null && group.units > 0) gap[index] = fairGapMs(group.units, fairPassMs, repeatGapMs)
        }
    }

    /** The group's pass: its tab in sixths of a millisecond, or in the fair walk the numerator `j * JIT + jit`. */
    fun passOf(index: Int): Long = if (fair) next[index] * JITTER_MS + jitter[index] else pass[index]

    /** The next run of group [index]: its next item, and the one after it when the two are short episodes. */
    fun take(
        index: Int,
        pairUpToMs: Long,
    ): Run {
        val group = groups[index]
        val first = group.queue[next[index]]
        val canPair = group.pairs && next[index] + 1 < group.queue.size
        if (canPair) {
            val second = group.queue[next[index] + 1]
            if (pairs(first, second, pairUpToMs)) {
                next[index] += 2
                return Run(listOf(first, second))
            }
        }
        next[index]++
        return Run(listOf(first))
    }

    /** True when group [a] goes before group [b] on the shared ties: smaller pass, then key, then ID bytes. */
    fun beforeByPass(
        a: Int,
        b: Int,
    ): Boolean {
        val byPass =
            if (fair) {
                compareFractions(passOf(a), groups[a].units.toLong(), passOf(b), groups[b].units.toLong())
            } else {
                pass[a].compareTo(pass[b])
            }
        val order =
            when {
                byPass != 0 -> byPass
                groups[a].key != groups[b].key -> groups[a].key.compareTo(groups[b].key)
                else -> groups[a].id.value.compareTo(groups[b].id.value)
            }
        return order < 0
    }
}

/**
 * What a [GroupHeap] puts first, then by (pass, key, ID bytes): the smallest pass, the earliest `last`, or the earliest
 * `last + gap`.
 */
private enum class HeapOrder { Pass, Last, ReadyAt }

/**
 * The groups that are waiting out their gap, in two heaps: by `last + gap` (the first to be ready again) and by `last`
 * (the one that aired longest ago, when none is ready). A group is in both, and leaves both together. With one gap for
 * every group the two orders are the same.
 */
private class WaitingGroups(
    private val state: WalkState,
) {
    private val readyAgain = GroupHeap(state, HeapOrder.ReadyAt)
    private val longestAgo = GroupHeap(state, HeapOrder.Last)

    fun push(group: Int) {
        readyAgain.push(group)
        longestAgo.push(group)
    }

    /** Moves every group whose gap is over at [clock] to [ready]. */
    fun wake(
        clock: Long,
        ready: GroupHeap,
    ) {
        while (readyAgain.size > 0 && clock - state.last[readyAgain.peek()] >= state.gap[readyAgain.peek()]) {
            val back = readyAgain.pop()
            longestAgo.remove(back)
            ready.push(back)
        }
    }

    /** The group that aired longest ago, taken out of both heaps. */
    fun takeLongestAgo(): Int = longestAgo.pop().also { readyAgain.remove(it) }
}

/**
 * A binary heap of group indices, ordered as [order] says; ties go by (pass, key, ID bytes). Ready groups are ordered
 * by pass; waiting groups by `last` (the longest gap, when none is ready) or by `last + gap` (the next to be ready).
 * It knows where each group sits, so a group can be taken out of the middle. A written-out heap, not a priority queue
 * with a comparator, because it runs once per run of the day.
 */
private class GroupHeap(
    private val state: WalkState,
    private val order: HeapOrder,
) {
    private val items = IntArray(state.groups.size)
    private val at = IntArray(state.groups.size)
    var size = 0
        private set

    fun peek(): Int = items[0]

    /** The groups in the heap, in no order: only the test seam asks. */
    fun members(): List<Int> = items.take(size)

    fun push(group: Int) = siftUp(size++, group)

    fun pop(): Int = items[0].also { remove(it) }

    /** Takes [group], which must be in the heap, out. */
    fun remove(group: Int) {
        val hole = at[group]
        val moved = items[--size]
        if (hole < size) {
            siftDown(hole, moved)
            if (items[hole] == moved) siftUp(hole, moved)
        }
    }

    private fun place(
        index: Int,
        group: Int,
    ) {
        items[index] = group
        at[group] = index
    }

    private fun siftUp(
        start: Int,
        group: Int,
    ) {
        var index = start
        while (index > 0) {
            val parent = (index - 1) / 2
            if (!before(group, items[parent])) break
            place(index, items[parent])
            index = parent
        }
        place(index, group)
    }

    private fun siftDown(
        start: Int,
        group: Int,
    ) {
        var index = start
        var child = firstChild(index)
        while (child < size && before(items[child], group)) {
            place(index, items[child])
            index = child
            child = firstChild(index)
        }
        place(index, group)
    }

    // The child of [index] that goes first; at or past [size] when [index] is a leaf.
    private fun firstChild(index: Int): Int {
        val left = 2 * index + 1
        return if (left + 1 < size && before(items[left + 1], items[left])) left + 1 else left
    }

    private fun before(
        a: Int,
        b: Int,
    ): Boolean {
        val keyA = waitKey(a)
        val keyB = waitKey(b)
        return if (keyA != keyB) keyA < keyB else state.beforeByPass(a, b)
    }

    // 0 for every group in a ready heap, so its order is the shared ties alone.
    private fun waitKey(group: Int): Long =
        when (order) {
            HeapOrder.Pass -> 0L
            HeapOrder.Last -> state.last[group]
            HeapOrder.ReadyAt -> state.last[group] + state.gap[group]
        }
}
