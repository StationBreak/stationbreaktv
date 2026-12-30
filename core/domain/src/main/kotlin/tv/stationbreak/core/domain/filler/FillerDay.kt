// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.model.schedule.ScheduleContent

/** The longest gap a channel's filler fills: the guide shows a shorter slate as a station break (#1916). */
const val FILLER_SLOT_MAX_MS: Long = 15 * 60_000L

/**
 * Filler laid onto a built day (ADR-0037, accepted; #91). Pure: the day's blocks go in and the blocks with filler come
 * out, from the channel's `seed`, number and the eligible [FillerItem] pool (the caller has already worked out each
 * tier). A filler block is a program block whose item is a filler item, so no new block kind exists. `LineupDays` lays
 * it on a built day and on a repaired day's tail.
 */
internal object FillerDay {
    /**
     * The longest one `betweenEveryN` slot may be: a slot is a short bumper, not a second feature. A default, kept in
     * one place so it can change.
     */
    const val SLOT_MAX_MS: Long = FILLER_SLOT_MAX_MS

    /**
     * The gap a `betweenEveryN` slot leaves for the station-ID card when no filler item fits it (#1854): short enough
     * to stay the ident alone (under `StationIdSequence.LONG_GAP_MS`, 20 s, in feature:live). The card works with no
     * filler source (ADR-0037, section 7).
     */
    const val STATION_ID_MS: Long = 15_000L

    /**
     * `padToGrid`: every slate of [blocks] is packed with filler ([FillerPacker.packGap]) and what is left stays a
     * slate. No program moves, so no later program shifts and the day still ends where it did.
     */
    fun padToGrid(
        blocks: List<ScheduleBlock>,
        seed: ULong,
        channelNumber: Int,
        pool: List<FillerItem>,
    ): List<ScheduleBlock> =
        blocks.flatMap { block ->
            if (block.content != ScheduleContent.Slate) return@flatMap listOf(block)
            val packed = FillerPacker.packGap(seed, channelNumber, pool, block.startMs, block.endMs)
            packed.pieces.map { ScheduleBlock(it.startMs, it.endMs, ScheduleContent.Program(it.id)) } +
                listOfNotNull(packed.slate?.let { ScheduleBlock(it.first, it.last + 1, ScheduleContent.Slate) })
        }

    /**
     * `betweenEveryN`: after every [every]th program of the day (filler and slates are not counted) one filler item is
     * aired, the first of the walk order that fits the room: the time left to [dayEndMs], at most [SLOT_MAX_MS]. When
     * none fits (or the pool is empty) and [stationIds] is on, the slot is a [STATION_ID_MS] slate, the station-ID
     * card's gap, if the day has that much room. The slot is part of the run: every later block moves later by its
     * length, and a program that no longer ends by [dayEndMs] is dropped with all after it, the day closing on a
     * slate. An existing slate keeps its length and moves with the programs. With [leading] the first slot comes before
     * the first block, for a repaired day's tail that follows the show on air when it was rebuilt (#1862).
     */
    @Suppress("LongParameterList") // The day, the rule's N and the packer's own inputs, one for one.
    fun betweenEveryN(
        blocks: List<ScheduleBlock>,
        dayEndMs: Long,
        every: Int,
        seed: ULong,
        channelNumber: Int,
        pool: List<FillerItem>,
        stationIds: Boolean,
        leading: Boolean = false,
    ): List<ScheduleBlock> {
        require(every >= 1) { "Every is a whole number of 1 or more" }
        val out = ArrayList<ScheduleBlock>()
        var cursor = blocks.firstOrNull()?.startMs ?: return blocks
        val slots = Slots(dayEndMs, seed, channelNumber, pool, stationIds)
        if (leading) cursor = slots.laid(out, cursor)
        var programs = 0
        for (block in blocks) {
            val end = cursor + block.lengthMs
            if (end > dayEndMs) break
            out += ScheduleBlock(cursor, end, block.content)
            cursor = end
            if (block.content is ScheduleContent.Program && ++programs % every == 0) cursor = slots.laid(out, cursor)
        }
        if (cursor < dayEndMs) out += ScheduleBlock(cursor, dayEndMs, ScheduleContent.Slate)
        return out
    }

    // What a `betweenEveryN` slot is made of: the day's end, the packer's inputs and whether the station-ID gap is on.
    private class Slots(
        private val dayEndMs: Long,
        private val seed: ULong,
        private val channelNumber: Int,
        private val pool: List<FillerItem>,
        private val stationIds: Boolean,
    ) {
        // Adds the slot at [at] to [out] and returns where the run goes on: a filler item that fits, else the
        // station-ID gap, else nothing.
        fun laid(
            out: MutableList<ScheduleBlock>,
            at: Long,
        ): Long {
            val room = minOf(dayEndMs - at, SLOT_MAX_MS)
            val pick = FillerPacker.pickOne(seed, channelNumber, pool, at, room)
            val slot =
                when {
                    pick != null -> ScheduleBlock(at, at + pick.runtimeMs, ScheduleContent.Program(pick.id))
                    stationIds && room >= STATION_ID_MS -> ScheduleBlock(at, at + STATION_ID_MS, ScheduleContent.Slate)
                    else -> null
                }
            slot?.let { out += it }
            return slot?.endMs ?: at
        }
    }
}
