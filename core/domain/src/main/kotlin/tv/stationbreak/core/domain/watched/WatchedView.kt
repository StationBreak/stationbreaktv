// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.domain.lineup.sha256Hex
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.schedule.ScheduleItem

/**
 * What the day build reads of what the viewer has watched (#95): the account's per-channel [choices] and the titles the
 * server last listed as [played]. A channel whose policy is [WatchedPolicy.Include] reads nothing of the played list,
 * so a viewer who sets nothing builds and keys every day exactly as before.
 */
class WatchedView(
    val choices: WatchedChoices,
    val played: PlayedIds,
) {
    private val playedDigest: String by lazy { sha256Hex(played.text().encodeToByteArray()) }

    /**
     * What the day of [id] that starts at [dayStartMs] reads of this, for the day's key: empty when it includes played
     * titles, else the policy and a digest of the played list.
     */
    fun inputOf(
        id: ChannelId,
        dayStartMs: Long,
    ): String {
        val policy = choices.policyOf(id, dayStartMs)
        return if (policy == WatchedPolicy.Include) "" else "${policy.name}:$playedDigest"
    }

    /** What [choices] and [played] add to a lineup's own key: empty with no choice made. */
    fun keyText(): String = if (choices.isEmpty) "" else "${choices.text()}\n$playedDigest"

    /**
     * [pool] as the day of [id] that starts at [dayStartMs] may take it. [WatchedPolicy.Skip] leaves out the played
     * titles; [WatchedPolicy.PreferUnwatched] does too, unless the unplayed ones are fewer than a day's worth of
     * runtime, when it keeps the whole pool so the channel is not left empty or repeating.
     */
    fun poolOf(
        id: ChannelId,
        dayStartMs: Long,
        pool: List<ScheduleItem>,
    ): List<ScheduleItem> {
        val policy = choices.policyOf(id, dayStartMs)
        if (policy == WatchedPolicy.Include) return pool
        val unplayed = pool.filter { it.id !in played }
        return when {
            policy == WatchedPolicy.Skip -> unplayed
            unplayed.sumOf { it.runtimeMs } >= DAY_MS -> unplayed
            else -> pool
        }
    }

    override fun equals(other: Any?): Boolean {
        if (other !is WatchedView) return false
        return other.choices == choices && other.played == played
    }

    override fun hashCode(): Int = 31 * choices.hashCode() + played.hashCode()

    companion object {
        val NONE = WatchedView(WatchedChoices.NONE, PlayedIds.NONE)

        private const val DAY_MS = 24L * 60 * 60 * 1000
    }
}
