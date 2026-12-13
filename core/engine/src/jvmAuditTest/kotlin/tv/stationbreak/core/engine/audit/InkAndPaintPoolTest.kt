// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // The shape of a library is its data: counts, minutes and years are written as numbers.

package tv.stationbreak.core.engine.audit

import tv.stationbreak.core.engine.ExtrasFilter
import tv.stationbreak.core.engine.lineup.StarterCatalog
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.CollectionNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Catalog 23 (#1018): Ink & Paint (Family 54) airs the movies of three animation studios at PG / TV-PG and below. A
 * look-alike studio, a bare parent-company film, a series, an unrated or NR film, a Horror one and a G film from a
 * kids-tier studio (the kid channels' tier) stay out. The library is synthetic; the studio names come from the
 * recipe's own anchors, so none is written here (#1400).
 */
class InkAndPaintPoolTest {
    private val library = LibraryBuilder(23)
    private val family = listOf("Animation", "Family")

    private fun film(
        studio: String,
        rating: String?,
        genres: List<String> = family,
    ) = library.film(TitleSpec(genres, emptyList(), listOf(studio), rating, 95))

    // The recipe's studio anchors, in order: an exact name, its longer own name, then two prefixes.
    private val anchors = checkNotNull(StarterCatalog.recipe(KEY)?.theme).anchors.map { it.match.folded }
    private val exactStudio = anchors[0]
    private val longStudio = anchors[1]
    private val prefixOne = anchors[2]
    private val prefixTwo = anchors[3]

    private val exactFilms = (1..14).map { film(exactStudio, "PG") }
    private val prefixOneFilm = film(prefixOne, "PG")
    private val prefixTwoFilm = film("$prefixTwo studios", "PG")
    private val longFilm = film(longStudio, "PG")

    // A G-rated animated family film is the kids tier (ADR-0028), which a Family-band channel never airs.
    private val kidsTierFilm = film(exactStudio, "G")
    private val teenFilm = film(exactStudio, "PG-13")
    private val unratedFilm = film(exactStudio, null)
    private val nrFilm = film(exactStudio, "NR")
    private val horrorFilm = film(exactStudio, "PG", family + "Horror")
    private val lookAlike = film("$exactStudio fan films ltd", "PG")
    private val skg = film("not $prefixOne skg", "PG")
    private val bareParent = film("${prefixTwo.removeSuffix(" animation")} pictures", "PG", listOf("Family", "Comedy"))
    private val seriesTitle = library.series(TitleSpec(family, emptyList(), listOf(exactStudio), "TV-PG", 22), 2, 8)

    init {
        library.shows(10, listOf("Comedy"), "TV-PG", 22, listOf("sitcom"), 2, 6, 1994)
        library.shows(12, listOf("Animation", "Kids"), "TV-Y", 11, listOf("kids"), 2, 6, 2008)
        library.shows(6, listOf("Drama"), "TV-14", 44, emptyList(), 2, 6, 2008)
    }

    private val lanes: AuditLanes
    private val poolIds: Set<CanonicalId>

    init {
        val snapshot = ExtrasFilter.filter(library.build()).snapshot
        lanes = AuditLanes(PlannedLineup.of(snapshot, CollectionNames(emptyMap()), null))
        val lane = lanes.lanes.firstOrNull { it.channel.recipe.key == KEY }
        poolIds = lane?.let { l -> l.cand.indices.mapTo(HashSet()) { lanes.titleOf(l, it).id } }.orEmpty()
    }

    private fun inPool(name: String) = library.titleIds.getValue(name) in poolIds

    @Test
    fun aPgFilmFromEachOfTheThreeStudiosEnters() {
        for (name in exactFilms + prefixOneFilm + prefixTwoFilm + longFilm) assertTrue(inPool(name), "$name is out")
    }

    @Test
    fun overTheCeilingUnratedHorrorLookAlikeBareParentAndSeriesStayOut() {
        val out =
            listOf(kidsTierFilm, teenFilm, unratedFilm, nrFilm, horrorFilm) +
                listOf(lookAlike, skg, bareParent, seriesTitle)
        for (name in out) assertFalse(inPool(name), "$name is in")
    }

    @Test
    fun theChannelQualifiesOnALibraryThatFillsIt() {
        val lane = lanes.lanes.single { it.channel.recipe.key == KEY }
        assertEquals(54, lane.channel.recipe.number)
        assertEquals("PG", lane.channel.recipe.maxRating)
        val homes = LineupAudit.run(AuditInput(library.build(), null)).titles.filter { it.home?.channel == KEY }
        assertTrue(homes.size >= exactFilms.size, "only ${homes.size} titles home on Ink & Paint")
    }

    private companion object {
        const val KEY = "ink-and-paint"
    }
}
