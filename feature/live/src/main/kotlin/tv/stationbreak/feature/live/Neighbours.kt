// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelAiring
import tv.stationbreak.core.domain.lineup.ChannelOnAir
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Session
import kotlin.time.Clock
import kotlin.time.Duration

/** A handle resolved for the block of [item] that starts at [blockStartMs] on one channel, at [start] in its media. */
private class Resolved(
    val handle: NextHandle,
    val item: CanonicalId,
    val blockStartMs: Long,
    val blockEndMs: Long,
    val start: Duration,
) {
    /** True when [program] in [block] is the very block this handle was resolved for. */
    fun isFor(
        program: Airing.Program?,
        block: AiringBlock?,
    ): Boolean = program != null && program.itemId == item && block?.startMs == blockStartMs
}

/**
 * The look-ahead of a flip (spec 15): what is on the channel one step above and one below the channel playing, resolved
 * ahead (one PlaybackInfo call and the URL, no stream or playlist request), so a flip to either skips that round trip.
 * A pre-resolve starts no encode on the server, so a held handle costs nothing there; it goes stale when its block
 * ends, so [keepAround] makes it again then. At most one handle is held per channel, and only the two neighbours are
 * kept. Confined to the main dispatcher with the rest of the run ([LiveChannel.run]), so it needs no lock, and
 * so [TunePort.warmNext] is called on the thread the tunes are made on, as the controller requires.
 *
 * Once a picture plays it also warms a standby decoder for the one neighbour the viewer most likely flips to next: the
 * one in the direction of the last flip (Down before any flip). Never both: there is one standby (spec 24).
 */
