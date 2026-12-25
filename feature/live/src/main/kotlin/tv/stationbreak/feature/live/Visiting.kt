// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.feature.live.report.AiringKey
import tv.stationbreak.feature.live.report.PlaybackReporter
import tv.stationbreak.feature.live.report.ReportTarget
import tv.stationbreak.feature.live.report.VisitKey

/**
 * The reporter's view of one block's play loop (spec 16, R3): the visit spans every try at the block, so a failed play
 * that is retried is one visit, however long the retry takes. It is left only when the block is left for good.
 */
internal class Visiting(
    private val reporter: PlaybackReporter?,
) {
    private var open: VisitKey? = null
    private var failed = false

    /** The visit begins, or (after a failed play) goes on: the time between the failure and now was not watched. */
    fun playing(
        fromMs: Long,
        visit: (PlaybackReporter) -> VisitKey,
    ) {
        val r = reporter ?: return
        if (failed) r.resumed(fromMs)
        failed = false
        open = visit(r)
    }

    /**
     * The play failed: the time until the next play (or the leave) is not watched time. [positionMs] is where the
     * player says it failed (negative when it could not say); a known one closes the interval exactly there.
     */
    fun failedPlay(positionMs: Long = -1) {
        if (open != null && !failed) reporter?.stall(positionMs.takeIf { it >= 0 })
        if (open != null) failed = true
    }

    /** The viewer paused at [positionMs] when known (forwarded while a visit is open). */
    fun paused(positionMs: Long?) {
        if (open != null) reporter?.paused(positionMs)
    }

    fun unpaused() {
        if (open != null) reporter?.unpaused()
    }

    /** A seek begins from [positionMs], the player's exact position when known. */
    fun seeking(positionMs: Long?) {
        if (open != null) reporter?.seeking(positionMs)
    }

    fun seeked(toMs: Long) {
        if (open != null) reporter?.seeked(toMs)
    }

    /** The block is left for good (also safe to call twice). */
    fun leave() {
        open?.let { reporter?.leave(it) }
        open = null
        failed = false
    }
}

/**
 * [Sitting.holdProgram] for a scheduled program that plays: the reporter is told of the visit (non-suspending, so
 * nothing here waits on the server). Slates, idents and stand-ins never come here. The caller leaves [visiting] when
 * the block ends. A behind play's retry at the place that plays goes on with the same visit from the place (C11). A
 * return to a kept paused place ([from], with [fromMs] its media position) visits the same airing, so the watched time
 * seeded from before the screen stop goes on.
 */
@Suppress("LongParameterList") // The block, its program, the play, its visit and start, the block's retry, a place.
internal suspend fun Sitting.holdReporting(
    block: AiringBlock,
    program: Airing.Program,
    outcome: TuneOutcome.Playing,
    visiting: Visiting,
    fromMs: Long,
    retune: Retune,
    retries: BlockRetries,
    from: Place? = null,
    fromDead: Boolean = false,
): Held {
    val facts = outcome.report
    // A kept place whose tune was dead has nothing to report yet; its retry, if the viewer plays it, opens the visit.
    if (reporter == null || (facts == null && !fromDead)) {
        return holdProgram(block, outcome, null, retune, retries, from, fromDead)
    }
    val item = ItemId(program.itemId.value)
    val key = AiringKey(channel, block.startMs, item)
    facts?.let { f -> visiting.playing(fromMs) { it.visit(sittingId, key, f.target(item), fromMs) } }

    // Both ways of retuning report the new play's visit. A lambda here would keep only `at` and lose the switch label.
    fun visited(
        placeMs: Long,
        retried: TuneOutcome,
    ): TuneOutcome {
        val again = (retried as? TuneOutcome.Playing)?.report
        if (again != null) visiting.playing(placeMs) { it.visit(sittingId, key, again.target(item), placeMs) }
        return retried
    }
    val reported =
        object : Retune {
            override suspend fun at(
                mediaMs: Long,
                onPlaying: (TuneOutcome.Playing) -> Unit,
            ): TuneOutcome = visited(mediaMs, retune.at(mediaMs, onPlaying))

            override suspend fun switching(
                mediaMs: Long,
                label: BannerLabel,
                failed: Boolean,
                onPlaying: (TuneOutcome.Playing) -> Unit,
            ): TuneOutcome = visited(mediaMs, retune.switching(mediaMs, label, failed, onPlaying))
        }
    val held = holdProgram(block, outcome, visiting, reported, retries, from, fromDead)
    if (held is Held.Failed) visiting.failedPlay(held.positionMs ?: -1)
    return held
}

private fun ReportFacts.target(item: ItemId) = ReportTarget(item, sourceId, playSessionId, playMethod, runtime)
