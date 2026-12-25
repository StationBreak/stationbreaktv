// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.flow.first
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.schedule.ScheduleItem
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** A switched-on channel as the Lineup changes screen names it: its [number] and [name]. */
data class WhereChannel(
    val id: ChannelId,
    val number: Int,
    val name: String,
) {
    // A channel name is text the viewer may have typed: it never reaches a log.
    override fun toString(): String = "WhereChannel(number=$number)"
}

/** A title's next airing in the days built so far: on [channel] from [startMs]; [onAirNow] when it is on now. */
data class NextAiring(
    val channel: WhereChannel,
    val startMs: Long,
    val onAirNow: Boolean,
)

/**
 * Where a title is in today's lineup (#1627). The two answers are separate on purpose: a built day holds only part of
 * what a channel carries, so a title can be on [carriedBy] channels and still have no [next] airing in the built days.
 * [carriedBy] is in number order; [next] is null when no built day airs the title from now on.
 */
data class Whereabouts(
    val carriedBy: List<WhereChannel>,
    val next: NextAiring?,
)

/** Where titles are in the lineup now. */
fun interface TitleWhereabouts {
    /** For each of [ids] (a movie, a series or an episode) where it is now; null with no lineup to look in. */
    suspend fun of(ids: Set<CanonicalId>): Map<CanonicalId, Whereabouts>?
}

/**
 * [TitleWhereabouts] over the built-in schedule source: the channels whose day pool holds the title (the pool a fill
 * may pick from: a repaired day's recorded tail, less what the household hid) and its first block from now in the days
 * already built. It builds nothing that a tune would not build, and reads only kept days for the airings.
 */
class BuiltInTitleWhereabouts(
    private val source: BuiltInScheduleSource,
    private val library: LibraryRepository,
    private val clock: Clock = Clock.System,
) : TitleWhereabouts {
    override suspend fun of(ids: Set<CanonicalId>): Map<CanonicalId, Whereabouts>? {
        val account = library.activeAccount().first()
        return when {
            account == null -> null
            ids.isEmpty() -> emptyMap()
            else -> whereabouts(account, ids)
        }
    }

    private suspend fun whereabouts(
        account: LibraryAccount,
        ids: Set<CanonicalId>,
    ): Map<CanonicalId, Whereabouts> {
        val now = clock.now()
        val nowMs = now.toEpochMilliseconds()
        val (_, days) = source.chosenDays(account, now)
        val shown = days.filter { it.hiddenAt(nowMs) == null && it.channel.number != null }
        val pools = shown.map { day -> day to day.visiblePool(library, account).holders(ids) }
        val firsts = firstAirings(ids, nowMs)
        return ids.associateWith { id ->
            val carried = pools.filter { id in it.second }.map { (day, _) -> day.whereChannel() }
            Whereabouts(carried.sortedBy { it.number }, firsts[id])
        }
    }

    // The block per title that ends after now and starts first, over every channel of the kept days.
    private suspend fun firstAirings(
        ids: Set<CanonicalId>,
        nowMs: Long,
    ): Map<CanonicalId, NextAiring> {
        val from = Instant.fromEpochMilliseconds(nowMs)
        val window = source.schedule(from, from + WINDOW, ScheduleBuild.CachedOnly)
        val found = HashMap<CanonicalId, NextAiring>()
        for (row in window?.rows.orEmpty()) {
            val channel = WhereChannel(row.channel.id, row.channel.number, row.channel.name)
            for (block in row.blocks.filter { it.endMs > nowMs }) {
                val program = block.airing as? Airing.Program
                for (title in listOfNotNull(program?.itemId, program?.info?.seriesId).filter { it in ids }) {
                    val best = found[title]
                    if (best == null || block.startMs < best.startMs) {
                        found[title] = NextAiring(channel, block.startMs, onAirNow = block.startMs <= nowMs)
                    }
                }
            }
        }
        return found
    }

    private fun ChannelDay.whereChannel() = WhereChannel(channel.id, checkNotNull(channel.number), name)

    private companion object {
        // The built days end at the end of the next broadcast day, so a longer window is cut there anyway.
        val WINDOW = 72.hours
    }
}

// Which of [ids] a pool holds: an item by its own ID (a movie, an episode) or by its series.
private fun List<ScheduleItem>.holders(ids: Set<CanonicalId>): Set<CanonicalId> {
    val held = HashSet<CanonicalId>()
    for (item in this) {
        if (item.id in ids) held += item.id
        if (item.groupId in ids) held += item.groupId
    }
    return held
}
