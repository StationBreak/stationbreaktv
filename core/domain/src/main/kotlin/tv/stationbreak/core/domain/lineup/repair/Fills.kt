// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.Admitted
import tv.stationbreak.core.domain.lineup.ChannelDay
import tv.stationbreak.core.domain.lineup.GapFill
import tv.stationbreak.core.domain.lineup.fillExclusions
import tv.stationbreak.core.domain.lineup.visiblePool
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.scheduler.Epochs

/**
 * The reads one repair makes of [account]'s library, each once (spec 26): which items have a current row
 * (`currentIds`, asked only for ids not asked before), each day's day pool (`ChannelDay.dayPool`: on a repaired
 * day the tail pool, read by id), and items by id at a day's cut-off ([itemsAt], `scheduleItemsOf`: what a spread
 * day's past airings name that neither pool holds). And the one gap fill, [GapFill.pick] with [fillExclusions], as
 * the schedule source names a gone block: the same inputs give the same pieces. A fill never picks what the household
 * took out of today ([removal], #1611).
 */
internal class Fills(
    private val library: LibraryRepository,
    private val account: LibraryAccount,
    val removal: Removal = Removal.NONE,
) {
    private val known = HashMap<CanonicalId, Boolean>()

    // Answers of an early read ([prime]), kept apart from [known]: only [live] consults them, so every other reader of
    // [known] sees exactly what it would without the early read.
    private val primed = HashMap<CanonicalId, Boolean>()
    private val pools = HashMap<ChannelDay, List<ScheduleItem>>()

    /** How many ids [live] had to read after a [prime] that held answers: a guard, a miss still reads (#684). */
    var primeMisses = 0
        private set

    /**
     * Takes an early read's answers (#684): of each id of [asked], whether it is in [found] (it has a current row when
     * the read ran). An id already primed keeps its first answer. [live] uses them for ids it has no answer of its own
     * for; nothing else reads them.
     */
    fun prime(
        asked: Collection<CanonicalId>,
        found: Set<CanonicalId>,
    ) {
        for (id in asked) primed.putIfAbsent(id, id in found)
    }

    /** Lets the primed answers go: [live] reads again whatever it has no answer of its own for. */
    fun dropPrimed() {
        primed.clear()
    }

    /**
     * The ids of [ids] with a current row: one `currentIds` read of those not asked about yet (and not primed), none if
     * all were.
     */
    suspend fun live(ids: Collection<CanonicalId>): Set<CanonicalId> {
        val unknown = ids.filterTo(HashSet()) { it !in known && it !in primed }
        if (unknown.isNotEmpty()) {
            if (primed.isNotEmpty()) primeMisses += unknown.size
            val found = library.currentIds(account, unknown)
            for (id in unknown) known[id] = id in found
        }
        return ids.filterTo(HashSet()) { (known[it] ?: primed[it]) == true }
    }

    /** Whether [id] has a current row, as [live] last read it (false when it was never asked). */
    fun isLive(id: CanonicalId): Boolean = known[id] == true

    /** The items [ids] as [day] reads them by id at its cut-off (as its tail pool is read); nothing read for none. */
    suspend fun itemsAt(
        day: ChannelDay,
        ids: Set<CanonicalId>,
    ): List<ScheduleItem> {
        if (ids.isEmpty()) return emptyList()
        return library.scheduleItemsOf(account, ids, Epochs.cutoff(day.settings, day.n))
    }

    /**
     * [day]'s day pool: its build's pool, or on a repaired day its tail pool, read by id once; without what the
     * household has hidden since, as the schedule source reads it.
     */
    suspend fun dayPool(day: ChannelDay): List<ScheduleItem> {
        pools[day]?.let { return it }
        return day.visiblePool(library, account).also { pools[day] = it }
    }

    /**
     * The repair fill pool of [day] (ADR-0025): its day pool, and on a repaired day also what the channel admits now
     * ([admitted], null when that is not known).
     */
    suspend fun repairPool(
        day: ChannelDay,
        admitted: Admitted?,
    ): List<ScheduleItem> {
        val dayPool = dayPool(day)
        if (day.record?.repair == null || admitted == null) return dayPool
        val out = LinkedHashMap<CanonicalId, ScheduleItem>()
        for (item in dayPool) out[item.id] = item
        for (item in admitted.pool(day.channel.id)) out.putIfAbsent(item.id, item)
        return out.values.toList()
    }

    /**
     * The gap fill of `[startMs, endMs)` of [day] for the gone item [gone] from [pool]: never [gone], an item with no
     * current row, one the household took out, or one of [fixPieces] (the fix being filled around); each piece
     * airs from its start (media 0).
     */
    @Suppress("LongParameterList") // The pick's inputs, one for one.
    suspend fun pick(
        day: ChannelDay,
        pool: List<ScheduleItem>,
        startMs: Long,
        endMs: Long,
        gone: CanonicalId,
        fixPieces: Set<CanonicalId>,
    ): List<KeptBlock> {
        val live = live(pool.map { it.id })
        val exclude = fillExclusions(pool, live, gone, fixPieces) + removal.barred(day.channel.id, pool)
        val pieces =
            GapFill.pick(day.channel.id, pool, startMs, endMs, exclude) {
                day.settings.isAirable(it.runtimeMs, it.kind)
            }
        return pieces
            .filter { it.endMs > it.startMs }
            .map { KeptBlock(it.startMs, it.endMs, KeptContent.Program(it.item.id, 0)) }
    }
}
