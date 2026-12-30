// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.feature.live.report.WatchSnapshot

/** Which way a seek key steps (spec 20): back by `LiveTimings.stepBack`, ahead by `LiveTimings.stepAhead`. */
enum class SeekDirection { Back, Ahead }

/** What a viewer's transport key asks of the sitting (spec 20, ADR-0021 decision 9). */
internal sealed interface TransportOp {
    data object Toggle : TransportOp

    data object Play : TransportOp

    data object Pause : TransportOp

    data class Step(
        val direction: SeekDirection,
        val repeat: Boolean,
        val atMs: Long?,
    ) : TransportOp

    data object StepReleased : TransportOp

    data object GoLive : TransportOp

    /** Start over (#1922): the whole way back to the block's in-point in one press. */
    data object StartOver : TransportOp

    /** The viewer chose a track (or subtitles) in a picker: switched in place when the player can, else re-tuned. */
    data class Switch(
        val selection: TrackSelection,
    ) : TransportOp
}

/** An op for the sitting [sittingId] while it showed the block (or stand-in piece) that started at [blockStartMs]. */
internal data class Tagged(
    val sittingId: Long,
    val blockStartMs: Long,
    val op: TransportOp,
)

/**
 * One sitting's inbox: buffered ([CAPACITY], the oldest dropped). An op for another sitting is refused at the door, and
 * one for another block is skipped by [receive], so a press never acts on what plays after a cut or a retune.
 */
internal class SittingCommands(
    val sittingId: Long,
) {
    private val inbox = Channel<Tagged>(CAPACITY, BufferOverflow.DROP_OLDEST)

    /** False (dropped) when [command] is for another sitting, or this inbox is closed. */
    fun offer(command: Tagged): Boolean = command.sittingId == sittingId && inbox.trySend(command).isSuccess

    /**
     * The next op tagged for the block that started at [blockStartMs]; ops tagged for another block are skipped. Once
     * the inbox is closed the sitting is ending, so this waits to be cancelled with it; it never throws.
     */
    suspend fun receive(blockStartMs: Long): TransportOp {
        while (true) {
            val next = inbox.receiveCatching().getOrNull() ?: awaitCancellation()
            if (next.blockStartMs == blockStartMs) return next.op
        }
    }

    /** Empties the inbox and says how many ops it held. */
    fun drain(): Int {
        var dropped = 0
        while (inbox.tryReceive().isSuccess) dropped++
        return dropped
    }

    fun close() {
        inbox.close()
    }

    companion object {
        const val CAPACITY = 16
    }
}

/** Where a paused viewer is: the program block being played and the media position. Plain data. */
data class Place(
    val channel: ChannelId,
    val block: AiringBlock,
    val mediaMs: Long,
)

/** A paused place and the watched time of its airing, kept across a screen stop (ADR-0021 5). Plain data. */
data class Kept(
    val place: Place,
    val watched: WatchSnapshot?,
    /**
     * True while this is the place a run was given back and it has not been played since: the same untended pause.
     * Bookkeeping for the host's hold; `LiveChannel.run` ignores it on input.
     */
    val untended: Boolean = false,
    /**
     * When the untended pause began, on the host's monotonic clock (ms, opaque here): set by the host when it keeps the
     * place, carried through a run that has not played it, so the host need not infer it (#526). Null from a run that
     * was given none, and once the place has been played.
     */
    val heldSinceMs: Long? = null,
)

/**
 * True when [other] is the same block as this one: the same slot, the same item and the same media start. A lineup
 * built again may put another block at the same start; its program info may change without the block changing.
 */
internal fun AiringBlock.sameAs(other: AiringBlock): Boolean =
    startMs == other.startMs &&
        endMs == other.endMs &&
        airing.itemId() == other.airing.itemId() &&
        positionAt(startMs) == other.positionAt(other.startMs)

/**
 * The place to return to at [nowMs] (a fresh sitting: no drift), or null to join live (ADR-0017, 2 as amended). A block
 * not yet started by the clock, or a place at its cut, is dropped; a place ahead of the clock's live position is
 * clamped there (never ahead of the schedule); a block already ended by the clock keeps the place (behind, caught up at
 * the item's end).
 */
