// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import tv.stationbreak.core.domain.lineup.builder.DraftFilters
import tv.stationbreak.core.domain.lineup.builder.MinuteWindow
import tv.stationbreak.feature.channels.R
import tv.stationbreak.feature.channels.ui.onlyText
import tv.stationbreak.feature.channels.ui.windowText
import tv.stationbreak.core.ui.R as UiR

/** The "Only include" row: its name, then what is set, so the choices show without opening it (#560). */
@Composable
internal fun narrowDownText(filters: DraftFilters): String {
    val label = stringResource(R.string.builder_narrow_down)
    val only = filters.only?.let { onlyText(it) }
    val from = filters.yearFrom
    val to = filters.yearTo
    val years = if (from != null && to != null) stringResource(R.string.builder_years_range, from, to) else null
    val runtime =
        if (filters.minMinutes == null && filters.maxMinutes == null) {
            null
        } else {
            windowText(MinuteWindow(filters.minMinutes, filters.maxMinutes))
        }
    val rating = filters.maxRating?.let { stringResource(R.string.builder_summary_rating, it) }
    val set = listOfNotNull(only) + filters.genres + listOfNotNull(years, runtime, rating)
    return if (set.isEmpty()) label else labelled(label, joined(set, UiR.string.channel_plays_join))
}
