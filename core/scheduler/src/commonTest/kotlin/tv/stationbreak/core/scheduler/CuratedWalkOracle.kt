// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.schedule.SchedulerSettings

/*
 * The walk of `curated` as it was before #1303 (the single waiting heap ordered by `last`), copied verbatim from
 * CuratedWalk.kt at origin/main and kept as a test-only oracle: the format 6 walk now shares the heap code of the fair
 * walk, and `CuratedWalkOracleTest` checks that its order did not change. Only fixed groups (format 6 passes) are
 * walked.
 */
private const val JITTER_MS = 5_400_000L
private const val PASS_SCALE = 6L
private const val NEVER = Long.MIN_VALUE

/**
 * The walk over groups that are already built. Two heaps keep a step to O(log g) (see [OracleGroupHeap]). [onStep] is a
 * test seam: it is null in the app, and a step is only described when it is set.
 */
internal fun oracleWalkGroups(
    groups: List<WalkGroup>,
    settings: SchedulerSettings,
    onStep: ((WalkStep) -> Unit)? = null,
): List<Run> {
    val state = OracleWalkState(groups)
    val ready = OracleGroupHeap(state, byLast = false)
    val waiting = OracleGroupHeap(state, byLast = true)
    var remaining = 0
    for (index in groups.indices) {
        remaining += groups[index].units
        if (groups[index].units > 0) ready.push(index)
    }
    val runs = ArrayList<Run>()
    val tuning = checkNotNull(settings.curated) { "The curated order needs its tuning" }
    var clock = 0L
    while (remaining > 0) {
        // A group that aired long enough ago is ready again; the one that aired longest ago is the first to be.
        while (waiting.size > 0 && clock - state.last[waiting.peek()] >= tuning.repeatGapMs) ready.push(waiting.pop())
        val readyNow = if (onStep != null) ready.members().map { groups[it].id } else emptyList()
        val relaxed = ready.size == 0
        val chosen = if (relaxed) waiting.pop() else ready.pop()
        val run = groups[chosen].fixed?.let { it[state.next[chosen]++] } ?: error("the oracle walks fixed groups only")
        runs.add(run)
        remaining -= if (groups[chosen].fixed != null) 1 else run.items.size
        state.last[chosen] = clock
        val slot = Timeline.slotMs(settings, run)
        val passBefore = state.pass[chosen]
        state.pass[chosen] += run.runtimeMs * PASS_SCALE / state.groups[chosen].weight
        if (onStep != null) {
            val ids = run.items.map { it.id }
            onStep(WalkStep(clock, readyNow, relaxed, groups[chosen].id, ids, slot, passBefore, state.pass[chosen]))
        }
        clock += slot
        if (state.next[chosen] < state.groups[chosen].units) waiting.push(chosen)
    }
    return runs
}

private class OracleWalkState(
    val groups: List<WalkGroup>,
) {
    val pass = LongArray(groups.size)
    val last = LongArray(groups.size)
    val next = IntArray(groups.size)

    init {
        for (index in groups.indices) {
            pass[index] = (groups[index].key % JITTER_MS.toULong()).toLong() * PASS_SCALE / groups[index].weight
            last[index] = NEVER
        }
    }

    /** True when group [a] goes before group [b] on the shared ties: smaller pass, then key, then ID bytes. */
    fun beforeByPass(
        a: Int,
        b: Int,
    ): Boolean {
        val order =
            when {
                pass[a] != pass[b] -> pass[a].compareTo(pass[b])
                groups[a].key != groups[b].key -> groups[a].key.compareTo(groups[b].key)
                else -> groups[a].id.value.compareTo(groups[b].id.value)
            }
        return order < 0
    }
}

/**
 * A binary heap of group indices. Ready groups are ordered by (pass, key, ID bytes); waiting groups by (last, pass,
 * key, ID bytes), so the first of the waiting is both the next to become ready and, when none is ready, the longest
 * gap. A written-out heap, not a priority queue with a comparator, because it runs once per run of the day.
 */
private class OracleGroupHeap(
    private val state: OracleWalkState,
    private val byLast: Boolean,
) {
    private val items = IntArray(state.groups.size)
    var size = 0
        private set

    fun peek(): Int = items[0]

    /** The groups in the heap, in no order: only the test seam asks. */
    fun members(): List<Int> = items.take(size)

    fun push(group: Int) {
        var at = size++
        while (at > 0) {
            val parent = (at - 1) / 2
            if (!before(group, items[parent])) break
            items[at] = items[parent]
            at = parent
        }
        items[at] = group
    }

    fun pop(): Int {
        val top = items[0]
        val moved = items[--size]
        var at = 0
        var child = firstChild(at)
        while (child < size && before(items[child], moved)) {
            items[at] = items[child]
            at = child
            child = firstChild(at)
        }
        if (size > 0) items[at] = moved
        return top
    }

    // The child of [at] that goes first; at or past [size] when [at] is a leaf.
    private fun firstChild(at: Int): Int {
        val left = 2 * at + 1
        return if (left + 1 < size && before(items[left + 1], items[left])) left + 1 else left
    }

    private fun before(
        a: Int,
        b: Int,
    ): Boolean {
        if (byLast && state.last[a] != state.last[b]) return state.last[a] < state.last[b]
        return state.beforeByPass(a, b)
    }
}
