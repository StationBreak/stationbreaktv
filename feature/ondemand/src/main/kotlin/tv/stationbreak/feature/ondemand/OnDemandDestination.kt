// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import tv.stationbreak.feature.ondemand.ui.OnDemandScreen

/**
 * The On Demand browse as the app's destination (#1920). A title's sheet comes with the
 * next part; until then a card does nothing.
 */
@Composable
fun OnDemandDestination() {
    val model = hiltViewModel<OnDemandViewModel>()
    val state by model.state.collectAsState()
    OnDemandScreen(state, model::select, onOpen = {})
}
