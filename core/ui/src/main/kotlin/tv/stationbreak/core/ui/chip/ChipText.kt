// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.stationbreak.core.ui.R

/**
 * [parts] as a screen reader says them, one sentence each, a blank part left out. A part that already ends in a full
 * stop (a title such as "Sherlock Jr.") loses that one stop before the join, so a stop is not said twice; an ellipsis
 * keeps its other two (#1659).
 */
internal fun spokenSentences(parts: List<String>): String =
    parts.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(". ") { it.removeSuffix(".") }

@StringRes
internal fun bandName(band: ChipBand): Int =
    when (band) {
        ChipBand.Tots -> R.string.chip_band_tots
        ChipBand.Kids -> R.string.chip_band_kids
        ChipBand.Teens -> R.string.chip_band_teens
        ChipBand.Adults -> R.string.chip_band_adults
    }

/**
 * The name the sheet's heading shows: the series' while the viewer is choosing between an episode and its series or has
 * chosen the series, so the dialog names what the action will apply to; the title's own for a movie, an episode with no
 * series, and an episode once "This episode" is chosen. Null when that name is blank.
 */
internal fun ChipSheet.headingName(subject: ChipSubject): String? {
    val hasSeries = offer?.scopes?.contains(ChipScope.Series) == true
    val onSeries = step is ChipStep.Scopes || scope == ChipScope.Series
    val series = subject.seriesName?.takeIf { it.isNotBlank() }
    val name = if (hasSeries && onSeries) series ?: subject.title else subject.title
    return name.ifBlank { null }
}

/** What a [mark] says of a title in a few words, for a tag or a button; null for a title left as it is. */
@Composable
fun chipMarkText(mark: ChipMark?): String? =
    when (mark?.state) {
        null, ChipState.Normal -> null
        ChipState.Hidden -> stringResource(R.string.chip_button_hidden)
        ChipState.HiddenWithSeries -> stringResource(R.string.chip_button_hidden_with_series)
        ChipState.Explicit -> stringResource(R.string.chip_button_explicit)
        ChipState.Moved -> stringResource(R.string.chip_button_moved, movedTo(mark))
    }

@Composable
private fun movedTo(mark: ChipMark): String = mark.placedOn?.let { stringResource(bandName(it)) }.orEmpty()