internal class Neighbours(
    private val session: Session,
    private val tuner: TunePort,
    private val schedule: ScheduleSource,
    private val clock: Clock,
) {
    private val held = linkedMapOf<ChannelId, Resolved>()

    /** The direction of the last committed flip; the neighbour that way is the one warmed. */
    private var direction = FlipDirection.Down

    /** The channel the held handles are neighbours of, null when none are held. */
    private var around: ChannelId? = null

    /** The handle a standby was last requested for, so a later pass does not ask again for the same one. */
    private var warmed: Resolved? = null

    /** The viewer flipped [direction]: the neighbour that way is the next to warm. */
    fun noteFlip(direction: FlipDirection) {
        this.direction = direction
    }

    /**
     * Once the picture of [current] plays: resolves what is on the channels one step Up and one step Down in [order]
     * (no more, no repeats), each at the position the schedule has now. A handle already held for a neighbour that is
     * still for the item on air is kept; one for a channel that is no longer a neighbour is ended first. When [picture]
     * answers true at the moment the resolves are done (the screen is showing a playing picture: not a card, and the
     * number is not moving) the neighbour in the last flip's direction is then warmed, from the handle already held: a
     * changed direction re-resolves nothing. It is asked after the resolves, not before: they take time.
     */
    suspend fun prepareAround(
        current: ChannelAiring,
        order: FlipOrder,
        picture: () -> Boolean = { false },
    ) {
        around = current.id
        val wanted =
            listOfNotNull(order.step(current.number, FlipDirection.Up), order.step(current.number, FlipDirection.Down))
                .filter { it.id != current.id }
                .distinctBy { it.id }
        val others = held.keys.filter { id -> wanted.none { it.id == id } }
        others.forEach { id -> held.remove(id)?.let { discard(it) } }
        coroutineScope { wanted.forEach { channel -> launch { prepare(channel.id) } } }
        if (picture()) warmTarget(current, order)
    }

    /** Asks for a standby on the held handle of the neighbour in [direction], and on no other. */
    private fun warmTarget(
        current: ChannelAiring,
        order: FlipOrder,
    ) {
        val target = order.step(current.number, direction)?.takeIf { it.id != current.id }
        val resolved = target?.let { held[it.id] }
        if (resolved != null && warmed !== resolved) {
            warmed = resolved
            tuner.warmNext(session, resolved.handle)
        }
    }

    /**
     * [prepareAround], and again whenever a held handle's block ends, until cancelled (the picture it was started for
     * goes, or the sitting is replaced). Nothing is resolved while [idle] is false (the viewer is moving the number).
     * While [paused] (behind live) the first look is still made, so a flip from a restored place is fast, but no
     * handle is made again as a block ends: that waits for Play, within [BUSY_RETRY_MS] of it (#516). [picture] is
     * read each time a warm would be asked for, never remembered: a card or a moving number then is no warm.
     */
    suspend fun keepAround(
        current: ChannelAiring,
        picture: () -> Boolean,
        lineup: suspend () -> FlipOrder,
        idle: () -> Boolean,
        paused: () -> Boolean = { false },
    ) {
        // A new look-ahead is a new picture (or card): whatever standby the last one asked for may be gone.
        warmed = null
        var first = true
        while (true) {
            val upkeep = idle() && (first || !paused())
            first = false
            if (upkeep) prepareAround(current, lineup(), picture)
            val endMs = held.values.minOfOrNull { it.blockEndMs }
            val wait = if (upkeep) endMs?.minus(clock.now().toEpochMilliseconds()) else BUSY_RETRY_MS
            if (wait == null) return
            delay(maxOf(wait, MIN_WAIT_MS))
        }
    }

    private suspend fun prepare(channel: ChannelId) {
        val now = clock.now()
        // No following blocks: only what is on now matters here, unless it is a station break.
        val onNow = schedule.onAir(channel, now, 0)?.now
        // A break is a card with the next programme close behind it, so the programme past the breaks is the one
        // resolved (for its start) and warmed: a flip during the break hands it to the sitting, which cuts to it when
        // the break ends ([take]); a flip once it is on takes it as for any programme on air.
        val block =
            if (onNow?.airing == Airing.Break) {
                schedule.onAir(channel, now, Sitting.WINDOW)?.next?.pastBreaks()
            } else {
                onNow
            }
        val program = (block?.airing as? Airing.Program)?.takeIf { it.info != null }
        val kept = held[channel]
        if (kept != null && kept.isFor(program, block)) return
        held.remove(channel)?.let { discard(it) }
        val start = block?.positionAt(maxOf(now.toEpochMilliseconds(), block.startMs))
        if (program != null && start != null) {
            tuner.preResolve(session, ItemId(program.itemId.value), start)?.let {
                held[channel] = Resolved(it, program.itemId, block.startMs, block.endMs, start)
            }
        }
    }

    /**
     * The handle for [channel] as the sitting's lead, if it is still for the item on air at [onAir] (a
     * [Pending.Retarget]: the tune plays it from the position at that time, not the one it was resolved for), or, with
     * a station break on air, for the programme past the breaks at its start (a [Pending.AtBoundary], held through the
     * break, so the resolve and the warm standby are kept). Any other handle is discarded and null returned. Every
     * other channel's handle is ended too: the viewer is leaving the channel they were neighbours of. The same channel
     * chosen again (after a lost picture, say) keeps its neighbours' handles: they are still its neighbours (#389).
     */
    suspend fun take(
        channel: ChannelId,
        onAir: ChannelOnAir,
    ): Pending? {
        warmed = null
        if (channel == around) return null
        val mine = held.remove(channel)
        val rest = held.values.toList()
        held.clear()
        around = null
        rest.forEach { discard(it) }
        val lead = mine?.let { leadOf(it, onAir) }
        if (mine != null && lead == null) discard(mine)
        return lead
    }

    private fun leadOf(
        mine: Resolved,
        onAir: ChannelOnAir,
    ): Pending? {
        val now = onAir.now
        if (now.airing == Airing.Break) {
            val after = onAir.next.pastBreaks()
            val program = after?.airing as? Airing.Program
            val start = after?.positionAt(after.startMs)
            return Pending.AtBoundary(mine.handle, mine.item, mine.blockStartMs, mine.start).takeIf {
                mine.isFor(program, after) && start == mine.start
            }
        }
        return Pending.Retarget(mine.handle, mine.item, mine.blockStartMs).takeIf {
            mine.isFor(now.airing as? Airing.Program, now)
        }
    }

    /** Ends every handle held; the sitting machine has stopped. The caller stops the tuner. */
    suspend fun release() {
        val all = held.values.toList()
        held.clear()
        around = null
        all.forEach { discard(it) }
    }

    private suspend fun discard(resolved: Resolved) {
        if (warmed === resolved) warmed = null
        withContext(NonCancellable) { tuner.discard(session, resolved.handle) }
    }

    private companion object {
        /** Looking again while the number is moving. */
        const val BUSY_RETRY_MS = 1_000L

        /** Never looks again sooner than this, whatever the clock says. */
        const val MIN_WAIT_MS = 500L
    }
}
