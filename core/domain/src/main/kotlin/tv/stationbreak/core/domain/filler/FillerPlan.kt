// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.rules.FillerMode

/**
 * What one channel's day needs to lay filler on its built blocks (ADR-0037): the rules' [mode] and [every], the rules
 * `seed`, the channel's number (its band decides the pool, [FillerPacker.admits]) and the [pool], worked out on first
 * use so a day that is never laid out never resolves it.
 */
internal class FillerPlan(
    private val mode: FillerMode,
    private val every: Int?,
    private val seed: ULong,
    private val channelNumber: Int,
    private val pool: Lazy<List<FillerItem>>,
) {
    /** [blocks] of a day ending at [dayEndMs], with filler laid on as the mode says. */
    fun applyTo(
        blocks: List<ScheduleBlock>,
        dayEndMs: Long,
    ): List<ScheduleBlock> =
        when (mode) {
            FillerMode.None -> {
                blocks
            }

            FillerMode.PadToGrid -> {
                FillerDay.padToGrid(blocks, seed, channelNumber, pool.value)
            }

            FillerMode.BetweenEveryN -> {
                FillerDay.betweenEveryN(blocks, dayEndMs, checkNotNull(every), seed, channelNumber, pool.value)
            }
        }
}
