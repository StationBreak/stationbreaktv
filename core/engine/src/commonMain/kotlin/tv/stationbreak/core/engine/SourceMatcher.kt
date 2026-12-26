// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.cleanStudioName
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.model.studioKey2
import tv.stationbreak.core.rules.Source

/**
 * Matches items against a list of sources or exclusions (docs/rules-format.md, "Items and the pool", rule 2). It is
 * built once from the list and the snapshot, so a lookup per item costs the item's own names and no loop over the
 * rules, except the year ranges.
 *
 * Every lookup table maps a key to the indices (into the list given) of the sources that key selects, so one
 * structure answers both "does anything match" and "which sources matched".
 *
 * With [missingSeriesMatchesNames] (used for exclusions, which fail closed: docs/rules-format.md, rule 3), a `genre` or
 * `tag` entry also matches an episode whose series ID is set but whose series is not in the snapshot, whatever its own
 * names are. Sources leave it off and use the episode's own names alone.
 *
 * With [missingSeriesMatchesStudios] (exclusions of a file that says `formatVersion` 9, rule 3, #781), a `studio` entry
 * matches such an episode too, whatever its own studios are. Without it, an episode whose series is missing is matched
 * by its own studios alone, as in versions 1 to 8.
 *
 * With [studioFold2] (a file that says `formatVersion` 4: docs/adr/0026-studio-fold-2.md), a `studio` entry matches by
 * studio fold 2 keys ([studioKey2], `RuleItem.foldedStudios2`); without it, by studio fold 1, as in versions 1 to 3.
 * Under fold 2 an entry whose key is empty matches nothing, unless [emptyStudioKeyMatches] (used for exclusions, the
 * empty-key rule of ADR-0026): then it matches every item that has, or whose series has, a studio whose key is empty.
 *
 * It is not thread-safe: [tally] keeps a scratch stamp so that one source is counted once per item. The per-item
 * methods use plain loops and allocate nothing (no lambdas in the per-item path: ART 7.1 crash, #264).
 */
