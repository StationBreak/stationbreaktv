// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.KidHold
import tv.stationbreak.core.engine.PoolEvaluator
import tv.stationbreak.core.engine.collection
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.engine.movie
import tv.stationbreak.core.engine.rules
import tv.stationbreak.core.engine.snapshot
import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.CollectionNames
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.RuleCollection
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.ordering.fnv1a64
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.rules.FilterKind
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogV3Test {
    private val v3 = CATALOG_V3_RECIPES

    // Catalog 2's recipes, which catalog 3 replaced.
    private val v2 = CATALOG_V2_RECIPES
    private val animeOnlyKeys =
        setOf(
            "level-up",
            "little-spirits",
            "tokyo-after-school",
            "giant-robot-hour",
            "power-level",
            "cherry-blossom-hour",
        )

    private fun recipe(key: String): Recipe = checkNotNull(v3.firstOrNull { it.key == key }) { "no recipe $key" }

    // An opt-in recipe's sources are exempt (as exclusions are, Resolution 7): what it holds back from the leftovers
    // must be broad, and scrapers disagree on the spelling, so it keeps every non-TMDB genre catalog 2 gave it. Its
    // filters are not exempt.
    @Test
    fun everyGenreIsATmdbGenreOrAnime() {
        for (r in v3) {
            val sources = if (r.optIn) emptyList() else r.sources.filterIsInstance<Source.Genre>().map { it.name }
            for (name in sources + r.filters?.genres.orEmpty()) {
                assertTrue(
                    name in TMDB_GENRES || name in SCRAPER_GENRES || name in EXEMPT_AT_6[r.key].orEmpty() ||
                        name in EXEMPT_AT_7[r.key].orEmpty() || name in EXEMPT_AT_8[r.key].orEmpty(),
                    "${r.key} has genre $name",
                )
            }
        }
    }

    // What an opt-in recipe holds back from the leftovers never narrows at the swap: it keeps every catalog-2 source,
    // excludes nothing catalog 2 did not, and filters no more than catalog 2 did.
    @Test
    fun theOptInRecipesKeepEveryCatalogTwoSource() {
        val optIn = v2.filter { it.optIn }
        assertTrue(optIn.isNotEmpty())
        for (old in optIn) {
            val new = recipe(old.key)
            assertTrue(new.optIn, old.key)
            assertTrue(new.sources.containsAll(old.sources), "${old.key} lost ${old.sources - new.sources.toSet()}")
            val added = new.exclusions - old.exclusions.toSet()
            assertTrue(added.isEmpty(), "${old.key} excludes more: $added")
            // No filter where catalog 2 had none (one, if catalog 2 had it, must be the same).
            assertTrue(new.filters == null || new.filters == old.filters, "${old.key} filters more")
        }
    }

    @Test
    fun everyRecipeIsThemedAndCurated() {
        for (r in v3) {
            assertNotNull(r.theme, r.key)
            assertEquals(OrderingMode.Curated, r.ordering, r.key)
            assertTrue(r.collectionHints.isEmpty(), r.key)
        }
    }

    @Test
    fun theFourAnimeChannelsAreAnimeOnly() {
        assertEquals(animeOnlyKeys, v3.filter { checkNotNull(it.theme).animeOnly }.map { it.key }.toSet())
    }

    @Test
    fun noKidRecipeHasFamilyAndTheFamilyBandHasTwoThatDo() {
        assertEquals(emptyList(), v3.filter { it.kidSafe && Source.Genre("Family") in it.sources }.map { it.key })
        val inFamilyBand = v3.filter { it.band == Band.Family && Source.Genre("Family") in it.sources }
        assertEquals(listOf("rainy-day-matinee", "popcorn-matinee", "prime-time-pals"), inFamilyBand.map { it.key })
    }

    @Test
    fun laughTrackIsComedyAloneAndComedyCountyIsGenreComedy() {
        val laugh = recipe("laugh-track")
        val sitcom = listOf(Source.Genre("Comedy"), Source.Tag("sitcom"), Source.Tag("situation comedy"))
        assertEquals(sitcom, laugh.sources)
        // Catalog 5 (#786) narrowed this from every TMDB genre but Comedy, Family and Romance (CatalogGapsTest).
        val notASitcom = setOf("Animation", "Documentary", "Reality", "News", "Talk", "Soap")
        val twists = checkNotNull(recipe("satire-desk").filters?.genres)
        val shape = setOf("Horror", "Thriller")
        assertEquals(notASitcom + shape + twists, laugh.filters?.notGenres?.toSet())
        val county = recipe("satire-desk")
        assertEquals("Oddly Funny", county.name)
        assertEquals("Comedy with a twist of something else, in half-hour bites.", county.personality)
        assertEquals(listOf(Source.Genre("Comedy")), county.sources)
        assertEquals(
            listOf(
                "Crime",
                "Action",
                "Mystery",
                "Fantasy",
                "Science Fiction",
                "Music",
                "Action & Adventure",
                "Sci-Fi & Fantasy",
            ),
            county.filters?.genres,
        )
    }

    @Test
    fun oddlyFunnyKeepsSatireDesksKeyAndLivesInGeneral() {
        val county = recipe("satire-desk")
        assertEquals(190, county.number)
        assertEquals(Band.General, county.band)
    }

    @Test
    fun theHalfHourChannelsKeepTheirRuntimeCeilings() {
        assertEquals(50, recipe("laugh-track").filters?.maxRuntimeMinutes)
        assertEquals(45, recipe("satire-desk").filters?.maxRuntimeMinutes)
    }

    // Catalog 35 (#1298): a long half-hour episode stays on Oddly Funny; a 51 or 81 minute one stays out.
    @Test
    fun oddlyFunnyAirsEpisodesUpTo45MinutesAndNoLonger() {
        val rules = RecipeResolver.resolve(recipe("satire-desk"), SERVER, 0, NO_NAMES, NO_LIBRARY)
        val settings = rules.toSchedulerSettings()
        for (minutes in listOf(22L, 36L, 40L, 44L, 45L)) {
            assertTrue(settings.isAirable(minutes * MS_PER_MINUTE, ScheduleItemKind.Episode), "$minutes min airs")
        }
        for (minutes in listOf(46L, 51L, 81L)) {
            assertFalse(settings.isAirable(minutes * MS_PER_MINUTE, ScheduleItemKind.Episode), "$minutes min stays out")
        }
    }

    // Catalog 46 (#1297): a 45 to 50 minute sitcom two-parter stays on Laugh Track; an hour-long show does not.
    @Test
    fun laughTrackAirsSitcomTwoPartersUpTo50MinutesAndNoLonger() {
        val rules = RecipeResolver.resolve(recipe("laugh-track"), SERVER, 0, NO_NAMES, NO_LIBRARY)
        val settings = rules.toSchedulerSettings()
        for (minutes in listOf(22L, 35L, 45L, 48L, 50L)) {
            assertTrue(settings.isAirable(minutes * MS_PER_MINUTE, ScheduleItemKind.Episode), "$minutes min airs")
        }
        for (minutes in listOf(51L, 60L, 81L)) {
            assertFalse(settings.isAirable(minutes * MS_PER_MINUTE, ScheduleItemKind.Episode), "$minutes min stays out")
        }
    }

    @Test
    fun theFormatPromisesAreWhereTheyShouldBe() {
        val matinee = recipe("rainy-day-matinee")
        assertNull(matinee.theme?.format, "no format bonus: it would out-home the Popcorn and Toons channels (#1002)")
        assertEquals(FilterKind.Movie, matinee.filters?.kind)
        for (key in listOf("laugh-track", "satire-desk", "homeroom")) {
            val r = recipe(key)
            assertEquals(FormatPromise.ShortSeries, r.theme?.format, key)
            assertEquals(FilterKind.Episode, r.filters?.kind, key)
            assertTrue("Animation" in r.filters?.notGenres.orEmpty(), key)
        }
        // Sunday Funnies (#1439) is the animated one: it reads Animation as its source and keeps it, with Comedy.
        val funnies = recipe("sunday-funnies")
        assertEquals(FormatPromise.ShortSeries, funnies.theme?.format)
        assertEquals(FilterKind.Episode, funnies.filters?.kind)
        assertEquals(listOf(Source.Genre("Animation")), funnies.sources)
        val promised = v3.filter { it.theme?.format != null }.map { it.key }.toSet()
        assertEquals(setOf("laugh-track", "satire-desk", "homeroom", "sunday-funnies"), promised)
    }

    @Test
    fun mustAlsoMatchFiltersAreWhereTheyShouldBe() {
        val kungFu = recipe("kung-fu-theater").filters
        assertEquals(listOf("Action", "Adventure", "Drama", "Fantasy", "History", "Martial Arts"), kungFu?.genres)
        assertEquals(listOf("Science Fiction", "Sci-Fi"), kungFu?.notGenres)
        assertEquals(listOf("Science Fiction", "Sci-Fi & Fantasy"), recipe("deep-space-drift").filters?.genres)
        assertEquals(listOf("Horror", "Science Fiction", "Thriller"), recipe("creature-feature").filters?.genres)
        assertEquals(listOf("Animation"), recipe("cartoons-after-dark").filters?.genres)
        assertEquals(
            listOf(
                "Science Fiction",
                "Horror",
                "Action",
                "Adventure",
                "Fantasy",
                "Thriller",
                "Sci-Fi & Fantasy",
                "Action & Adventure",
            ),
            recipe("rubber-suit-theatre").filters?.genres,
        )
    }

    @Test
    fun aV2CollectionHintBecomesAnExactCollectionAnchorUnlessAnAnchorCoversIt() {
        val dino = recipe("critter-channel").theme?.anchors
        assertEquals(listOf(Anchor(AnchorKind.Collection, NameMatcher.Exact("Dinosaurs"))), dino)
        // Covered by a prototype anchor, so not added twice.
        val westerns = recipe("dusty-trails").theme?.anchors.orEmpty()
        assertEquals(1, westerns.size)
    }

    @Test
    fun noRecipeHasCollectionHints() {
        assertTrue(v3.all { it.collectionHints.isEmpty() })
    }

    // What catalog 2 promised, as frozen in its manifest, and in catalog order.
    @Test
    fun keysNumbersBandsCeilingsAndOptInMatchCatalogTwo() {
        val kept = v3.map { it.key }.toSet() - NEW_SINCE_2
        assertEquals(v2.map { it.key }.toSet() - StarterCatalog.retiredKeys, kept)
        assertEquals(CATALOG_MANIFEST_V2.recipes.keys - StarterCatalog.retiredKeys, kept)
        for (new in v3.filter { it.key !in NEW_SINCE_2 }) {
            val old = CATALOG_MANIFEST_V2.recipes.getValue(new.key)
            // The waived renumberings of catalogs 8, 12 and 13 (#1002, #592, #1000); the Kids band of catalog 2 is the
            // three young bands now.
            val waived = NUMBERS_WAIVED_AT_13[new.key] ?: NUMBERS_WAIVED_AT_12[new.key] ?: NUMBERS_WAIVED_AT_8[new.key]
            assertEquals(waived ?: old.number, new.number, new.key)
            val rebanded = old.band == Band.Kids || new.key in NUMBERS_WAIVED_AT_12 || new.key in NUMBERS_WAIVED_AT_13
            val oldBand = if (rebanded) Band.of(new.number) else old.band
            assertEquals(oldBand, new.band, new.key)
            assertEquals(ceilingChangedSince2(new.key) ?: old.maxRating, new.maxRating, new.key)
            assertEquals(old.optIn, new.optIn, new.key)
        }
    }

    @Test
    fun grownUpRecipesKeepTheKidsGenreExclusionsAndAnimeAndKidRecipesHaveNone() {
        val kidsGenres = KidHold.KIDS_GENRES.map { Source.Genre(it) }
        for (r in v3) {
            if (r.maxRating != null && (r.key !in NEW_SINCE_2 || r.key in PLAIN_NEW_AT_31)) {
                assertEquals(emptyList(), r.exclusions, r.key)
                continue
            }
            assertTrue(r.exclusions.containsAll(kidsGenres), "${r.key} lets a kids' genre in")
            val excludesAnime = Source.Genre("Anime") in r.exclusions && Source.Tag("anime") in r.exclusions
            // An opt-in recipe keeps catalog 2's exclusions exactly: its holdback never narrows.
            assertEquals(r.key !in animeOnlyKeys && !r.optIn, excludesAnime, r.key)
        }
    }

    @Test
    fun guestOnlyIsExactlyTheYearRangeRecipes() {
        val expected =
            setOf(
                "flipbook",
                "rabbit-ears",
                "shag-carpet",
                "neon-decade",
                "dial-up",
                "flip-phone",
                "binge-row",
                "fresh-cut",
                "silver-screen",
            )
        assertEquals(expected, v3.filter { it.guestOnly }.map { it.key }.toSet())
    }

    @Test
    fun everyKidRecipeStaysKidSafe() {
        for (new in v3.filter { it.kidSafe }) {
            val old = v2.single { it.key == new.key }
            assertEquals(ceilingChangedSince2(new.key) ?: old.maxRating, new.maxRating, new.key)
            assertTrue(
                new.theme
                    ?.themeStudios
                    .orEmpty()
                    .isEmpty(),
                "${new.key} has theme studios",
            )
            // No kid recipe gains a genre source its live recipe did not have (but Little Farm at catalog 6, #591).
            val oldGenres = old.sources.filterIsInstance<Source.Genre>() + GENRES_GAINED_AT_6[new.key].orEmpty()
            for (g in new.sources.filterIsInstance<Source.Genre>()) {
                assertTrue(g in oldGenres, "${new.key} gains genre ${g.name}")
            }
            assertAnchorsPassTheKidHold(new)
        }
    }

    // A neutral library: for every collection or title anchor, a matching collection or title that holds three
    // films. Only the anchors can reach them. The R film is above every kid ceiling, so it proves the ceiling still
    // applies. The G drama is inside the ceiling but not made for kids, so it proves the made-for-kids gate still
    // applies. The TV-Y film passes both, and being kept proves the anchor reaches the pool.
    private fun assertAnchorsPassTheKidHold(r: Recipe) {
        val anchors = checkNotNull(r.theme).anchors.filter { it.kind != AnchorKind.Studio }
        if (anchors.isEmpty()) return
        val items = ArrayList<RuleItem>()
        val collections = ArrayList<RuleCollection>()
        val collectionNames = LinkedHashMap<CanonicalId, String>()
        val grownUp = HashSet<CanonicalId>()
        val kids = HashSet<CanonicalId>()
        for ((i, anchor) in anchors.withIndex()) {
            val name = anchor.match.folded
            val adult = movie(idOf(0x100 + 3 * i), rating = "R", genres = listOf("Drama"))
            val plain = movie(idOf(0x102 + 3 * i), rating = "G", genres = listOf("Drama"))
            val kid = movie(idOf(0x101 + 3 * i), rating = "TV-Y", genres = listOf("Kids"))
            grownUp.add(adult.item.id)
            grownUp.add(plain.item.id)
            kids.add(kid.item.id)
            if (anchor.kind == AnchorKind.Collection) {
                val id = idOf(0x1000 + i)
                collections.add(collection(id, movies = setOf(adult.item.id, kid.item.id, plain.item.id)))
                collectionNames[id] = name
                items.add(adult)
                items.add(kid)
                items.add(plain)
            } else {
                items.add(adult.copy(name = name))
                items.add(kid.copy(name = name))
                items.add(plain.copy(name = name))
            }
        }
        val names = CollectionNames(collectionNames)
        val library = snapshot(items = items, collections = collections)
        val rules = RecipeResolver.resolve(r, SERVER, 0, names, LibraryNames(library, names))
        val pool = PoolEvaluator.evaluate(rules, library, KidStatus.policyOf(r))
        val kept = pool.items.map { it.id }.toSet()
        assertEquals(kids, kept, "${r.key}: the kid films are kept and the grown-up ones held out")
        assertTrue(kept.none { it in grownUp }, r.key)
    }

    private fun kindLetter(kind: AnchorKind): Char =
        when (kind) {
            AnchorKind.Collection -> 'C'
            AnchorKind.Title -> 'T'
            AnchorKind.Studio -> 'S'
        }

    private fun matcherLetter(match: NameMatcher): Char =
        when (match) {
            is NameMatcher.Exact -> 'E'
            is NameMatcher.Prefix -> 'P'
            is NameMatcher.Contains -> 'C'
            is NameMatcher.Word -> 'W'
        }

    private fun digestOf(matchers: List<NameMatcher>): String =
        fnv1a64(matchers.joinToString("\n") { it.folded }.encodeToByteArray()).toString(HEX).padStart(HEX, '0')

    // Count, then a kind letter and a matcher letter for each anchor in order, then a digest of the folded names.
    private fun anchorPin(r: Recipe): String {
        val anchors = checkNotNull(r.theme).anchors
        val shape = anchors.joinToString(" ") { "${kindLetter(it.kind)}${matcherLetter(it.match)}" }
        return "${anchors.size} $shape ${digestOf(anchors.map { it.match })}"
    }

    private fun studioPin(r: Recipe): String {
        val studios = checkNotNull(r.theme).themeStudios
        return "${studios.size} ${studios.map(::matcherLetter).joinToString(" ")} ${digestOf(studios)}"
    }

    @Test
    fun theAnchorPortIsPinnedPerRecipe() {
        val actual = v3.filter { checkNotNull(it.theme).anchors.isNotEmpty() }.associate { it.key to anchorPin(it) }
        assertEquals(ANCHOR_PINS, actual)
    }

    // #998: a title whose only genre is Martial Arts (TVDb) reaches Fists & Fury; the filter must not drop it.
    @Test
    fun aMartialArtsOnlyTitleLandsOnKungFuTheater() {
        val kungFu = recipe("kung-fu-theater")
        val only = movie(idOf(1), genres = listOf("Martial Arts"))
        val withFamily = movie(idOf(2), genres = listOf("Martial Arts", "Family"))
        val comedy = movie(idOf(3), genres = listOf("Comedy"))
        val kungFuRules = rules(kungFu.sources, filters = kungFu.filters, formatVersion = 3)
        val pool = PoolEvaluator.evaluate(kungFuRules, snapshot(items = listOf(only, withFamily, comedy)))
        assertEquals(listOf(idOf(1), idOf(2)), pool.items.map { it.id })
    }

    @Test
    fun theThemeStudiosArePinnedPerRecipe() {
        val themed = v3.filter { checkNotNull(it.theme).themeStudios.isNotEmpty() }
        val actual = themed.associate { it.key to studioPin(it) }
        assertEquals(STUDIO_PINS, actual)
    }

    private companion object {
        const val HEX = 16
        const val MS_PER_MINUTE = 60_000L

        // Catalog 6 (#591): Small Sleuths' ceiling drops from PG to TV-Y7 (still kid-safe), and Little Farm takes the
        // preschool genres. The guards of catalog 3 against catalog 2 allow exactly these.
        val CEILINGS_LOWERED_AT_6 = mapOf("small-sleuths" to "TV-Y7")

        // Catalog 31 (#1186): Snowglobe's label goes from G to the Tots cap it always aired at. Fireside is new and
        // plain (as Spooky Sleepover is): a PG title with the Kids genre is Family tier and belongs on it.
        val CEILINGS_CHANGED_AT_31 = mapOf("snowglobe" to "TV-Y7")
        val PLAIN_NEW_AT_31 = setOf("fireside")

        fun ceilingChangedSince2(key: String): String? = CEILINGS_LOWERED_AT_6[key] ?: CEILINGS_CHANGED_AT_31[key]

        val EXEMPT_AT_6 = mapOf("little-farm" to setOf("Preschool", "Pre-school"))
        val GENRES_GAINED_AT_6 = EXEMPT_AT_6.mapValues { (_, names) -> names.map { Source.Genre(it) } }

        // Not a TMDB genre: anime. The preschool shelf scrapers file under their own genre; only Little Farm reads it
        // (EXEMPT_AT_6, #591).
        val SCRAPER_GENRES = setOf("Anime")

        // Catalog 7 (#994, #997, #998, #1000): TVDb / OMDb spellings, allowed per recipe and nowhere else.
        // Catalog 8 (#1002): the new young channels and the genre spellings the issue names, per recipe.
        val NEW_YOUNG_AT_8 =
            setOf(
                "big-screen-toons",
                "popcorn-matinee",
                "starship-sunday",
                "prime-time-pals",
                "homeroom",
                "mask-and-mantle",
                "level-up",
                "popcorn-epic",
                "nervous-laughter",
            )

        // Catalog 21 to 31 (#1019, #1020, #1018, #1017, #1022, #1021, #1023, #1024, #1025, #1026, #1186): Couch
        // Premiere,
        // Banners & Battlements, Ink & Paint, Wrong Side, Smoke-Filled Room, Short Stack, Out & About,
        // Festival Circuit, Wild Hours, Fjord & Fog, Fireside.
        val NEW_SINCE_2 =
            NEW_YOUNG_AT_8 + "couch-premiere" + "banners-and-battlements" + "ink-and-paint" + "wrong-side" +
                "smoke-filled-room" + "short-stack" + "out-and-about" + "festival-circuit" +
                "wild-hours" + "fjord-and-fog" + "fireside" + "sunday-funnies"

        // Catalog 26 (#1021), 28 (#1024): `Short` and `Indie` are IMDb / TVDb genres, not TMDB ones; only Short Stack
        // and Festival Circuit read them.
        val EXEMPT_AT_8 =
            mapOf(
                "starship-sunday" to setOf("Sci-Fi"),
                "popcorn-epic" to setOf("Sci-Fi"),
                "short-stack" to setOf("Short"),
                "festival-circuit" to setOf("Indie"),
            )
        val EXEMPT_AT_7 =
            mapOf(
                "starport" to setOf("Sci-Fi"),
                "one-season-only" to setOf("Mini-Series"),
                "life-stories" to setOf("Biography"),
                "game-night" to setOf("Game Show"),
                "couch-talk" to setOf("Talk Show"),
                "sideline" to setOf("Sport"),
                "open-road" to setOf("Travel"),
                "simmer" to setOf("Food"),
                "fixer-hour" to setOf("Home and Garden"),
                "curtain-call" to setOf("Musical"),
                "noir-nights" to setOf("Film-Noir"),
                "kung-fu-theater" to setOf("Martial Arts"),
            )
        val ANCHOR_PINS: Map<String, String> =
            mapOf(
                "sing-along-station" to "2 CE CE 5712baf4006b764f",
                "once-upon" to "7 CC CC CC CC CC CC CC ce8080ee78ee0447",
                "saturday-morning" to "7 TC TC TC TC TC TC SC fe91ece31251f408",
                "backyard-fort" to "5 CE CC CC CC CC 7cd2fff98c7f6103",
                "critter-channel" to "1 CE 152202ed9091902b",
                "rainy-day-matinee" to "6 CE CC CC CC CC CC fa7c3dbe02ed0065",
                "ink-and-paint" to "4 SE SE SP SP 2310f98379951cdf",
                "little-spirits" to "2 CC CC 7c01b9491d7d3f37",
                "snowglobe" to "1 CE 706901514473f67b",
                "giggle-garage" to "5 CC CC TC TC TC b74581ee91f458c0",
                "small-sleuths" to "2 CC TC 2d3ecea5830e4066",
                "spooky-sleepover" to "1 CE 7b1838992abd5610",
                "spoof-central" to "5 CC CC CC CC CC f325453ba896fe0a",
                "date-night" to "2 CC CC 8f09b42cbbc4db14",
                "open-road" to "1 CC 09b461b2dbd25c67",
                "always-december" to "5 CE CC CC CC CC 605e02b71d9c239c",
                "curtain-call" to "1 CE a41c6eb35250d6de",
                "silver-screen" to "6 CC CC CC CC CC CC b025a07232a56b96",
                "dead-drop" to "5 CC CC CC CC TE a114d47061f79bd7",
                "big-rumble" to "9 CC CC CC CC CC CC CC CP CC f7fdf2e3b2ad23d0",
                "kung-fu-theater" to "2 CC CC 6c0aaecbbc916f29",
                "front-lines" to "2 TP CC 29280815f17c088f",
                "dusty-trails" to "1 CE 97cedc9dfae2eaf2",
                "noir-nights" to "2 CC CC d631cf2e8ca00baf",
                "starport" to "5 CC CC CC CP TP 5e4078882166f323",
                "rubber-suit-theatre" to "4 CC CC CC CE 8ed8ce1f6c89cdca",
                "midnight-projector" to "4 CC CC CC CC 6602327b8627efac",
                "the-cheap-seats" to "9 CE TC TP TC TC TC TC TC SC e0a8deee6c0b9797",
                "cape-and-cowl" to "7 CC CC CC CC CC CC TC 2bec43d69e5fcdb7",
                "jack-o-lantern-lounge" to "6 CC CE CC CC CC CC 8e7e7ba4b5043d38",
                "paradox" to "1 CC 2724622aac041bd0",
                "deep-space-drift" to "5 TC TC TC TC CC a677c7cd1de3d7f8",
                "creature-feature" to "3 CC CC CC f86cab0b20215ddd",
                "giant-robot-hour" to "4 TC TC TC TC 7011d495573fbd6b",
                "tea-time" to "1 CE 939e2a7ac2fed760",
                "cartoons-after-dark" to "4 SC SC CC CC 9c2b04cc7e35d92f",
            )
        val STUDIO_PINS: Map<String, String> =
            mapOf(
                "little-spirits" to "3 C C C de3ccc88dd63debb",
                "prestige" to "10 C E E E E E P E E P 799fbba7c8955258",
                "kung-fu-theater" to "8 C C C C C C C C 1dab6d9025dc0aa9",
                "rubber-suit-theatre" to "3 W C C f6f880740abb9213",
                "tea-time" to "11 P W C P W P C C C C C db89332bceb39108",
                // Catalog 7 (#999): the World recipes rebuilt on studios; Whodunit Isles shares Tea Time's set.
                "whodunit-isles" to "11 P W C P W P C C C C C db89332bceb39108",
                "continental-drift" to "6 C C C C C C 937d0d34622f188f",
                "seoul-sundays" to "5 W W W W W 789ba92813c20086",
                "masala-hour" to "3 C C C 9c382452ff7eb8ee",
                "telenovela-tonight" to "4 C C C C 95e97009de92c3a6",
                "cartoons-after-dark" to "5 C C E E P 56928bf9033f4b0f",
                // Catalog 30 (#1026): the short names are exact so `TV 2` does not take a look-alike.
                "fjord-and-fog" to "5 E E E P E 3b531d7ebb5b24f8",
            )
    }
}
