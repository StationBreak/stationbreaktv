// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId

/**
 * The days an earlier build made, for the build of a changed lineup to take over (#589): a refresh that changes the
 * lineup changes the key of every day of it, but most days are the same (a catalog swap's rules wait for the day
 * boundary, so today of every channel on the air is unchanged, D1). A day is filed under where it was made (the
 * account, the libraries, the channel and its epoch) with the library's content generation and the
 * [LineupDays.DayInput] it was made from, and is taken over only for an equal input (a day on air also when only what
 * it reads of the other channels moved, #1657). A day that has not started is
 * taken over only from the very same library state. A day built while it was on air is taken over from any: a library
 * change waits for the next day, so the day the viewer was shown does not change under them (#1214, D1). Unless the
 * build had nothing to air in any channel ([nothingToAir]): it showed the viewer nothing, so it follows the library
 * (#1414: a first build before the first sync must not leave empty days until 06:00), and nor does a build made during
 * the account's first sync (#1419: its days may be thin but not empty). A day built before it started
 * follows the library as it is when it starts.
 * Anything else is built.
 *
 * Not thread-safe: the caller holds its own lock. What is kept is bounded to what a lineup can take over from: a build
 * drops the days of the same account and libraries from another content generation that have not started (they can
 * never match again) and those of a day that ended a whole day before its own oldest began; and at most three days of
 * each channel of the build are kept (today, tomorrow, one more), least recently used out first, so a TV short of
 * memory pins no dead days.
 */
internal class RememberedDays {
    private data class Where(
        val account: LibraryAccount,
        val libraries: Set<ItemId>,
        val channel: ChannelId,
        val n: Long,
    )

    private class Made(
        val generation: Long,
        val builtAtMs: Long,
        val input: LineupDays.DayInput,
        val day: ChannelDay,
    )

    private val made = LinkedHashMap<Where, Made>(INITIAL_SIZE, 0.75f, true)

    /**
     * The days of [scheduled] that can be taken over, by channel: made for an input equal to [inputs]' (from
     * [LineupDays.dayInputsOf]), from the library [generation], or from any generation when the day was on air when it
     * was built, has started by the clock's [nowMs] and the build had something to air in some channel.
     */
    @Suppress("LongParameterList") // Where the days were made, which days, and the moment that says which started.
    fun reusable(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        generation: Long,
        scheduled: List<Scheduled>,
        inputs: Map<ChannelId, LineupDays.DayInput>,
        nowMs: Long,
        misses: ReuseMisses? = null,
    ): Map<ChannelId, ChannelDay> {
        val found = HashMap<ChannelId, ChannelDay>()
        val onAirBefore = HashMap<ChannelId, ChannelDay>()
        for (s in scheduled) {
            val id = s.channel.id
            val earlier = made[Where(account, libraries, id, s.n)]
            val wanted = inputs[id]
            if (earlier == null || wanted == null) {
                misses?.unseen++
                continue
            }
            val onAir = s.dayStartMs <= nowMs && s.dayStartMs <= earlier.builtAtMs
            // What a leftovers or curated day reads of the other channels moved (one was switched on or off), and
            // nothing else of it did: a day on air stays, and the change reaches the next day (D1, #1657).
            val same = earlier.input == wanted || (onAir && earlier.input.sameButClaims(wanted))
            when {
                !same -> misses?.changed++
                earlier.generation == generation -> found[id] = earlier.day
                onAir -> onAirBefore[id] = earlier.day
                else -> misses?.offAir++
            }
        }
        // #1414: of another generation, only a build that had something to air.
        if (!onAirBefore.values.nothingToAir()) found += onAirBefore
        return found
    }

    /**
     * Files [result], days built when the clock read [nowMs], from the library [generation] for [inputs]; drops what
     * can no longer match. [builtAtMs] is when they count as built for the on-air rule: [nowMs], or [Long.MIN_VALUE]
     * for a build during the account's first sync, whose days are never taken over from another generation (#1419).
     */
    @Suppress("LongParameterList") // Where the days were made, what from, and the moment that says which started.
    fun remember(
        account: LibraryAccount,
        libraries: Set<ItemId>,
        generation: Long,
        inputs: Map<ChannelId, LineupDays.DayInput>,
        result: List<ChannelDay>,
        nowMs: Long,
        builtAtMs: Long = nowMs,
    ) {
        if (result.isEmpty()) return
        // A day of another generation can match again only once it has started; an old day has no lineup left to take
        // it over.
        val oldest = result.minOf { it.epochStartMs }
        made.entries.removeAll {
            val k = it.key
            val day = it.value.day
            k.account == account && k.libraries == libraries &&
                ((it.value.generation != generation && day.epochStartMs > nowMs) || day.endsBefore(oldest))
        }
        for (day in result) {
            val input = inputs[day.channel.id] ?: continue
            made[Where(account, libraries, day.channel.id, day.n)] = Made(generation, builtAtMs, input, day)
        }
        val capacity = inputs.size * DAYS_KEPT
        while (made.size > capacity) made.remove(made.keys.first())
    }

