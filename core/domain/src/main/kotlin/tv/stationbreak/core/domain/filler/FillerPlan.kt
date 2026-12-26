// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.rules.FillerMode

/**
 * What one channel's day needs to lay filler on its built blocks (ADR-0037): the rules' [mode] and [every], the rules
 * `seed`, the channel's number (its band decides the pool, [FillerPacker.admits]) and the [pool], worked out on first
 * use so a day that is never laid out never resolves it. [stationIds]: a `betweenEveryN` slot no item fills is the
 * station-ID card's gap (#1854).
 */
internal class FillerPlan(
    private val mode: FillerMode,
    private val every: Int?,
    private val seed: ULong,
    private val channelNumber: Int,
    private val pool: Lazy<List<FillerItem>>,
    private val stationIds: Boolean,
) {
    /**
     * This plan for a day with no build, whose snapshot is not read (#1862): it has no filler items, so what it lays is
     * the station-ID gap alone, and only when the choice asks for station IDs.
     */
    fun withoutPool(): FillerPlan = FillerPlan(mode, every, seed, channelNumber, lazy { emptyList() }, stationIds)

    /** This plan as the filler of a repaired day's tail, the day ending at [dayEndMs]. */
    fun forTail(dayEndMs: Long): (List<ScheduleBlock>, Boolean) -> List<ScheduleBlock> =
        { tail, leading -> applyTo(tail, dayEndMs, leading) }

    /**
     * [blocks] of a day ending at [dayEndMs], with filler laid on as the mode says. [leading]: a `betweenEveryN` slot
     * comes before the first block too (the tail of a repaired day, which follows the show on air).
     */
    fun applyTo(
        blocks: List<ScheduleBlock>,
        dayEndMs: Long,
        leading: Boolean = false,
    ): List<ScheduleBlock> =
        when (mode) {
            FillerMode.None -> {
                blocks
            }

            FillerMode.PadToGrid -> {
                FillerDay.padToGrid(blocks, seed, channelNumber, pool.value)
            }

            FillerMode.BetweenEveryN -> {
                val n = checkNotNull(every)
                FillerDay.betweenEveryN(blocks, dayEndMs, n, seed, channelNumber, pool.value, stationIds, leading)
            }
        }
}
