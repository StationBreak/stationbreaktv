// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import tv.stationbreak.feature.ondemand.ui.BrowseActions
import tv.stationbreak.feature.ondemand.ui.OnDemandScreen

/**
 * The On Demand browse as the app's destination (#1920). [onPlay] is called once a title is handed to live TV, which
 * the app shows again; [onBack] leaves the browse (Back, with no title sheet open).
 */
@Composable
fun OnDemandDestination(
    onPlay: () -> Unit,
    onBack: () -> Unit,
) {
    val model = hiltViewModel<OnDemandViewModel>()
    val state by model.state.collectAsState()
    val sheet by model.sheet.collectAsState()
    BackHandler(enabled = sheet == null, onBack = onBack)
    OnDemandScreen(
        state,
        sheet,
        model::select,
        model::open,
        model::close,
        onPlay = { card, from ->
            model.play(card, from)
            onPlay()
        },
        posters = model.posters,
        browse = BrowseActions(model::mode, model::band, model::sort, model::query),
    )
}
