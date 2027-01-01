// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.demand

import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.playback.StreamFacts
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A library item to play outside the live schedule (#1918): Play now on a show of [channel] (null when it comes from
 * somewhere with no channel, such as the On Demand area). The channel is only where the end card points back to. The
 * item plays from its beginning, or from [from] when the viewer resumes it (the title sheet's Resume).
 */
data class PlayNow(
    val item: ItemId,
    val channel: ChannelId? = null,
    val from: Duration = Duration.ZERO,
)

/** Why [OnDemand.play] did not start: nothing plays and nothing changed. */
enum class Refusal {
    /** Play now and On Demand are Pro (#301). */
    NeedsPro,

    /** The effective audience (Kids lock, hours of operation) does not allow it. */
    NotAllowed,

    /** Nobody is signed in. */
    SignedOut,
}

/** What channel [channel] airs when an On Demand item ends: the end card's "Back to channel N" (#1921). */
data class NextOnChannel(
    val channel: ChannelId,
    val number: Int,
    val name: String,
    /** The channel's recipe key, which finds its logo (null: the mark is its initials). */
    val recipeKey: String?,
    /** What the channel airs at the end, with its own start and end times. */
    val onNow: AiringBlock,
    /** What follows it, and when it starts ([AiringBlock.startMs]); null when the schedule has nothing after. */
    val next: AiringBlock?,
)

/** What [channel] airs at [now] and next, so the end card can say it; null with no channel or no schedule. */
internal suspend fun ScheduleSource.nextOn(
    channel: ChannelId?,
    now: Instant,
): NextOnChannel? =
    channel?.let { id ->
        onAir(id, now, 1)?.let {
            NextOnChannel(id, it.channel.number, it.channel.name, it.channel.recipeKey, it.now, it.next.firstOrNull())
        }
    }

/** What the screens show of On Demand (#1918). The schedule is never changed by any of it. */
sealed interface OnDemandState {
    /** Not in On Demand: the channel plays as it does. */
    data object Off : OnDemandState

    /** [item] is being tuned from its beginning. */
    data class Starting(
        val item: ItemId,
    ) : OnDemandState

    /**
     * [item] plays. It is [positionMs] into the media as of [asOfMs] (the clock's epoch ms) and moves on from there
     * only while not [paused]; the engine re-reads the player at each check-in and after each command. [durationMs]
     * is null when the server did not say. [facts] are the route and tracks, for the audio and subtitle picker.
     */
    data class Playing(
        val item: ItemId,
        val channel: ChannelId?,
        val paused: Boolean,
        val positionMs: Long,
        val asOfMs: Long,
        val durationMs: Long?,
        val facts: StreamFacts?,
    ) : OnDemandState {
        /** The media position at [nowMs]. */
        fun positionAt(nowMs: Long): Long = if (paused) positionMs else positionMs + (nowMs - asOfMs)
    }

    /**
     * [item] played to its end. The viewer is not put into the channel: [next] says what [PlayNow.channel] airs now
     * and next, null with no channel or when the schedule has none.
     */
    data class Ended(
        val item: ItemId,
        val next: NextOnChannel?,
    ) : OnDemandState

    /** [item] could not be played: every route failed, or the play broke. */
    data class Failed(
        val item: ItemId,
    ) : OnDemandState
}
