// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged

/** Where focus is on the On Demand browse (Q26): each is a block of controls that Back steps out of. */
internal enum class BrowseArea { Mode, Strip, Rail, Grid, Field, Results }

/**
 * Where focus is, and where Back takes it (Q26): from the grid to the rail, from the rail to the mode row; in Search
 * from the results to the field, and from the field to the mode row. From the mode row Back leaves On Demand: [back]
 * answers false and the screen's own Back does that.
 */
internal class BrowseFocus {
    val mode = FocusRequester()
    val rail = FocusRequester()
    val field = FocusRequester()

    var area by mutableStateOf(BrowseArea.Rail)
        private set

    /** Marks the controls under this modifier as [of]: focus anywhere inside them puts the browse there. */
    fun Modifier.inArea(of: BrowseArea): Modifier = onFocusChanged { if (it.hasFocus) area = of }

    /** Moves focus one step out; false when there is none (the mode row: Back leaves). */
    fun back(): Boolean {
        val to =
            when (area) {
                BrowseArea.Grid -> rail
                BrowseArea.Results -> field
                BrowseArea.Rail, BrowseArea.Field, BrowseArea.Strip -> mode
                BrowseArea.Mode -> return false
            }
        // A requester that is not on screen yet (its mode has no such control) throws; Back then does nothing.
        return runCatching { to.requestFocus() }.getOrDefault(false)
    }
}
