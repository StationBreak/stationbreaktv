// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import tv.stationbreak.feature.ondemand.ui.OnDemandScreen

/**
 * The On Demand browse as the app's destination (#1920).
 */
@Composable
fun OnDemandDestination() {
    val model = hiltViewModel<OnDemandViewModel>()
    val state by model.state.collectAsState()
    val sheet by model.sheet.collectAsState()
    // Play, Resume and Start over do nothing until On Demand playback has a host (#1920 part C).
    OnDemandScreen(state, sheet, model::select, model::open, model::close, onPlay = { _, _ -> })
}
