// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.timings

import tv.stationbreak.core.ui.timings.FlipOutcome
import tv.stationbreak.core.ui.timings.FlipRetry
import tv.stationbreak.core.ui.timings.FlipRoute
import tv.stationbreak.core.ui.timings.FlipTiming
import tv.stationbreak.core.ui.timings.TuneTimingsPort
import tv.stationbreak.feature.live.RecentFlips
import tv.stationbreak.feature.live.TuneReport

/**
 * The running live channel's recent flips as the Tune timings screen sees them ([TuneTimingsPort]). core:ui may not
 * know live TV, so its types mirror the flip record's by name and this is the one place that maps them. Only numbers
 * and the flip's fixed names are mapped: the flip carries nothing else, and a name this build does not know becomes
 * [FlipOutcome.Other] or none, never the text itself.
 */
internal class TuneTimingsAdapter(
    private val recent: RecentFlips,
) : TuneTimingsPort {
    override fun recent(): List<FlipTiming> = recent.flips.map(::timingOf)
}

/** One flip as the screen shows it. A time below zero is [TuneReport.NOT_SEPARATE] or worse: not known, so null. */
internal fun timingOf(flip: TuneReport.Flip): FlipTiming =
    FlipTiming(
        firstFrameMs = flip.toFirstFrameMs?.takeIf { it >= 0 },
        playingMs = flip.toPlayingMs?.takeIf { it >= 0 },
        outcome = outcomeOf(flip.outcome),
        route = routeOf(flip.route),
        retry = retryOf(flip.fallback),
    )

private fun outcomeOf(label: String): FlipOutcome =
    when (label) {
        "playing" -> FlipOutcome.Playing
        "slate" -> FlipOutcome.Slate
        "standin" -> FlipOutcome.StandIn
        "failed" -> FlipOutcome.Failed
        "superseded" -> FlipOutcome.Superseded
        "abandoned" -> FlipOutcome.Abandoned
        else -> FlipOutcome.Other
    }

private fun routeOf(label: String?): FlipRoute? =
    when (label) {
        "direct" -> FlipRoute.Direct
        "stream" -> FlipRoute.Stream
        "transcode" -> FlipRoute.Transcode
        else -> null
    }

// A load failure's label may carry a diagnostic after a colon: only the fixed start is read, never the rest.
private fun retryOf(label: String?): FlipRetry? =
    when {
        label == "seekMiss" -> FlipRetry.SeekMiss
        label == "loadFailed" || label?.startsWith("loadFailed:") == true -> FlipRetry.LoadFailed
        else -> null
    }
