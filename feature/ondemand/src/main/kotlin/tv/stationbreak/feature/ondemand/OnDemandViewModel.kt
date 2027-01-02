// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.details.LogoCache
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.details.TitleStatusReader
import tv.stationbreak.core.domain.lineup.OnDemandCatalog
import tv.stationbreak.core.domain.lineup.OnDemandCatalogReader
import tv.stationbreak.core.domain.lineup.OnDemandTitle
import tv.stationbreak.core.domain.ondemand.OnDemandHandoff
import tv.stationbreak.core.domain.ondemand.OnDemandPlay
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * The On Demand browse (#1920, SPEC Q22): Recently added, then the channels in dial order, each a rail row; the
 * selected row's titles show on the right. The rows come from [catalog] (ADR-0041), named by [library]; a row with no
 * title is not listed. Watch status, art and Continue watching come with the title sheet.
 */
@HiltViewModel
@Suppress("LongParameterList") // The browse's ports, injected.
internal class OnDemandViewModel
    @Inject
    constructor(
        private val catalog: OnDemandCatalogReader,
        private val library: LibraryRepository,
        private val clock: Clock,
        private val details: ProgramDetailsCache,
        private val status: TitleStatusReader,
        private val handoff: OnDemandHandoff,
        logos: LogoCache,
    ) : ViewModel() {
        /** Where the cards get their posters. */
        internal val posters: OnDemandPosters = CachedPosters(logos)

        private val mutable = MutableStateFlow<OnDemandState>(OnDemandState.Loading)
        val state: StateFlow<OnDemandState> = mutable.asStateFlow()

        private val opened = MutableStateFlow<TitleSheet?>(null)
        private var opening: Job? = null

        /** The title sheet over the browse, or null. */
        val sheet: StateFlow<TitleSheet?> = opened.asStateFlow()

        init {
            viewModelScope.launch { mutable.value = load() }
        }

        /** Moves the rail's selection to row [index]; one that is not a row changes nothing. */
        fun select(index: Int) {
            mutable.update { shown ->
                if (shown is OnDemandState.Ready && index in shown.rows.indices) shown.copy(selected = index) else shown
            }
        }

        /** Opens [card]'s sheet from the selected row once the server's details and the viewer's state are in. */
        fun open(card: OnDemandCard) {
            val row = (mutable.value as? OnDemandState.Ready)?.let { it.rows[it.selected] } as? OnDemandRow.OfChannel
            // A newer open replaces one still loading, so a slow answer never shows the wrong title.
            opening?.cancel()
            opening =
                viewModelScope.launch {
                    val found = details.details(card.id)
                    val state = status.read(card.id)
                    opened.value = TitleSheet(card, row, found, watchStatus(state, found?.runtime))
                }
        }

        /** Asks live TV to play [card] from [from]; its channel is where the end card points back. */
        fun play(
            card: OnDemandCard,
            from: Duration,
        ) {
            val channel = (opened.value?.channel)?.id
            handoff.play(OnDemandPlay(ItemId(card.id.value), card.title, channel, from))
            opened.value = null
        }

        /** Closes the title sheet. */
        fun close() {
            opening?.cancel()
            opened.value = null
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
