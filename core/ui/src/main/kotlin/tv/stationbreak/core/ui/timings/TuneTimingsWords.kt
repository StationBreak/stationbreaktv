// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.stationbreak.core.ui.R

// The words of the Tune timings screen. A row says what happened in plain words; only numbers and the fixed names of
// [FlipTiming] ever reach them.

/** The word for how a change ended. */
@StringRes
internal fun outcomeWords(outcome: FlipOutcome): Int =
    when (outcome) {
        FlipOutcome.Playing -> R.string.tune_outcome_playing
        FlipOutcome.Slate -> R.string.tune_outcome_slate
        FlipOutcome.StandIn -> R.string.tune_outcome_standin
        FlipOutcome.Failed -> R.string.tune_outcome_failed
        FlipOutcome.Superseded -> R.string.tune_outcome_superseded
        FlipOutcome.Abandoned -> R.string.tune_outcome_abandoned
        FlipOutcome.Other -> R.string.tune_outcome_other
    }

/** The words for how the picture reached the TV. */
@StringRes
internal fun routeWords(route: FlipRoute): Int =
    when (route) {
        FlipRoute.Direct -> R.string.tune_route_direct
        FlipRoute.Stream -> R.string.tune_route_stream
        FlipRoute.Transcode -> R.string.tune_route_transcode
    }

/** The words for why a second try was made. */
@StringRes
internal fun retryWords(retry: FlipRetry): Int =
    when (retry) {
        FlipRetry.SeekMiss -> R.string.tune_retry_seek_miss
        FlipRetry.LoadFailed -> R.string.tune_retry_load_failed
    }

/** A row's two lines: what happened and how long it took, and the detail under it, null when there is none. */
internal data class TuneLines(
    val headline: String,
    val detail: String?,
)

@Composable
internal fun tuneLines(flip: FlipTiming): TuneLines {
    val outcome = stringResource(outcomeWords(flip.outcome))
    val headline =
        flip.playingMs?.let { stringResource(R.string.tune_row_headline, outcome, formatMs(it)) } ?: outcome
    val detail =
        listOfNotNull(
            flip.firstFrameMs?.let { stringResource(R.string.tune_row_first_picture, formatMs(it)) },
            flip.route?.let { stringResource(routeWords(it)) },
            flip.retry?.let { stringResource(retryWords(it)) },
        ).joinToString(" · ")
    return TuneLines(headline, detail.ifEmpty { null })
}

/** What a screen reader says of row [index] of [count]. */
@Composable
internal fun tuneSpoken(
    flip: FlipTiming,
    index: Int,
    count: Int,
): String {
    val lines = tuneLines(flip)
    return listOfNotNull(
        lines.headline,
        lines.detail,
        stringResource(R.string.chip_row_position, index + 1, count),
    ).joinToString(". ")
}

/** The one line over the list: how many are kept, and with a time, the typical and the slowest. */
@Composable
internal fun tuneSummaryText(summary: TuneSummary): String {
    val typical = summary.typicalMs
    val slowest = summary.slowestMs
    return if (typical == null || slowest == null) {
        stringResource(R.string.tune_summary_count, summary.kept)
    } else {
        stringResource(R.string.tune_summary, summary.kept, formatMs(typical), formatMs(slowest))
    }
}
