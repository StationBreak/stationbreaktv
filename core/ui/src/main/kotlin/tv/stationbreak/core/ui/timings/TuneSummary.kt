// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

/** How many changes are kept, and the typical and the slowest time to a playing picture among those that have one. */
data class TuneSummary(
    val kept: Int,
    val typicalMs: Long?,
    val slowestMs: Long?,
)

/** The summary of [flips]: the median and the maximum of the known times to playing, null when there is none. */
fun summarize(flips: List<FlipTiming>): TuneSummary {
    val times = flips.mapNotNull { it.playingMs?.takeIf { ms -> ms >= 0 } }.sorted()
    return TuneSummary(flips.size, median(times), times.lastOrNull())
}

// The middle time of a sorted list, or the whole-millisecond mean of the two in the middle; null for none.
private fun median(sorted: List<Long>): Long? =
    when {
        sorted.isEmpty() -> null
        sorted.size % 2 == 1 -> sorted[sorted.size / 2]
        else -> (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2
    }

/** [flips] as the screen lists them, the newest first. */
fun newestFirst(flips: List<FlipTiming>): List<FlipTiming> = flips.asReversed()

private const val MS_PER_SECOND = 1_000L
private const val MS_PER_TENTH = 100L
private const val TENTHS = 10L
private const val HALF_TENTH_MS = 50L

/**
 * A time as a viewer reads it: "430 ms" under a second, else seconds to a tenth ("1.8 s"). Whole numbers only, so it
 * reads the same in every locale.
 */
fun formatMs(ms: Long): String =
    if (ms < MS_PER_SECOND) {
        "$ms ms"
    } else {
        val tenths = (ms + HALF_TENTH_MS) / MS_PER_TENTH
        "${tenths / TENTHS}.${tenths % TENTHS} s"
    }
