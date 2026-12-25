// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.CoroutineScope
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelOnAir

/** What a program's block does after its held play ended: [Leave] the block with [exit], or [Failed]: try again. */
internal sealed interface HeldNext {
    /** The block is over for good (the visit is left by the caller, or was): [exit] is what [Sitting.follow] gets. */
    data class Leave(
        val exit: Exit?,
    ) : HeldNext

    /** The live play broke: the caller decides whether the block's one retry is left. */
    data object Failed : HeldNext
}

/**
 * The one place a program's [held] outcome is turned into what happens next, for the block loop (`playProgram`) and a
 * kept place's return (`resumeHeld`) alike (#520), so a fix to one path reaches the other.
 */
@Suppress("LongParameterList") // The block's scope, what is on, the block, its program and its visit.
internal suspend fun Sitting.heldNext(
    held: Held,
    scope: CoroutineScope,
    onAir: ChannelOnAir,
    block: AiringBlock,
    program: Airing.Program,
    visiting: Visiting,
): HeldNext =
    when (held) {
        // Live again and the block's end came: what is on now, by the usual loop.
        Held.Boundary -> {
            HeldNext.Leave(null)
        }

        // Caught up: the visit is left (by the caller) and the sitting follows what is on now, with the handle
        // resolved for it. The item's end is the cut: the catch-up's tune reports its gap from here.
        is Held.CaughtUp -> {
            held.catchUp?.let { nextUp.catchUp(it) }
            cutFrom = clock.now()
            HeldNext.Leave(null)
        }

        // The file ended with the clock still inside its block (behind, or live): the ident holds to the block's end,
        // and the next block is resolved ahead again (a no-op when it already is).
        Held.Ended, Held.EndedInBlock -> {
            rearmBoundaryLookAhead()
            visiting.leave()
            HeldNext.Leave(holdIdent(scope, onAir, block.endMs))
        }

        is Held.Failed -> {
            HeldNext.Failed
        }

        Held.Dead -> {
            visiting.leave()
            HeldNext.Leave(deadItem(scope, onAir, program.itemId))
        }

        is Held.Exited -> {
            HeldNext.Leave(held.exit)
        }
    }
