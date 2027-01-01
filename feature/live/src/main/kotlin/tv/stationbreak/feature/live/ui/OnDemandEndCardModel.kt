// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.feature.live.demand.NextOnChannel
import tv.stationbreak.feature.live.titleOf

/** A show on the card: its [title] and, for the one to come, when it [startMs]. */
internal data class EndCardShow(
    val title: String,
    val startMs: Long,
)

/**
 * What the On Demand end card (#1921) says, at a moment: the channel it points back to ([number], [name] and
 * [markKey] for its logo; all null for an item from no channel), what is [onNow] there, what is [upNext] (null once it
 * has started: it is then the [onNow] line), how far the current show has gone in [litBlocks] of [BLOCK_COUNT], and
 * the hold line waits for [upNext].
 */
internal data class EndCardModel(
    val number: Int?,
    val name: String?,
    val markKey: String?,
    val onNow: String?,
    val upNext: EndCardShow?,
    val litBlocks: Int,
) {
    companion object {
        const val BLOCK_COUNT = 7
    }
}

private fun AiringBlock.showTitle(): String? =
    when (val a = airing) {
        is Airing.Program -> titleOf(a.info)
        is Airing.StandIn -> titleOf(a.info)
        else -> null
    }

/**
 * The card for an item that ended when [next] is the schedule's answer, at [nowMs]. The card holds, and is made again

 * as time passes: when the next show has started it reads as that show "on now" with no up-next line, and never tunes.
 */
internal fun endCardOf(
    next: NextOnChannel?,
    nowMs: Long,
): EndCardModel {
    if (next == null) return EndCardModel(null, null, null, null, null, 0)
    val following = next.next
    val started = following != null && following.startMs <= nowMs
    val current = if (started) following else next.onNow
    val upNext =
        following?.takeIf { !started }?.showTitle()?.let { EndCardShow(it, following.startMs) }
    val span = (current.endMs - current.startMs).coerceAtLeast(1L)
    val lit = (EndCardModel.BLOCK_COUNT * (nowMs - current.startMs) / span).toInt()
    return EndCardModel(
        next.number,
        next.name,
        next.recipeKey,
        current.showTitle(),
        upNext,
        lit.coerceIn(0, EndCardModel.BLOCK_COUNT),
    )
}
