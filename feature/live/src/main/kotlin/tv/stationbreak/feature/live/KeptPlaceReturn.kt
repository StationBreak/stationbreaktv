// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.ChannelOnAir
import tv.stationbreak.core.model.ItemId
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.milliseconds

// The return to a kept paused place (spec 20, ADR-0021 5), split from Sitting (#520): its block loop is Sitting's own.

/**
 * A return to a kept paused [place] (spec 20, ADR-0021 5): the item of its block tuned at the place under the snow
 * and paused on the first frame, before the picture shows, then a behind play from there, still paused. Nothing
 * plays on by itself: Play is the viewer's. A block still on air and one ended by the clock go the same way. No
 * boundary look-ahead starts (the viewer is behind); it starts once back at live, or on the ident. [onAir] is
 * what is on now. Null when [follow] goes on with what is on: the item ended (caught up), or the play went live and
 * reached its boundary or broke.
 */
internal suspend fun Sitting.resumeBlock(
    onAir: ChannelOnAir,
    place: Place,
): Exit? =
    coroutineScope {
        val airing = place.block.airing
        if (airing is Airing.Program && onAir.now.sameAs(place.block)) boundary.startDropped(this, onAir)
        // A stand-in is never reported.
        val visiting = Visiting(reporter.takeIf { airing is Airing.Program })
        try {
            when (airing) {
                is Airing.Program -> {
                    // The item left the library since the pause and its block is still on: the card with its reason,
                    // as for any gone item (#645), not a failed tune and the dead-item slate. The place is spent.
                    if (onAir.now.sameAs(place.block) && (onAir.now.airing as? Airing.Program)?.info == null) {
                        resumeSettled()
                        goneItem(this, onAir, airing.itemId)
                    } else {
                        resumeProgram(this, onAir, airing, place, visiting)
                    }
                }

                is Airing.StandIn -> {
                    resumeStandIn(this, onAir, airing, place)
                }

                Airing.Slate, Airing.Break -> {
                    null.also { resumeSettled() }
                }
            }
        } finally {
            visiting.leave()
            boundary.keep()
            coroutineContext[Job]?.cancelChildren()
        }
    }

/**
 * A kept place's [item] tuned at the place under the snow, with [label]'s banner, and paused on the first frame,
 * before the picture shows (C14). A dead tune is not retried and falls back to nothing (no slate, no stand-in, no
 * live): the banner over no picture, with the place paused; the block's one retry waits for Play.
 */
@Suppress("LongParameterList") // The block's scope, what is on, the place, its item, and how it is tuned.
internal suspend fun Sitting.tunePaused(
    scope: CoroutineScope,
    onAir: ChannelOnAir,
    place: Place,
    item: ItemId,
    label: BannerLabel,
    kind: TuneKind,
): TuneOutcome {
    val block = place.block
    val position = place.mediaMs.milliseconds
    val banner = bannerFor(onAir.channel, block, label, place.mediaMs, driftMs, onAir.nextProgram())
    val outcome =
        tuneAndShow(scope, banner, true, TuneWhat(kind, block, position), onAir, { it.control.pause() }) {
            tuner.tune(session, item, position, choiceFor(block, item))
        }
    if (outcome is TuneOutcome.Dead) {
        heldBlockStartMs = block.startMs
        showWatching(scope, banner, block)
        onSettled(scope, false)
    }
    return outcome
}

/** The play a [tunePaused] outcome hands the behind play: none at all for a dead tune; null when it ended. */
internal fun Sitting.pausedPlay(outcome: TuneOutcome): TuneOutcome.Playing? =
    (outcome as? TuneOutcome.Playing) ?: Sitting.NO_PLAY.takeIf { outcome is TuneOutcome.Dead }

/** A kept place's tune that signed out or was stopped: the place is settled and the sitting ends. */
internal fun Sitting.resumeEnded(outcome: TuneOutcome): Exit {
    resumeSettled()
    return if (outcome == TuneOutcome.Expired) expired() else Exit.Stopped
}

/** [resumeBlock] for a program's block: the paused tune, then its behind play, reported as the same airing. */
internal suspend fun Sitting.resumeProgram(
    scope: CoroutineScope,
    onAir: ChannelOnAir,
    program: Airing.Program,
    place: Place,
    visiting: Visiting,
): Exit? {
    val item = ItemId(program.itemId.value)
    val outcome = tunePaused(scope, onAir, place, item, BannerLabel.TuningIn, TuneKind.Fresh)
    val play = pausedPlay(outcome) ?: return resumeEnded(outcome)
    val retune = retuneAt(scope, onAir, place.block, item, BannerLabel.TuningIn)
    val dead = outcome is TuneOutcome.Dead
    return resumeHeld(scope, onAir, program, play, place, visiting, retune, BlockRetries(), dead)
}

/** The resumed play, from the kept place (paused), until its item ends, it goes live and ends, or an exit. */
@Suppress("LongParameterList") // The block's scope and what is on, the program, its play, place, visit and retry.
internal suspend fun Sitting.resumeHeld(
    scope: CoroutineScope,
    onAir: ChannelOnAir,
    program: Airing.Program,
    play: TuneOutcome.Playing,
    place: Place,
    visiting: Visiting,
    retune: Retune,
    retries: BlockRetries,
    dead: Boolean,
): Exit? {
    val block = place.block
    // The behind play starts at once from here, with no suspension first: it holds the kept place from now on.
    resumeSettled()
    val held = holdReporting(block, program, play, visiting, place.mediaMs, retune, retries, place, dead)
    // Live again and the block's end came, or the live play broke: what is on now, by the usual loop.
    return when (val next = heldNext(held, scope, onAir, block, program, visiting)) {
        is HeldNext.Leave -> next.exit
        HeldNext.Failed -> null
    }
}
