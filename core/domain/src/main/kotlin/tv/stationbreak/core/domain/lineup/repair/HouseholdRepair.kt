// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.ChannelDay
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.model.schedule.ScheduleContent
import tv.stationbreak.core.model.schedule.ScheduleItem

/**
 * Works out the fixes that take what the household removed ([removal]) out of the rest of today (#1611, ADR-0025): the
 * block on air at [atMs] and every one after it that names a removed title. No other block changes.
 *
 * It differs from [LostRepair] on purpose. The item still has its row in the library, so:
 * - it is never matched to a successor: the household's list does not name the new ID, and the title would be back;
 * - its fix always covers the whole block, a slate taking what the fill leaves. Time left uncovered would be composed
 *   as the removed item (`RepairedDay.compose`) and, the row being there, air it;
 * - the programme on air goes too: what has aired of it stays, and the fill starts at [atMs].
 *
 * A removed piece of a recorded fix is replaced in its own place, and the fix's other pieces stay.
 */
internal class HouseholdRepair(
    private val library: LibraryRepository,
    private val account: LibraryAccount,
    private val fills: Fills,
    private val now: AdmittedNow,
    private val atMs: Long,
) {
    private val removal: Removal = fills.removal

    // A programme block of a day that has not ended: its item and where in its media it starts.
    private class Ahead(
        val block: ScheduleBlock,
        val content: ScheduleContent.Program,
    )

    /** The fixes of [today] (the days on air at [atMs]): one per block that names a removed title, or per such fix. */
    suspend fun fixes(today: List<ChannelDay>): List<LostFix> {
        if (removal.isEmpty) return emptyList()
        val ahead = today.map { day -> day to aheadOf(day) }
        val series = seriesOf(ahead)
        return ahead.flatMap { (day, blocks) ->
            val channel = day.channel.id
            val removed = blocks.filter { removal.removes(channel, it.content.itemId, series[it.content.itemId]) }
            removed.groupBy { holdingOf(day, it) }.flatMap { (holding, of) ->
                if (holding == null) of.map { fixOf(day, it) } else listOf(refilled(day, holding, of))
            }
        }
    }

    private fun aheadOf(day: ChannelDay): List<Ahead> =
        day.day.blocks
            .filter { it.endMs > atMs }
            .mapNotNull { block -> (block.content as? ScheduleContent.Program)?.let { Ahead(block, it) } }

    // Each item's series: from the days' own pools, else (a repaired day may keep no pool) from the library's rows.
    private suspend fun seriesOf(ahead: List<Pair<ChannelDay, List<Ahead>>>): Map<CanonicalId, CanonicalId?> {
        val series = HashMap<CanonicalId, CanonicalId?>()
        for ((day, _) in ahead) for (item in day.pool) series[item.id] = item.seriesId
        val unknown = HashSet<CanonicalId>()
        for ((_, blocks) in ahead) blocks.mapTo(unknown) { it.content.itemId }
        unknown -= series.keys
        if (unknown.isNotEmpty()) {
            for ((id, info) in library.programInfo(account, unknown)) series[id] = info.seriesId
        }
        return series
    }

    // The recorded fix [ahead]'s block is a piece of, or the rest of. A fix recorded over the same time that the day
    // does not show (its block is not the day's) is none: the block is the day's own.
    private fun holdingOf(
        day: ChannelDay,
        ahead: Ahead,
    ): LostFix? {
        val block = ahead.block
        return day.record?.fixHolding(block.startMs)?.takeIf { fix ->
            val piece = fix.pieces.any { it.startMs == block.startMs && it.endMs == block.endMs }
            block.endMs <= fix.blockEndMs && (piece || block.startMs in day.fixRemainders)
        }
    }

    private suspend fun fixOf(
        day: ChannelDay,
        ahead: Ahead,
    ): LostFix {
        val block = ahead.block
        val pieces = replacement(day, ahead, emptySet())
        // The fix patches the day as it shows now: of the seq its record shows, or 0 on a day as built.
        val seq = day.record?.seq ?: 0L
        val gone = ahead.content.itemId
        return LostFix(
            day.channel.id,
            day.n,
            day.epochEndMs,
            block.startMs,
            block.endMs,
            gone,
            pieces,
            seq,
            household = true,
        )
    }

    // [holding] with each of its [removed] blocks replaced in place.
    private suspend fun refilled(
        day: ChannelDay,
        holding: LostFix,
        removed: List<Ahead>,
    ): LostFix {
        val around = holding.pieces.mapNotNullTo(HashSet()) { it.programId() }
        val replaced = LinkedHashMap<Long, List<KeptBlock>>()
        for (ahead in removed) {
            val pieces = replacement(day, ahead, around)
            pieces.mapNotNullTo(around) { it.programId() }
            replaced[ahead.block.startMs] = pieces
        }
        val pieces = holding.pieces.flatMap { replaced.remove(it.startMs) ?: listOf(it) }
        // What is left to place is the fix's rest, which no piece covers and which comes last.
        return holding.copy(pieces = pieces + replaced.values.flatten(), household = true)
    }

    // What airs in [ahead]'s whole block: what has aired of it, the fill from [atMs] (or the block's start) and a slate
    // to the block's end.
    private suspend fun replacement(
        day: ChannelDay,
        ahead: Ahead,
        around: Set<CanonicalId>,
    ): List<KeptBlock> {
        val block = ahead.block
        val item = ahead.content.itemId
        val cutMs = maxOf(block.startMs, atMs)
        val out = ArrayList<KeptBlock>()
        if (cutMs > block.startMs) {
            out += KeptBlock(block.startMs, cutMs, KeptContent.Program(item, ahead.content.mediaStartOffsetMs))
        }
        out += fills.pick(day, poolOf(day), cutMs, block.endMs, item, around)
        val covered = out.lastOrNull()?.endMs ?: cutMs
        if (covered < block.endMs) out += KeptBlock(covered, block.endMs, KeptContent.Slate)
        return out
    }

    // The repair fill pool (ADR-0025): on a repaired day what the channel admits now is read too.
    private suspend fun poolOf(day: ChannelDay): List<ScheduleItem> {
        val admitted = if (day.record?.repair == null) null else now.admitted()
        return fills.repairPool(day, admitted)
    }
}
