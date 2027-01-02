// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.details.LogoCache
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.details.ResumeReader
import tv.stationbreak.core.domain.details.TitleStatusReader
import tv.stationbreak.core.domain.kids.KidsLockView
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OnDemandCatalogReader
import tv.stationbreak.core.domain.ondemand.OnDemandHandoff
import tv.stationbreak.core.domain.ondemand.OnDemandPlay
import tv.stationbreak.core.domain.ondemand.RecentSearches
import tv.stationbreak.core.model.ItemId
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The On Demand browse (#1920, SPEC Q22): Recently added, then the channels in dial order, each a rail row; the
 * selected row's titles show on the right. The rows come from [catalog] (ADR-0041), named by [library]; a row with no
 * title is not listed. Continue watching heads the Channels rail when the server lists titles the viewer started.
 */
@HiltViewModel
@Suppress("LongParameterList", "TooManyFunctions") // The browse's ports, injected; one call for each control.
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
        private val kids: KidsLockView,
        private val searches: RecentSearches,
        private val resume: ResumeReader,
    ) : ViewModel() {
        /** Where the cards get their posters. */
        internal val posters: OnDemandPosters = CachedPosters(logos)

        private val mutable = MutableStateFlow<OnDemandState>(OnDemandState.Loading)
        val state: StateFlow<OnDemandState> = mutable.asStateFlow()

        private var index = BrowseIndex(emptyMap(), emptyList())
        private var view = BrowseView()
        private var bands = BrowseIndex.ALL_BANDS
        private val remembered = HashMap<BrowseMode, String>()
        private var query = ""
        private var recents = emptyList<String>()
        private var searching: Job? = null
        private var refreshing: Job? = null

        private val opened = MutableStateFlow<TitleSheet?>(null)
        private var opening: Job? = null

        /** The title sheet over the browse, or null. */
        val sheet: StateFlow<TitleSheet?> = opened.asStateFlow()

        init {
            viewModelScope.launch { load() }
        }

        /** Moves the rail's selection to row [index]; one that is not a row changes nothing. */
        fun select(row: Int) {
            mutable.update { shown ->
                if (shown is OnDemandState.Ready && row in shown.rows.indices) {
                    remembered[view.mode] = shown.rows[row].key
                    shown.copy(selected = row)
                } else {
                    shown
                }
            }
        }

        /** Shows [mode], each mode keeping the row it had; the band and the sort stay. */
        fun mode(mode: BrowseMode) = change(view.copy(mode = mode))

        /** Keeps the titles of [band] (null is all); one that a Family Mode cap hides is all. */
        fun band(band: NumberBand?) = change(view.copy(band = band.takeIf { it in bands }))

        /** Orders the lists by [sort]. */
        fun sort(sort: BrowseSort) = change(view.copy(sort = sort))

        // Filters and sorts the index off the main thread and swaps the answer in whole; a newer change replaces one
        // still running.

        /** Searches titles for [text], [SEARCH_DEBOUNCE] after the last change; a newer change replaces one waiting. */
        fun query(text: String) {
            query = text
            searching?.cancel()
            searching =
                viewModelScope.launch {
                    if (text.isNotBlank()) delay(SEARCH_DEBOUNCE)
                    publish()
                }
        }

        @Suppress("InjectDispatcher") // A pure filter and sort of the index, off the main thread; nothing to inject.
        private suspend fun publish() {
            if (mutable.value !is OnDemandState.Ready) return
            val current = view
            val typed = query
            mutable.value =
                withContext(Dispatchers.Default) {
                    val searched = current.mode == BrowseMode.Search
                    val found = if (searched) index.search(typed, current.sort) else emptyList()
                    index.state(current, remembered[current.mode], bands, SearchState(typed, recents, found))
                }
        }

        // A change of mode, band or sort: the list is filtered again at once, and a newer change replaces one running.
        private fun change(next: BrowseView) {
            view = next
            refreshing?.cancel()
            refreshing = viewModelScope.launch { publish() }
        }

        /** Opens [card]'s sheet from the selected row once the server's details and the viewer's state are in. */
        fun open(card: OnDemandCard) {
            val row = (mutable.value as? OnDemandState.Ready)?.channelOf(card) ?: index.firstChannelOf(card.id)
            if (view.mode == BrowseMode.Search && query.isNotBlank()) remember(query)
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

        // A search the viewer opened a result from is kept for next time.
        private fun remember(searched: String) {
            viewModelScope.launch {
                searches.add(searched)
                recents = searches.read()
            }
        }

        private suspend fun load() {
            val list = catalog.read(clock.now())
            val account = library.activeAccount().first()
            if (list == null || account == null) {
                mutable.value = OnDemandState.Empty
                return
            }
            val lock = kids.state.first()
            val cap = lock.cap.upTo.takeIf { lock.enabled }
            val allowed = list.copy(channels = list.channels.filter { cap == null || it.number in 1..cap })
            val ids = allowed.channels.flatMapTo(HashSet()) { c -> c.titles.map { it.id } }
            index =
                BrowseIndex.of(allowed, library.titleNames(account, ids), library.genresOf(account, ids), resume.read())
            bands = bandsUnder(cap)
            recents = searches.read()
            val first = SearchState("", recents)
            mutable.value = if (index.isEmpty) OnDemandState.Empty else index.state(view, null, bands, first)
        }
    }

private val SEARCH_DEBOUNCE = 250.milliseconds