    /** For tests: how many days are remembered. */
    val size: Int get() = made.size

    /** Drops the days of the accounts [of] is true for. */
    fun forget(of: (LibraryAccount) -> Boolean) {
        made.keys.removeAll { of(it.account) }
    }

    // Whether this day ended at least a whole epoch of its own before [startMs].
    private fun ChannelDay.endsBefore(startMs: Long): Boolean = epochStartMs + 2 * settings.epochMs <= startMs

    private companion object {
        /** Today, tomorrow, and one more of every channel of a build. */
        const val DAYS_KEPT = 3
        const val INITIAL_SIZE = 64
    }
}

// Only `claims` (what the day reads of the other channels) may differ: every other field is the day's own rules.
private fun LineupDays.DayInput.sameButClaims(o: LineupDays.DayInput) = copy(claims = null) == o.copy(claims = null)

/**
 * Whether these days of one build have nothing to air between them (#1414): every pool is empty, as a first build
 * before the first sync makes them. One channel with nothing left to air (a leftovers channel) is no such build.
 */
internal fun Collection<ChannelDay>.nothingToAir(): Boolean = all { it.built && it.pool.isEmpty() }

/**
 * The cuts a build must read a snapshot for: those of the days it builds, and all of them when it builds a leftovers
 * channel's day (it claims from the other channels' cuts too). None when every day is taken over ([reused]).
 */
internal fun cutsToRead(
    scheduled: List<Scheduled>,
    reused: Set<ChannelId>,
): List<Cut> {
    val built = scheduled.filter { it.channel.id !in reused }
    val all = built.any { it.channel.source is ChannelSource.Leftovers }
    return (if (all) scheduled else built).map { it.cut }.distinct().sorted()
}

/**
 * The cuts a build reads ([cutsToRead]) and the repaired days it makes from their record alone, with no build: a
 * repaired day not taken over whose cut no other day of the build needs (for a leftovers channel: unless every cut
 * is read anyway). A repaired day whose cut is read anyway is built too, from the snapshot in hand (pool work, no
 * read), so the leftovers claim from it as ever and the set written to disk is the unrepaired build, byte for byte.
 * A day that plays curated passes (rules format 6) is never made from its record alone: its period needs the day's
 * keeps, which only a build gives (a later repair of it lays its tail with them), so its cut is read as any built
 * day's is.
 */
internal fun cutsAndUnbuilt(
    scheduled: List<Scheduled>,
    reused: Set<ChannelId>,
    records: Map<ChannelId, DayRecord>,
): Pair<List<Cut>, Set<ChannelId>> {
    val passes =
        scheduled
            .filter { it.settings.curatedPolicy.playsPasses }
            .mapTo(HashSet()) { it.channel.id }
    val repaired = records.filterValues { it.repair != null }.keys - reused - passes
    if (repaired.isEmpty()) return cutsToRead(scheduled, reused) to emptySet()
    val cuts = cutsToRead(scheduled, reused + repaired)
    // A leftovers day claims from every cut, so it is built only when every cut is read anyway.
    val every = scheduled.mapTo(HashSet()) { it.cut }
    val unbuilt =
        scheduled
            .filter { s ->
                val needs = if (s.channel.source is ChannelSource.Leftovers) every else setOf(s.cut)
                s.channel.id in repaired && !cuts.containsAll(needs)
            }.mapTo(HashSet()) { it.channel.id }
    return cuts to unbuilt
}

/**
 * Why days were not taken over, in channels (#1656), numbers only: [unseen] had no earlier build, [changed] had other
 * day inputs, [offAir] were of another generation and not on air when built (a build made during the first sync is
 * never on air, #1419).
 */
internal class ReuseMisses {
    var unseen = 0
    var changed = 0
    var offAir = 0

    override fun toString() = "unseen=$unseen changed=$changed offAir=$offAir"
}
