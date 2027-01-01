// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.OnDemandCatalog
import tv.stationbreak.core.domain.lineup.OnDemandCatalogReader
import tv.stationbreak.core.domain.lineup.OnDemandTitle
import tv.stationbreak.core.model.CanonicalId
import javax.inject.Inject
import kotlin.time.Clock

/**
 * The On Demand browse (#1920, SPEC Q22): Recently added, then the channels in dial order, each a rail row; the
 * selected row's titles show on the right. The rows come from [catalog] (ADR-0041), named by [library]; a row with no
 * title is not listed. Watch status, art and Continue watching come with the title sheet.
 */
@HiltViewModel
internal class OnDemandViewModel
    @Inject
    constructor(
        private val catalog: OnDemandCatalogReader,
        private val library: LibraryRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val mutable = MutableStateFlow<OnDemandState>(OnDemandState.Loading)
        val state: StateFlow<OnDemandState> = mutable.asStateFlow()

        init {
            viewModelScope.launch { mutable.value = load() }
        }

        /** Moves the rail's selection to row [index]; one that is not a row changes nothing. */
        fun select(index: Int) {
            mutable.update { shown ->
                if (shown is OnDemandState.Ready && index in shown.rows.indices) shown.copy(selected = index) else shown
            }
        }

        private suspend fun load(): OnDemandState {
            val list = catalog.read(clock.now())
            val account = library.activeAccount().first()
            if (list == null || account == null) return OnDemandState.Empty
            val titles = list.recentlyAdded + list.channels.flatMap { it.titles }
            return rowsOf(list, library.titleNames(account, titles.mapTo(HashSet()) { it.id }))
        }
    }

/** The rail of [list]: Recently added, then the channels; a card with no name in [names] is left out. */
internal fun rowsOf(
    list: OnDemandCatalog,
    names: Map<CanonicalId, String>,
): OnDemandState {
    fun cards(titles: List<OnDemandTitle>) = titles.mapNotNull { t -> names[t.id]?.let { OnDemandCard(t.id, it) } }
    val recent = cards(list.recentlyAdded)
    val rows =
        listOfNotNull(recent.takeIf { it.isNotEmpty() }?.let { OnDemandRow.RecentlyAdded(it) }) +
            list.channels.mapNotNull { c ->
                cards(c.titles).takeIf { it.isNotEmpty() }?.let {
                    OnDemandRow.OfChannel(c.id, c.number, c.name, c.recipeKey, it)
                }
            }
    return if (rows.isEmpty()) OnDemandState.Empty else OnDemandState.Ready(rows, 0)
}
