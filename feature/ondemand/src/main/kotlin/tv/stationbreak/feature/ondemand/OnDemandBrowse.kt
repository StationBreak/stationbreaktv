// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OnDemandCatalog
import tv.stationbreak.core.domain.lineup.bandOf
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ResumePoint
import tv.stationbreak.core.model.UserItemState
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import java.text.Normalizer
import java.util.Locale

/** What the browse lists (Q26): the channels as before, or every show, or every film, or a search by title. */
internal enum class BrowseMode { Channels, Shows, Movies, Search }

/** How a list of titles is ordered (Q26). */
internal enum class BrowseSort { AtoZ, RecentlyAdded, YearNewest }

/** What the viewer has chosen: the [mode], the age [band] (null is all of them) and the [sort]. */
internal data class BrowseView(
    val mode: BrowseMode = BrowseMode.Channels,
    val band: NumberBand? = null,
    val sort: BrowseSort = BrowseSort.RecentlyAdded,
)

/**
 * One title for the browse: its [card], whether it is a show, and what the filters and sorts read. Its [bands] are
 * those of the channels that carry it (a title has no band of its own); a title on channels in two bands is in both.
 */
internal data class BrowseTitle(
    val card: OnDemandCard,
    val isShow: Boolean,
    val year: Int?,
    val addedAtMs: Long,
    val genres: List<String>,
    val bands: Set<NumberBand>,
)

/** One search result: the [card], and what its line under the title says (a show or a movie, and the [year]). */
internal data class SearchHit(
    val card: OnDemandCard,
    val isShow: Boolean,
    val year: Int?,
)

/** The Search mode: what was typed ([query]), the [recents] to offer while it is empty, and the [results] for it. */
internal data class SearchState(
    val query: String = "",
    val recents: List<String> = emptyList(),
    val results: List<SearchHit> = emptyList(),
)

/** A channel of the browse: its heading, and the titles it carries. */
internal data class BrowseChannel(
    val id: ChannelId,
    val number: Int,
    val name: String,
    val recipeKey: String?,
    val titles: List<CanonicalId>,
)

/**
 * Everything the browse filters and sorts, built once when On Demand opens (Q26: "one in-memory index"): the named
 * titles by id, and the channels in dial order. Every change of mode, band, genre or sort reads this and nothing else.
 */