internal class SourceMatcher(
    sources: List<Source>,
    snapshot: RuleSnapshot,
    private val missingSeriesMatchesNames: Boolean = false,
    private val studioFold2: Boolean = false,
    emptyStudioKeyMatches: Boolean = false,
    private val missingSeriesMatchesStudios: Boolean = false,
) {
    private val byLibrary: Map<String, IntArray>
    private val byItem: Map<String, IntArray>
    private val bySeries: Map<String, IntArray>
    private val movieMembers: Map<String, IntArray>
    private val episodeMembers: Map<String, IntArray>
    private val seriesMembers: Map<String, IntArray>
    private val seasonMembers: Map<String, IntArray>
    private val genres: NameSet
    private val tags: NameSet
    private val studios: NameSet
    private val yearFrom: IntArray
    private val yearTo: IntArray
    private val yearSource: IntArray
    private val allGenreSources: IntArray?
    private val allTagSources: IntArray?
    private val emptyStudioKeySources: IntArray?
    private val allStudioSources: IntArray?

    private val stamped = IntArray(sources.size)

    // Bumped once per [tally] call, which is once per item, so it reaches at most the number of items of one snapshot,
    // far below Int.MAX_VALUE. A matcher is built per evaluation, so it never outlives one pass.
    private var stamp = 0

    init {
        val library = Index()
        val items = Index()
        val series = Index()
        val movies = Index()
        val episodes = Index()
        val seriesOfCollection = Index()
        val seasons = Index()
        val genreNames = ArrayList<String>()
        val genreSources = ArrayList<Int>()
        val tagNames = ArrayList<String>()
        val tagSources = ArrayList<Int>()
        val studioNames = ArrayList<String>()
        val studioSources = ArrayList<Int>()
        val emptyStudioKeys = ArrayList<Int>()
        val from = ArrayList<Int>()
        val to = ArrayList<Int>()
        val years = ArrayList<Int>()
        for (index in sources.indices) {
            when (val source = sources[index]) {
                is Source.Library -> {
                    library.add(source.id.value, index)
                }

                is Source.Series -> {
                    series.add(source.id.value, index)
                }

                is Source.Item -> {
                    items.add(source.id.value, index)
                }

                is Source.Studio -> {
                    // Fold 1 cleans, then folds; fold 2 gives the key. A name that comes to nothing matches nothing,
                    // except a fold 2 exclusion (the empty-key rule).
                    val key = if (studioFold2) studioKey2(source.name) else cleanStudioName(source.name)
                    if (key.isNotEmpty()) {
                        studioNames.add(key)
                        studioSources.add(index)
                    } else if (studioFold2 && emptyStudioKeyMatches) {
                        emptyStudioKeys.add(index)
                    }
                }

                is Source.Genre -> {
                    genreNames.add(source.name)
                    genreSources.add(index)
                }

                is Source.Tag -> {
                    tagNames.add(source.name)
                    tagSources.add(index)
                }

                is Source.YearRange -> {
                    from.add(source.from)
                    to.add(source.to)
                    years.add(index)
                }

                is Source.Collection -> {
                    // A collection that is not in the snapshot selects nothing.
                    val members = snapshot.collections[source.id]
                    if (members != null) {
                        for (id in members.movies) movies.add(id.value, index)
                        for (id in members.episodes) episodes.add(id.value, index)
                        for (id in members.series) seriesOfCollection.add(id.value, index)
                        for (id in members.seasons) seasons.add(id.value, index)
                    }
                }
            }
        }
        byLibrary = library.freeze()
        byItem = items.freeze()
        bySeries = series.freeze()
        movieMembers = movies.freeze()
        episodeMembers = episodes.freeze()
        seriesMembers = seriesOfCollection.freeze()
        seasonMembers = seasons.freeze()
        genres = NameSet(genreNames, genreSources.toIntArray())
        tags = NameSet(tagNames, tagSources.toIntArray())
        studios = NameSet(studioNames, studioSources.toIntArray())
        allGenreSources = if (genreSources.isEmpty()) null else genreSources.toIntArray()
        allTagSources = if (tagSources.isEmpty()) null else tagSources.toIntArray()
        emptyStudioKeySources = if (emptyStudioKeys.isEmpty()) null else emptyStudioKeys.toIntArray()
        val everyStudio = studioSources + emptyStudioKeys
        allStudioSources = if (everyStudio.isEmpty()) null else everyStudio.toIntArray()
        yearFrom = from.toIntArray()
        yearTo = to.toIntArray()
        yearSource = years.toIntArray()
    }

    /** True if [item] matches any source. [series] is the item's series when it has one in the snapshot, else null. */
    fun matches(
        item: RuleItem,
        series: RuleSeries?,
    ): Boolean = scan(item, series, null)

    /**
     * Adds one to `hits[i]` for every source `i` that [item] matches (a source counts once per item, however many of
     * its names or members the item has), and returns true if any matched. [hits] has one slot per source.
     */
    fun tally(
        item: RuleItem,
        series: RuleSeries?,
        hits: IntArray,
    ): Boolean {
        stamp++
        return scan(item, series, hits)
    }

    // An episode whose series is missing fails closed for the kinds the rules ask for: each source of the kind matches.
    private fun markMissingSeries(hits: IntArray?): Boolean {
        var any = false
        if (missingSeriesMatchesNames) {
            any = mark(allGenreSources, hits)
            any = mark(allTagSources, hits) || any
        }
        if (missingSeriesMatchesStudios) any = mark(allStudioSources, hits) || any
        return any
    }

    // Every Source kind that init indexes must be looked up here, or sources of that kind silently match nothing.
    // With hits == null the first match is enough and the scan stops. Otherwise it goes on, so every source is counted.
    @Suppress("CyclomaticComplexMethod", "ReturnCount") // One flat sequence of lookups, one per rule 2 line.
    private fun scan(
        item: RuleItem,
        series: RuleSeries?,
        hits: IntArray?,
    ): Boolean {
        val schedule = item.item
        val isEpisode = schedule.kind == ScheduleItemKind.Episode
        var any = false

        if (mark(byLibrary[item.libraryId.value], hits)) {
            if (hits == null) return true
            any = true
        }
        // An item source names a movie or an episode; the snapshot's items are only those, so an ID of anything else
        // matches nothing.
        if (mark(byItem[schedule.id.value], hits)) {
            if (hits == null) return true
            any = true
        }
        val seriesId = schedule.seriesId
        if (isEpisode && seriesId != null) {
            if (mark(bySeries[seriesId.value], hits)) {
                if (hits == null) return true
                any = true
            }
            if (mark(seriesMembers[seriesId.value], hits)) {
                if (hits == null) return true
                any = true
            }
        }
        val seasonId = item.seasonId
        if (isEpisode && seasonId != null && mark(seasonMembers[seasonId.value], hits)) {
            if (hits == null) return true
            any = true
        }
        val memberKind = if (isEpisode) episodeMembers else movieMembers
        if (mark(memberKind[schedule.id.value], hits)) {
            if (hits == null) return true
            any = true
        }
        val inherited = if (isEpisode) series else null
        if (markNames(genres, item.foldedGenres, inherited?.foldedGenres, hits)) {
            if (hits == null) return true
            any = true
        }
        if (markNames(tags, item.foldedTags, inherited?.foldedTags, hits)) {
            if (hits == null) return true
            any = true
        }
        if (markStudios(item, inherited, hits)) {
            if (hits == null) return true
            any = true
        }
        val seriesIsMissing = isEpisode && seriesId != null && series == null
        if (seriesIsMissing && markMissingSeries(hits)) {
            if (hits == null) return true
            any = true
        }
        return markYear(schedule.productionYear, hits) || any
    }

    // The studio entries [item] matches (with its series' studios in [inherited]): by the fold 1 or the fold 2 keys,
    // and under fold 2 the empty-key entries when the item or its series has a studio whose key is empty.
    private fun markStudios(
        item: RuleItem,
        inherited: RuleSeries?,
        hits: IntArray?,
    ): Boolean {
        val own = if (studioFold2) item.foldedStudios2 else item.foldedStudios
        val ofSeries = if (studioFold2) inherited?.foldedStudios2 else inherited?.foldedStudios
        val named = markNames(studios, own, ofSeries, hits)
        val blankKeys = emptyStudioKeySources
        if ((named && hits == null) || blankKeys == null) return named
        val emptyKey = item.hasEmptyStudioKey2 || inherited?.hasEmptyStudioKey2 == true
        return (emptyKey && mark(blankKeys, hits)) || named
    }

    private fun markYear(
        year: Int?,
        hits: IntArray?,
    ): Boolean {
        if (year == null) return false
        var any = false
        for (i in yearSource.indices) {
            if (year >= yearFrom[i] && year <= yearTo[i]) {
                if (hits != null) count(yearSource[i], hits)
                any = true
                if (hits == null) break
            }
        }
        return any
    }

    // [own] and [inherited] are folded names (`RuleItem.foldedGenres`, ...): folded once, not on every pass.
    private fun markNames(
        set: NameSet,
        own: List<String>,
        inherited: List<String>?,
        hits: IntArray?,
    ): Boolean {
        if (set.isEmpty) return false
        val fromOwn = markList(set, own, hits)
        // Without counts the first match is enough; with them the series' names are still tallied.
        val fromSeries = (hits != null || !fromOwn) && inherited != null && markList(set, inherited, hits)
        return fromOwn || fromSeries
    }

    private fun markList(
        set: NameSet,
        names: List<String>,
        hits: IntArray?,
    ): Boolean {
        var any = false
        for (i in names.indices) {
            if (mark(set.indicesOfFolded(names[i]), hits)) {
                if (hits == null) return true
                any = true
            }
        }
        return any
    }

    // True if [indices] holds any source. With [hits] it also counts each of them once for the current item.
    private fun mark(
        indices: IntArray?,
        hits: IntArray?,
    ): Boolean {
        if (indices == null) return false
        if (hits != null) {
            for (i in indices.indices) count(indices[i], hits)
        }
        return true
    }

    private fun count(
        source: Int,
        hits: IntArray,
    ) {
        if (stamped[source] != stamp) {
            stamped[source] = stamp
            hits[source]++
        }
    }

    // Builds a key -> source indices table. Used only while the matcher is built.
    private class Index {
        private val building = HashMap<String, MutableList<Int>>()

        fun add(
            key: String,
            source: Int,
        ) {
            building.getOrPut(key) { ArrayList(1) }.add(source)
        }

        fun freeze(): Map<String, IntArray> {
            val frozen = HashMap<String, IntArray>(building.size * 2)
            for ((key, indices) in building) frozen[key] = indices.toIntArray()
            return frozen
        }
    }
}
