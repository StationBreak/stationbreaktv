// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.engine.KidHold
import tv.stationbreak.core.engine.episode
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.engine.lineup.CurationTables
import tv.stationbreak.core.engine.lineup.TEEN_TAGS
import tv.stationbreak.core.engine.movie
import tv.stationbreak.core.engine.series
import tv.stationbreak.core.engine.snapshot
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.foldNameAscii
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TitlesTest {
    // Studio names come from the tables, so no real name is written in a fixture.
    private val animeStudio = CurationTables.ANIME_STUDIOS.first().folded
    private val adultNetwork = CurationTables.ADULT_ANIMATION_NETWORKS.first().folded

    private fun titlesOf(
        items: List<RuleItem>,
        series: List<RuleSeries> = emptyList(),
    ) = Titles.of(snapshot(items = items, series = series), items.map { it.item })

    @Test
    fun aSeriesTakesItsSeriesFields() {
        val s = idOf(1)
        val sr =
            series(s, rating = "TV-14", genres = listOf("Drama"), tags = listOf("t1"), studios = listOf("Studio A"))
        val e1 = episode(idOf(10), s, genres = listOf("Mystery", "Drama"), studios = listOf("Studio B"))
        val e2 = episode(idOf(11), s, genres = listOf("Mystery"), tags = listOf("t2"))
        val title = titlesOf(listOf(e1, e2), listOf(sr)).getValue(s)
        assertTrue(title.isSeries)
        assertEquals(listOf("Drama", "Mystery"), title.genres)
        assertEquals(listOf("t1", "t2"), title.tags)
        assertEquals(listOf("Studio A", "Studio B"), title.studios)
        assertEquals("TV-14", title.rating)
        assertEquals(1, titlesOf(listOf(e1, e2), listOf(sr)).size)
    }

    @Test
    fun animeByGenreTagOrAnimatedStudio() {
        val byGenre = movie(idOf(1), genres = listOf("Anime"))
        val byTag = movie(idOf(2), tags = listOf("Anime"))
        val byStudio = movie(idOf(3), genres = listOf("Animation"), studios = listOf(animeStudio))
        val plain = movie(idOf(4), genres = listOf("Animation"))
        val titles = titlesOf(listOf(byGenre, byTag, byStudio, plain))
        assertEquals(TitleFormat.Anime, titles.getValue(idOf(1)).format)
        assertEquals(TitleFormat.Anime, titles.getValue(idOf(2)).format)
        assertEquals(TitleFormat.Anime, titles.getValue(idOf(3)).format)
        assertEquals(TitleFormat.Animation, titles.getValue(idOf(4)).format)
    }

    @Test
    fun aLiveActionFilmFromAnAnimeStudioIsLive() {
        val film = movie(idOf(1), genres = listOf("Drama"), studios = listOf(animeStudio))
        assertEquals(TitleFormat.Live, titlesOf(listOf(film)).getValue(idOf(1)).format)
    }

    @Test
    fun adultAnimationByRatingOrNetwork() {
        val byRating = movie(idOf(1), genres = listOf("Animation"), rating = "TV-MA")
        val byNetwork = movie(idOf(2), genres = listOf("Animation"), studios = listOf(adultNetwork))
        val kid = movie(idOf(3), genres = listOf("Animation"), rating = "TV-PG")
        val unrated = movie(idOf(4), genres = listOf("Animation"))
        val live = movie(idOf(5), genres = listOf("Drama"), rating = "TV-MA")
        val anime = movie(idOf(6), genres = listOf("Anime"), rating = "TV-MA")
        val titles = titlesOf(listOf(byRating, byNetwork, kid, unrated, live, anime))
        assertTrue(titles.getValue(idOf(1)).adultAnimation)
        assertTrue(titles.getValue(idOf(2)).adultAnimation)
        assertFalse(titles.getValue(idOf(3)).adultAnimation)
        assertFalse(titles.getValue(idOf(4)).adultAnimation)
        assertFalse(titles.getValue(idOf(5)).adultAnimation)
        assertFalse(titles.getValue(idOf(6)).adultAnimation)
    }

    @Test
    fun madeForKidsComesFromTheKidHoldNotFromCandidacy() {
        val s = idOf(1)
        val kidSeries = series(s, genres = listOf("Kids"))
        val ep = episode(idOf(10), s)
        val kidFilm = movie(idOf(2), rating = "TV-Y", genres = listOf("Kids"))
        val grownUpFilm = movie(idOf(3), rating = "R", genres = listOf("Drama"))
        val animatedFamily = idOf(4)
        val familySeries = series(animatedFamily, rating = "G", genres = listOf("Animation", "Family"))
        val familyEp = episode(idOf(11), animatedFamily)
        // A G-rated family drama: a kid channel's candidacy might take it, but the hold does not call it made for kids.
        val familyDrama = movie(idOf(5), rating = "G", genres = listOf("Family", "Drama"))
        val titles =
            titlesOf(
                listOf(ep, kidFilm, grownUpFilm, familyEp, familyDrama),
                listOf(kidSeries, familySeries),
            )
        assertTrue(titles.getValue(s).madeForKids)
        assertTrue(titles.getValue(idOf(2)).madeForKids)
        assertFalse(titles.getValue(idOf(3)).madeForKids)
        assertTrue(titles.getValue(animatedFamily).madeForKids)
        assertFalse(titles.getValue(idOf(5)).madeForKids)
    }

    @Test
    fun anEpisodeWithoutItsSeriesIsGroupedAndJudgedOnItsOwn() {
        val s = idOf(1)
        val titles = titlesOf(listOf(episode(idOf(10), s, genres = listOf("Kids")), episode(idOf(11), s)))
        assertEquals(1, titles.size)
        assertTrue(titles.getValue(s).madeForKids)
    }

    @Test
    fun aSeriesLessGroupIsNotForKidsWhenNoEpisodePasses() {
        val s = idOf(1)
        val titles = titlesOf(listOf(episode(idOf(10), s, genres = listOf("Drama")), episode(idOf(11), s)))
        assertFalse(titles.getValue(s).madeForKids)
    }

    @Test
    fun aTitlesFactsComeFromTheWholeSnapshot() {
        val s = idOf(1)
        val sr = series(s)
        val e1 = episode(idOf(10), s, genres = listOf("Anime"))
        val e2 = episode(idOf(11), s, genres = listOf("Drama"))
        val snap = snapshot(items = listOf(e1, e2), series = listOf(sr))
        // Only e2 is passed, but e1 still makes the series anime.
        val title = Titles.of(snap, listOf(e2.item)).getValue(s)
        assertEquals(TitleFormat.Anime, title.format)
        assertEquals(listOf("Anime", "Drama"), title.genres)
    }

    @Test
    fun anUnratedSeriesTakesTheHighestEpisodeRatingWhateverTheOrder() {
        val s = idOf(1)
        val sr = series(s)
        val eps =
            listOf(
                episode(idOf(10), s, rating = "TV-PG"),
                episode(idOf(11), s, rating = "TV-MA"),
                episode(idOf(12), s, rating = "TV-Y"),
                episode(idOf(13), s),
            )
        for (order in listOf(eps, eps.reversed())) {
            val snap = snapshot(items = order, series = listOf(sr))
            assertEquals("TV-MA", Titles.of(snap, listOf(order[0].item)).getValue(s).rating)
        }
        val rated = snapshot(items = eps, series = listOf(series(s, rating = "TV-14")))
        assertEquals("TV-14", Titles.of(rated, listOf(eps[0].item)).getValue(s).rating)
    }

    // #1392: episodes rank on the RatingMap levels, as the tier reads them, so a country rating outranks a kid one.
    @Test
    fun aCountryRatedEpisodeOutranksAKidOneAndTakesTheKidSignal() {
        val s = idOf(1)
        val eps =
            listOf(
                episode(idOf(10), s, rating = "TV-Y", genres = listOf("Kids", "Animation")),
                episode(idOf(11), s, rating = "DE-16"),
            )
        for (order in listOf(eps, eps.reversed())) {
            val title = titlesOf(order, listOf(series(s))).getValue(s)
            assertEquals("DE-16", title.rating)
            assertFalse(title.hasKidSignal(listOf("kids", "animation")))
            assertTrue(title.adultAnimation)
        }
    }

    // #1392: an unknown or unrated episode rating ranks highest (fail up): it is the series' rating, and no kid signal.
    @Test
    fun anUnknownEpisodeRatingRanksHighest() {
        val s = idOf(1)
        for (unknown in listOf("Not a rating", "NR", "Approved")) {
            val eps =
                listOf(
                    episode(idOf(10), s, rating = "TV-Y", genres = listOf("Kids", "Animation")),
                    episode(idOf(11), s, rating = unknown),
                    episode(idOf(12), s, rating = "TV-MA"),
                )
            for (order in listOf(eps, eps.reversed())) {
                val title = titlesOf(order, listOf(series(s))).getValue(s)
                assertEquals(unknown, title.rating)
                assertFalse(title.hasKidSignal(listOf("kids")))
                // The TV-MA episode is still a known adult level for the adult-animation tone.
                assertTrue(title.adultAnimation)
            }
        }
        // Two unknown ratings: the smaller string, whatever the order.
        val two = listOf(episode(idOf(20), idOf(2), rating = "ZZ"), episode(idOf(21), idOf(2), rating = "NR"))
        for (order in listOf(two, two.reversed())) {
            assertEquals("NR", titlesOf(order, listOf(series(idOf(2)))).getValue(idOf(2)).rating)
        }
    }

    @Test
    fun aSeriesOfKidRatingsKeepsTheKidSignal() {
        val s = idOf(1)
        val eps = listOf(episode(idOf(10), s, rating = "TV-Y"), episode(idOf(11), s, rating = "DE-6"))
        val title = titlesOf(eps, listOf(series(s, genres = listOf("Kids")))).getValue(s)
        assertTrue(title.hasKidSignal(listOf("kids")))
    }

    @Test
    fun aKidCountryRatingStillGivesTheKidSignal() {
        val film = movie(idOf(1), rating = "DE-6", genres = listOf("Animation"))
        val title = titlesOf(listOf(film)).getValue(idOf(1))
        assertTrue(title.hasKidSignal(listOf("animation")))
        assertFalse(title.adultAnimation)
    }

    // #1440: the adult animation tag vetoes the kid signal on every leg, folded as tags are; an untagged one keeps it.
    @Test
    fun anAdultAnimationTagRemovesTheKidSignalOnEveryLeg() {
        val legs =
            listOf(
                "Kids genre" to Pair("PG", listOf("kids")),
                "Animation and Family" to Pair("TV-14", listOf("animation", "family")),
                "Animation at PG" to Pair("PG", listOf("animation")),
                "Family film" to Pair("PG", listOf("family")),
            )
        for ((name, leg) in legs) {
            val (rating, genres) = leg
            val plain = titlesOf(listOf(movie(idOf(1), rating = rating, genres = genres))).getValue(idOf(1))
            assertTrue(plain.hasKidSignal(genres), "control $name")
            for (tag in listOf("adult animation", "Adult Animation", "ADULT ANIMATION")) {
                val tagged = movie(idOf(2), rating = rating, genres = genres, tags = listOf("other", tag))
                assertFalse(titlesOf(listOf(tagged)).getValue(idOf(2)).hasKidSignal(genres), "$name $tag")
            }
        }
    }

    // #1088: a no-break space or a doubled space does not hide the tag.
    @Test
    fun aNoisySpellingOfTheTagStillVetoesTheSignalAndTheKidEvidence() {
        for (tag in listOf("adult\u00A0animation", "adult  animation", " Adult\u2009Animation ")) {
            val film = movie(idOf(1), rating = "TV-Y", genres = listOf("kids"), tags = listOf(tag))
            val title = titlesOf(listOf(film)).getValue(idOf(1))
            assertTrue(title.hasAdultAnimationTag(), tag)
            assertFalse(title.hasKidSignal(listOf("kids")), tag)
            assertFalse(title.hasKidEvidence(), tag)
        }
    }

    // The fold is ASCII case only: a longer or dashed tag is another tag.
    @Test
    fun onlyTheExactFoldedTagVetoesTheSignal() {
        for (tag in listOf("adult animations", "adult-animation", "animation")) {
            val film = movie(idOf(1), rating = "PG", genres = listOf("kids"), tags = listOf(tag))
            assertTrue(titlesOf(listOf(film)).getValue(idOf(1)).hasKidSignal(listOf("kids")), tag)
        }
    }

    // #1440: the TV-Y* rating names, normalised; G and TV-G are not among them.
    @Test
    fun aKidRatingIsTvYTvY7OrTvY7Fv() {
        for (rating in listOf("TV-Y", "tv-y7", "TV-Y7-FV", " TV-Y7 ")) {
            val title = titlesOf(listOf(movie(idOf(1), rating = rating))).getValue(idOf(1))
            assertTrue(title.hasKidRating(), rating)
        }
        for (rating in listOf("G", "TV-G", "PG", "TV-PG", "Approved", "NR", "TV-14")) {
            assertFalse(titlesOf(listOf(movie(idOf(1), rating = rating))).getValue(idOf(1)).hasKidRating(), rating)
        }
        assertFalse(titlesOf(listOf(movie(idOf(1), rating = null))).getValue(idOf(1)).hasKidRating())
    }

    // #1392: adult animation reads the highest known level, series first; an unknown or blank rating is not one.
    @Test
    fun adultAnimationNeedsAKnownAdultLevelSeriesFirst() {
        val anim = listOf("Animation")
        val unrated = idOf(1)
        val unratedEps =
            listOf(
                episode(idOf(10), unrated, rating = "NR", genres = anim),
                episode(idOf(11), unrated, genres = anim),
                episode(idOf(12), unrated, rating = "", genres = anim),
            )
        val title = titlesOf(unratedEps, listOf(series(unrated))).getValue(unrated)
        assertFalse(title.adultAnimation)
        assertFalse(title.hasKidSignal(listOf("animation")))
        val kidSeries = idOf(2)
        val eps = listOf(episode(idOf(20), kidSeries, rating = "TV-MA", genres = anim))
        assertFalse(titlesOf(eps, listOf(series(kidSeries, rating = "TV-Y"))).getValue(kidSeries).adultAnimation)
    }

    // Catalog 39: an Adult Swim studio, the series' or an episode's, is not made for kids for the curation, even
    // beside a kid studio. A kid studio alone still is.
    @Test
    fun anAdultSwimTitleBesideAKidStudioIsNotMadeForKids() {
        val kidStudio = KidHold.KID_STUDIOS.first()
        val adultSwim = adultNetwork
        val onSeries = idOf(1)
        val onEpisode = idOf(2)
        val kidOnly = idOf(3)
        val eps =
            listOf(
                episode(idOf(10), onSeries, rating = "TV-PG", genres = listOf("Comedy", "Animation")),
                episode(idOf(11), onSeries, rating = "TV-MA", genres = listOf("Comedy", "Animation")),
                episode(idOf(20), onEpisode, rating = "TV-14", studios = listOf(adultSwim)),
                episode(idOf(30), kidOnly, rating = "TV-14"),
            )
        val shows =
            listOf(
                series(onSeries, rating = "TV-14", studios = listOf(adultSwim, kidStudio)),
                series(onEpisode, rating = "TV-14", studios = listOf(kidStudio)),
                series(kidOnly, rating = "TV-14", studios = listOf(kidStudio)),
            )
        val titles = titlesOf(eps, shows)
        assertFalse(titles.getValue(onSeries).madeForKids)
        assertFalse(titles.getValue(onEpisode).madeForKids)
        assertTrue(titles.getValue(kidOnly).madeForKids)
    }

    // A kid-rated or unrated title that credits Adult Swim beside a kid studio stays made for kids: the app runs
    // against any server, and the studio alone is no proof of a grown-up show.
    @Test
    fun aKidRatedOrUnratedTitleCreditedToAdultSwimStaysMadeForKids() {
        val studios = listOf(KidHold.KID_STUDIOS.first(), adultNetwork)
        val ratings = listOf("TV-Y", "TV-Y7", "G", null)
        val ids = ratings.indices.map { idOf(it + 1) }
        val shows = ids.zip(ratings).map { (id, rating) -> series(id, rating = rating, studios = studios) }
        val eps = ids.mapIndexed { n, id -> episode(idOf(n + 10), id, rating = null) }
        val titles = titlesOf(eps, shows)
        for ((id, rating) in ids.zip(ratings)) assertTrue(titles.getValue(id).madeForKids, "rating $rating")
    }

    @Test
    fun aMixedPgFourteenMaTitleCreditedToAdultSwimIsNotMadeForKids() {
        val studios = listOf(KidHold.KID_STUDIOS.first(), adultNetwork)
        val s = idOf(1)
        val eps =
            listOf(
                episode(idOf(10), s, rating = "TV-PG"),
                episode(idOf(11), s, rating = "TV-14"),
                episode(idOf(12), s, rating = "TV-MA"),
            )
        val title = titlesOf(eps, listOf(series(s, rating = "TV-PG", studios = studios))).getValue(s)
        assertFalse(title.madeForKids)
    }

    // A country rating ranks on RatingMap levels, as a US one does: the app runs against any server.
    @Test
    fun aCountryRatedTitleCreditedToAdultSwimIsGrownUpOnlyAtPgOrHigher() {
        val studios = listOf(KidHold.KID_STUDIOS.first(), adultNetwork)
        val ratings = listOf("GB-15" to false, "DE-16" to false, "DE-0" to true, "DE-6" to true)
        val ids = ratings.indices.map { idOf(it + 1) }
        val shows = ids.zip(ratings).map { (id, r) -> series(id, rating = r.first, studios = studios) }
        val eps = ids.mapIndexed { n, id -> episode(idOf(n + 10), id, rating = null) }
        val titles = titlesOf(eps, shows)
        for ((id, r) in ids.zip(ratings)) assertEquals(r.second, titles.getValue(id).madeForKids, "rating ${r.first}")
    }

    // #1440: the teen tags are frozen with the catalog that reads them, so a change fails here first.
    @Test
    fun theTeenTagsAreFiftyDistinctFoldedNames() {
        assertEquals(50, TEEN_TAGS.size)
        assertEquals(TEEN_TAGS.distinct(), TEEN_TAGS)
        for (tag in TEEN_TAGS) assertEquals(foldNameAscii(tag), tag, "$tag is folded, so the exact match can find it")
    }

    @Test
    fun everyTeenTagIsTeenEvidenceInAnyCase() {
        for (tag in TEEN_TAGS) {
            for (spelled in listOf(tag, tag.uppercase())) {
                val film = movie(idOf(1), rating = "PG-13", tags = listOf("other", spelled))
                assertTrue(titlesOf(listOf(film)).getValue(idOf(1)).hasTeenEvidence(), spelled)
            }
        }
    }

    // Exact, not a prefix, a suffix or a part: a longer or shorter tag, or the tag in a phrase, is another tag.
    @Test
    fun aTagThatOnlyStartsOrEndsLikeATeenTagIsNoEvidence() {
        for (tag in listOf("teenagers", "teenager movie", "high school musical", "school", "high", "teen-drama")) {
            assertFalse(tag in TEEN_TAGS, "the fixture $tag is not itself a teen tag")
            val film = movie(idOf(1), rating = "PG-13", tags = listOf(tag))
            assertFalse(titlesOf(listOf(film)).getValue(idOf(1)).hasTeenEvidence(), tag)
        }
    }
}