internal class BrowseIndex(
    private val titles: Map<CanonicalId, BrowseTitle>,
    private val channels: List<BrowseChannel>,
    private val progress: Map<CanonicalId, WatchStatus> = emptyMap(),
) {
    val isEmpty: Boolean get() = titles.isEmpty()

    /**
     * The titles whose name matches [query] (case and accents ignored): those that start with it first, then those
     * that contain it, each group in [sort] order. A blank query finds none.
     */
    fun search(
        query: String,
        sort: BrowseSort,
    ): List<SearchHit> {
        val wanted = fold(query.trim())
        if (wanted.isEmpty()) return emptyList()
        val (starts, rest) =
            titles.values
                .filter { wanted in fold(it.card.title) }
                .partition { fold(it.card.title).startsWith(wanted) || sortKey(it.card.title).startsWith(wanted) }
        val ranked = starts.sortedWith(sort.order) + rest.sortedWith(sort.order)
        return ranked.map { SearchHit(it.card, it.isShow, it.year) }
    }

    /** The first channel in dial order that carries [id], as a row with its titles, or null when none does. */
    fun firstChannelOf(id: CanonicalId): OnDemandRow.OfChannel? =
        channels.firstOrNull { id in it.titles }?.let { channelRow(it, BrowseSort.RecentlyAdded) }

    /** The browse for [view], with the row whose [OnDemandRow.key] is [selectedKey] selected (else the first). */
    fun state(
        view: BrowseView,
        selectedKey: String?,
        bands: List<NumberBand?> = ALL_BANDS,
        search: SearchState = SearchState(),
    ): OnDemandState.Ready {
        val rows =
            when (view.mode) {
                BrowseMode.Channels -> channelRows(view)
                BrowseMode.Search -> emptyList()
                else -> genreRows(view)
            }
        val selected = rows.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
        return OnDemandState.Ready(rows, selected, view, bands, search, progress)
    }

    private fun channelRows(view: BrowseView): List<OnDemandRow> {
        val kept = channels.filter { view.band == null || bandOf(it.number) == view.band }
        val recent = cards(kept.flatMap { it.titles }.toSet().mapNotNull(titles::get), view.sort)
        val continuing = cards(progress.keys.mapNotNull(titles::get).filter { inBand(it, view) }, view.sort)
        return listOfNotNull(
            continuing.takeIf { it.isNotEmpty() }?.let { OnDemandRow.ContinueWatching(it) },
            recent.takeIf { it.isNotEmpty() }?.let { OnDemandRow.RecentlyAdded(it) },
        ) + kept.mapNotNull { c -> channelRow(c, view.sort) }
    }

    private fun channelRow(
        channel: BrowseChannel,
        sort: BrowseSort,
    ): OnDemandRow.OfChannel? =
        cards(channel.titles.mapNotNull(titles::get), sort).takeIf { it.isNotEmpty() }?.let {
            OnDemandRow.OfChannel(channel.id, channel.number, channel.name, channel.recipeKey, it)
        }

    // All, then the genres with something in the band (A to Z), then those with nothing, last, each with its count.
    private fun genreRows(view: BrowseView): List<OnDemandRow> {
        val ofKind = titles.values.filter { it.isShow == (view.mode == BrowseMode.Shows) }
        if (ofKind.isEmpty()) return emptyList()
        val inBand = ofKind.filter { inBand(it, view) }
        val names = foldedGenres(ofKind)
        val rows =
            names.map { (fold, name) ->
                OnDemandRow.Genre(name, cards(inBand.filter { t -> t.genres.any { fold(it) == fold } }, view.sort))
            }
        val (listed, empty) = rows.partition { it.cards.isNotEmpty() }
        return listOf(OnDemandRow.AllTitles(cards(inBand, view.sort))) + listed + empty
    }

    private fun inBand(
        title: BrowseTitle,
        view: BrowseView,
    ) = view.band == null || view.band in title.bands

    private fun cards(
        of: Collection<BrowseTitle>,
        sort: BrowseSort,
    ): List<OnDemandCard> = of.sortedWith(sort.order).map { it.card }

    companion object {
        /** The chips with every band on offer: All, then the four. */
        val ALL_BANDS: List<NumberBand?> = listOf<NumberBand?>(null) + NumberBand.entries

        /**
         * The index of [catalog] with [names] (a title with no name is left out) and [genres]; a channel with no named
         * title is left out.
         */
        fun of(
            catalog: OnDemandCatalog,
            names: Map<CanonicalId, String>,
            genres: Map<CanonicalId, List<String>>,
            resume: List<ResumePoint> = emptyList(),
        ): BrowseIndex {
            val bands = HashMap<CanonicalId, MutableSet<NumberBand>>()
            val found = LinkedHashMap<CanonicalId, BrowseTitle>()
            for (channel in catalog.channels) {
                val band = bandOf(channel.number)
                for (t in channel.titles) {
                    val name = names[t.id] ?: continue
                    if (band != null) bands.getOrPut(t.id) { mutableSetOf() } += band
                    found.putIfAbsent(
                        t.id,
                        BrowseTitle(
                            OnDemandCard(t.id, name),
                            t.kind == ScheduleItemKind.Episode,
                            t.year,
                            t.addedAtMs,
                            genres[t.id].orEmpty(),
                            emptySet(),
                        ),
                    )
                }
            }
            val titles = found.mapValues { (id, t) -> t.copy(bands = bands[id].orEmpty()) }
            val rows =
                catalog.channels.mapNotNull { c ->
                    val ids = c.titles.map { it.id }.filter { it in titles }
                    ids.takeIf { it.isNotEmpty() }?.let { BrowseChannel(c.id, c.number, c.name, c.recipeKey, it) }
                }
            val started = LinkedHashMap<CanonicalId, WatchStatus>()
            for (point in resume) {
                val id = CanonicalId.parseOrNull(point.title.value)?.takeIf { it in titles } ?: continue
                val status = watchStatus(UserItemState(point.position, false), point.runtime)
                if (status.kind == WatchKind.InProgress) started.putIfAbsent(id, status)
            }
            return BrowseIndex(titles, rows, started)
        }
    }
}

/** The bands a Family Mode cap of [upTo] (null: none) leaves on offer: All, then those that start at or below it. */
internal fun bandsUnder(upTo: Int?): List<NumberBand?> =
    BrowseIndex.ALL_BANDS.filter { b -> b == null || upTo == null || b.numbers.first <= upTo }

/** [BrowseSort]'s order over titles: A to Z ignores a leading article, and a title with no year goes last by year. */
internal val BrowseSort.order: Comparator<BrowseTitle>
    get() =
        when (this) {
            BrowseSort.AtoZ -> A_TO_Z
            BrowseSort.RecentlyAdded -> compareByDescending<BrowseTitle> { it.addedAtMs }.thenBy { it.card.id.value }
            BrowseSort.YearNewest -> compareByDescending<BrowseTitle> { it.year ?: Int.MIN_VALUE }.then(A_TO_Z)
        }

private val A_TO_Z = compareBy<BrowseTitle> { sortKey(it.card.title) }.thenBy { it.card.id.value }

private val ARTICLES = listOf("the ", "a ", "an ")

/** A name to sort by: lower case, no accents, and no leading "The", "A" or "An". */
internal fun sortKey(name: String): String {
    val plain = fold(name.trim())
    return ARTICLES.firstOrNull { plain.startsWith(it) }?.let { plain.removePrefix(it) } ?: plain
}

private fun fold(text: String): String =
    Normalizer
        .normalize(text, Normalizer.Form.NFD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        .lowercase(Locale.ROOT)

// The genres of [titles], one per folded name under the first spelling met, by folded name.
private fun foldedGenres(titles: List<BrowseTitle>): List<Pair<String, String>> {
    val seen = LinkedHashMap<String, String>()
    for (g in titles.flatMap { it.genres }) if (g.isNotBlank()) seen.putIfAbsent(fold(g), g)
    return seen.entries.sortedBy { it.key }.map { it.key to it.value }
}