internal fun returnTo(
    place: Place,
    nowMs: Long,
): Place? {
    val block = place.block
    if (nowMs < block.startMs || place.mediaMs >= TransportMath.cutMs(block)) return null
    val liveMs = TransportMath.liveMs(block, nowMs)
    return if (place.mediaMs > liveMs) place.copy(mediaMs = liveMs) else place
}

/**
 * What the screen shows of the transport while the viewer is behind or paused; null while live. [mediaMs] is the media
 * position as of [asOfMs] (the clock's epoch ms); it moves on from there only while the picture plays.
 * [blockStartMs] is the schedule time of the block's start, [inPointMs] and [cutMs] its media bounds, and [driftMs] how
 * far the sitting runs ahead of the clock.
 */
data class TransportView(
    val paused: Boolean,
    val seeking: Boolean,
    val seekable: Boolean,
    val visible: Boolean,
    val mediaMs: Long,
    val targetMs: Long?,
    val asOfMs: Long,
    val blockStartMs: Long,
    val inPointMs: Long,
    val cutMs: Long,
    val driftMs: Long,
    /** The clock time (epoch ms) of the first press of the pending steps; null when none is pending. */
    val scrubAtMs: Long? = null,
) {
    /** The media position that is live at the clock time [nowMs]; not capped at the cut. */
    fun liveMs(nowMs: Long): Long = inPointMs + (nowMs + driftMs - blockStartMs)

    /** How far behind live the viewer is at [nowMs], never negative. */
    fun behindMs(nowMs: Long): Long {
        val moving = !paused && !seeking
        val media = if (moving) mediaMs + (nowMs - asOfMs) else mediaMs
        return TransportMath.behindMs(liveMs(nowMs), media)
    }

    /**
     * The offset the banner shows at [nowMs]. While steps are pending ([targetMs] set) it is the distance from live to
     * the target, with live read at [scrubAtMs], so it does not move with the clock between presses: each step changes
     * it by exactly the step (bar a clamp). Otherwise it is [behindMs].
     */
    fun offsetMs(nowMs: Long): Long =
        if (targetMs == null) {
            behindMs(nowMs)
        } else {
            TransportMath.behindMs(liveMs(scrubAtMs ?: asOfMs), targetMs)
        }
}

/** The place arithmetic of pause and seek, all in media milliseconds. */
internal object TransportMath {
    /** The block's first media millisecond: where a back seek stops. A slate has no media and counts as 0. */
    fun inPointMs(block: AiringBlock): Long = block.positionAt(block.startMs)?.inWholeMilliseconds ?: 0L

    /** Where the block is cut: the media position at its end. */
    fun cutMs(block: AiringBlock): Long = block.positionAt(block.endMs)?.inWholeMilliseconds ?: 0L

    /** The media position at the virtual time [vnowMs]; not capped at the cut. */
    fun liveMs(
        block: AiringBlock,
        vnowMs: Long,
    ): Long = block.positionAt(vnowMs)?.inWholeMilliseconds ?: 0L

    fun behindMs(
        liveMs: Long,
        mediaMs: Long,
    ): Long = maxOf(0L, liveMs - mediaMs)

    fun back(
        targetMs: Long,
        inPointMs: Long,
    ): Long = maxOf(targetMs, inPointMs)

    fun ahead(
        targetMs: Long,
        liveMs: Long,
        cutMs: Long,
    ): Long = minOf(targetMs, minOf(liveMs, cutMs))

    /**
     * [fromMs] stepped one press in [direction] on [block]: back by `stepBack`, never before the in-point; ahead by
     * `stepAhead`, never past the lesser of [liveMs] and the cut.
     */
    fun step(
        fromMs: Long,
        direction: SeekDirection,
        timings: LiveTimings,
        block: AiringBlock,
        liveMs: Long,
    ): Long =
        when (direction) {
            SeekDirection.Back -> back(fromMs - timings.stepBack.inWholeMilliseconds, inPointMs(block))
            SeekDirection.Ahead -> ahead(fromMs + timings.stepAhead.inWholeMilliseconds, liveMs, cutMs(block))
        }

    /** True when the ahead clamp hit live, which is before the cut: the viewer is back at live. */
    fun reachesLive(
        targetMs: Long,
        liveMs: Long,
        cutMs: Long,
    ): Boolean = liveMs < cutMs && targetMs >= liveMs
}
