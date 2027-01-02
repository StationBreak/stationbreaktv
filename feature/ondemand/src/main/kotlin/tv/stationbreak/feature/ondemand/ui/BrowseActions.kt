// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.feature.ondemand.BrowseMode
import tv.stationbreak.feature.ondemand.BrowseSort

/** What the mode row, the band chips and the Sort sheet ask of the browse. */
internal class BrowseActions(
    val onMode: (BrowseMode) -> Unit,
    val onBand: (NumberBand?) -> Unit,
    val onSort: (BrowseSort) -> Unit,
    val onQuery: (String) -> Unit = {},
) {
    companion object {
        /** Nothing is asked: the controls show and change nothing. */
        val None = BrowseActions({}, {}, {})
    }
}
