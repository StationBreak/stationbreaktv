// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.collection
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.model.CollectionNames
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@Suppress("LargeClass") // One catalog and lineup fixture shared by every case; splitting it would copy the fixture.
class LineupPlannerTest {
    // Five grown-up recipes and one kids recipe, all filling.
    private val five = listOf("alpha" to 110, "bravo" to 120, "charlie" to 210, "delta" to 310, "echo" to 410)
    private val base = TestCatalog(five.map { (k, n) -> recipeOf(k, n) } + recipeOf("tots", 10))

    private fun fills(
        extra: Map<String, Int> = emptyMap(),
        catalog: StarterCatalogView = base,
    ): Map<String, Int> = catalog.recipes.associate { it.key to QUALIFYING_ITEMS } + extra

    private fun firstLineup(
        catalog: StarterCatalogView = base,
        extra: Map<String, Int> = emptyMap(),
        offset: Int = 0,
    ): Lineup {
        val lineup = planOf(null, libraryOf(fills(extra, catalog)), catalog, offset = offset)
        assertTrue(lineup.finalised, "the fixture lineup is finalised")
        return lineup
    }

    @Test
    fun firstSetupTurnsOnBestFillingUnderCap() {
        // 60 qualifying recipes in the Drama and Genre bands; r12 ties with r11 at the cut, and r11 wins by key.
        val keys = List(60) { "r" + it.toString().padStart(2, '0') }
        val catalog = TestCatalog(keys.mapIndexed { i, k -> recipeOf(k, 200 + i) })
        val fill = keys.mapIndexed { i, k -> k to QUALIFYING_ITEMS + if (i == 12) 11 else i }.toMap()
        val lineup = planOf(null, libraryOf(fill), catalog, nowMs = 77L)

        assertTrue(lineup.finalised)
        val on = lineup.channels.filter { it.state == ChannelState.On }
        assertEquals(FREE_ON, on.size)
        val expectedOn = keys.drop(13).toSet() + "r11" + "kids-odds" + "odds"
        assertEquals(expectedOn, lineup.onKeys())
        assertEquals(ChannelState.Shelf, lineup.channel("r12").state)
        assertEquals(ChannelState.Shelf, lineup.channel("r00").state)
        // Every recipe is on the lineup at its default number; the list is in number order.
        assertEquals(62, lineup.channels.size)
        catalog.recipes.forEach { assertEquals(it.number, lineup.channel(it.key).defaultNumber) }
        assertEquals(lineup.channels.map { it.number }, lineup.channels.map { it.number }.sortedBy { it })
        assertTrue(lineup.channels.all { it.onSinceMs == 77L && it.numberOverride == null && it.nameOverride == null })
        assertEquals(1, lineup.catalogVersion)
        assertEquals(0, lineup.utcOffsetMinutes)
        assertEquals(SERVER, lineup.serverId)
        assertEquals(USER, lineup.userId)
        val r30 = lineup.channel("r30").starter
        assertFalse(r30.edited)
        assertEquals(RecipeResolver.resolve(catalog.recipes[30], SERVER, 0, NO_NAMES, NO_LIBRARY), r30.rules)
    }

    @Test
    fun aKidsRecipeThatFillsOnlyWithGrownUpItemsIsNotSwitchedOn() {
        val four = TestCatalog(five.take(4).map { (k, n) -> recipeOf(k, n) } + recipeOf("tots", 10))
        val grownUpOnly = planOf(null, libraryOf(fills(catalog = four), alsoKids = emptySet()), four)
        assertTrue(grownUpOnly.finalised)
        assertEquals(ChannelState.Shelf, grownUpOnly.channel("tots").state, "tots fills only with grown-up items")

        val kidsItems = planOf(null, libraryOf(fills(catalog = four)), four)
        assertEquals(ChannelState.On, kidsItems.channel("tots").state, "with kids' items it fills")

        // A finalised lineup with "tots" on the shelf does not switch it on from grown-up items either.
        val shelved = firstLineup().withChannel("tots") { it.copy(state = ChannelState.Shelf) }
        val lonely = libraryOf(fills(), alsoKids = emptySet())
        assertEquals(ChannelState.Shelf, planOf(shelved, lonely, base).channel("tots").state)
        assertEquals(ChannelState.On, planOf(shelved, libraryOf(fills()), base).channel("tots").state)
    }

    @Test
    fun aNewStarterIsWrittenBackToBack() {
        val rules = firstLineup().channels.mapNotNull { (it.source as? ChannelSource.Starter)?.rules }
        assertTrue(rules.isNotEmpty() && rules.all { it.timing.alignToGrid == false })
    }

    private fun LineupChannel.unset(): LineupChannel =
        copy(source = starter.copy(rules = starter.rules.copy(timing = starter.rules.timing.copy(alignToGrid = null))))

    @Test
    fun anUneditedStarterStoredWithoutAlignToGridBecomesBackToBack() {
        val old =
            firstLineup()
                .withChannel("alpha") { it.unset() }
                .withChannel("bravo") { it.unset().let { c -> c.copy(source = c.starter.copy(edited = true)) } }
                .withChannel("charlie") { it.copy(source = ChannelSource.Custom(it.unset().starter.rules)) }
                .withChannel("echo") { it.unset().copy(state = ChannelState.UserHidden) }
        // A call without a full collection pass re-resolves nothing, so only the migration can change these.
        val unsynced = libraryOf(fills(), collectionsSynced = false)
        val next = planOf(old, unsynced, base, nowMs = 2_000L)
        val alpha = old.channel("alpha").starter.rules
        assertEquals(alpha.copy(timing = alpha.timing.copy(alignToGrid = false)), next.channel("alpha").starter.rules)
        assertEquals(
            false,
            next
                .channel("echo")
                .starter.rules.timing.alignToGrid,
            "a hidden starter too",
        )
        assertNull(
            next
                .channel("bravo")
                .starter.rules.timing.alignToGrid,
            "an edited channel is never touched",
        )
        assertEquals(old.channel("charlie"), next.channel("charlie"), "a custom channel is never touched")
        assertEquals(next, planOf(next, unsynced, base, nowMs = 3_000L), "once migrated it stays put")
    }

    @Test
    fun fewQualifiersStillFinalise() {
        // #1246: four qualifiers finalise with those four and the leftovers on, never an empty guide.
        val short = fills(mapOf("echo" to QUALIFYING_ITEMS - 1, "tots" to 0))
        val lineup = planOf(null, libraryOf(short), base, offset = -300)
        assertTrue(lineup.finalised)
        assertEquals(setOf("alpha", "bravo", "charlie", "delta", "kids-odds", "odds"), lineup.onKeys())
        assertEquals(-300, lineup.utcOffsetMinutes)

        // The next sync brings the fifth: the selection switches it on from the boundary, on the lineup's own offset.
        val next = planOf(lineup, libraryOf(fills(mapOf("tots" to 0))), base, offset = -240)
        assertEquals(-300, next.utcOffsetMinutes)
        assertEquals(nextDayStart(1_000L, -300), next.channel("echo").onSinceMs)
        assertEquals(ChannelState.On, next.channel("echo").state)
    }

    @Test
    fun noQualifierStillFinalisesWithTheLeftoversOn() {
        val none = planOf(null, libraryOf(mapOf("zulu" to 3)), base)
        assertTrue(none.finalised, "the library has playable titles, so the leftovers air them")
        assertEquals(setOf("kids-odds", "odds"), none.onKeys())
    }

    @Test
    fun firstChoiceWaitsForTheCollectionPass() {
        val waiting = planOf(null, libraryOf(fills(), collectionsSynced = false), base, offset = -300)
        assertFalse(waiting.finalised, "no first choice before the collection pass")
        assertTrue(waiting.channels.isEmpty())
        assertEquals(-300, waiting.utcOffsetMinutes)

        val synced = planOf(waiting, libraryOf(fills(), collectionsSynced = true), base, offset = -240)
        assertTrue(synced.finalised)
        assertEquals(-240, synced.utcOffsetMinutes)
        assertEquals(five.map { it.first }.toSet() + "tots" + "kids-odds" + "odds", synced.onKeys())
    }

    @Test
    fun theFirstChoiceCanBeToldNotToWaitForTheCollectionPass() {
        val unsynced = libraryOf(fills(), collectionsSynced = false)
        val plain = LineupPlanner.plan(null, SERVER, USER, 0, unsynced, NO_NAMES, 1_000L, nextDayStart(1_000L), base)
        assertFalse(plain.finalised, "the default still waits")

        val told =
            LineupPlanner.plan(
                null,
                SERVER,
                USER,
                0,
                unsynced,
                NO_NAMES,
                1_000L,
                nextDayStart(1_000L),
                base,
                withoutCollections = true,
            )
        assertTrue(told.finalised)
        assertEquals(five.map { it.first }.toSet() + "tots" + "kids-odds" + "odds", told.onKeys())
    }

    @Test
    fun aRecipeThatFillsOnlyThroughItsCollectionIsOnAtFirstChoice() {
        // 60 recipes fill on their own, so the lineup is at the cap; "kaiju" fills only through its collection.
        val keys = List(60) { "r" + it.toString().padStart(2, '0') }
        val kaiju = recipeOf("kaiju", 320, hints = listOf("Kaiju"))
        val catalog = TestCatalog(keys.mapIndexed { i, k -> recipeOf(k, 200 + i) } + kaiju)
        val fill = keys.associateWith { QUALIFYING_ITEMS } + mapOf("kaiju" to 0, "monsters" to 4 * QUALIFYING_ITEMS)
        val library = libraryOf(fill, collectionsSynced = true)
        val members =
            library.items
                .filter { it.genres == listOf("monsters") }
                .map { it.item.id }
                .toSet()
        val kaijuId = idOf(0xC1)
        val withCollection = library.copy(collections = mapOf(kaijuId to collection(kaijuId, movies = members)))

        val without = planOf(null, library, catalog)
        assertEquals(ChannelState.Shelf, without.channel("kaiju").state, "shelved without its collection")

        val names = CollectionNames(mapOf(kaijuId to "Kaiju"))
        val lineup = planOf(null, withCollection, catalog, names = names)
        assertEquals(FREE_ON, lineup.channels.count { it.state == ChannelState.On })
        assertEquals(ChannelState.On, lineup.channel("kaiju").state, "ranked first by its fill")
        assertEquals(
            kaiju.sources + Source.Collection(kaijuId),
            lineup
                .channel("kaiju")
                .starter.rules.sources,
        )
    }

    private val kaiju = recipeOf("kaiju", 320, hints = listOf("Kaiju"))
    private val mecha = recipeOf("mecha", 330, hints = listOf("Mecha"))
    private val hinted = TestCatalog(base.recipes + kaiju + mecha)
    private val kaijuId = idOf(0xC1)
    private val mechaId = idOf(0xC2)

    // Kaiju fills and is switched on; mecha does not fill and waits on the shelf.
    private fun hintedLibrary(synced: Boolean = true): RuleSnapshot {
        val fill = fills(mapOf("mecha" to 0), hinted)
        return libraryOf(fill, collectionsSynced = synced)
    }

    @Test
    fun aCollectionAppearingLaterReachesUneditedStarters() {
        val first = planOf(null, hintedLibrary(), hinted)
        assertEquals(
            kaiju.sources,
            first
                .channel("kaiju")
                .starter.rules.sources,
        )
        assertEquals(ChannelState.Shelf, first.channel("mecha").state)
        val seeded =
            first.withChannel("kaiju") {
                it.copy(source = it.starter.copy(rules = it.starter.rules.copy(seed = Seed(42uL))))
            }

        // The collections appear on a later synced call, with no catalog change.
        val names = CollectionNames(mapOf(kaijuId to "kaiju", mechaId to "MECHA"))
        val next = planOf(seeded, hintedLibrary(), hinted, nowMs = 2_000L, names = names)
        val rules = next.channel("kaiju").starter.rules
        assertEquals(kaiju.sources + Source.Collection(kaijuId), rules.sources)
        assertEquals(Seed(42uL), rules.seed, "the seed is kept")
        assertEquals(
            first
                .channel("kaiju")
                .starter.rules.timing,
            rules.timing,
            "the timing is kept",
        )
        assertEquals(first.channel("kaiju").onSinceMs, next.channel("kaiju").onSinceMs)
        val shelved = next.channel("mecha")
        assertEquals(ChannelState.Shelf, shelved.state)
        assertEquals(mecha.sources + Source.Collection(mechaId), shelved.starter.rules.sources, "a shelved starter too")
        // The same names again give the same rules, so nothing changes.
        assertEquals(next, planOf(next, hintedLibrary(), hinted, nowMs = 3_000L, names = names))
    }

    @Test
    fun anEditedStarterKeepsItsRulesWhenCollectionsAppear() {
        val first = planOf(null, hintedLibrary(), hinted)
        val editedRules =
            first
                .channel("kaiju")
                .starter.rules
                .copy(name = "Mine")
        val edited =
            first.withChannel("kaiju") {
                it.copy(source = ChannelSource.Starter("kaiju", edited = true, rules = editedRules))
            }
        val names = CollectionNames(mapOf(kaijuId to "Kaiju"))
        assertEquals(edited, planOf(edited, hintedLibrary(), hinted, nowMs = 2_000L, names = names))
    }

    @Test
    fun anUnsyncedCallChangesNoRules() {
        val first = planOf(null, hintedLibrary(), hinted)
        assertTrue(first.finalised)
        val names = CollectionNames(mapOf(kaijuId to "Kaiju", mechaId to "Mecha"))
        assertEquals(first, planOf(first, hintedLibrary(synced = false), hinted, nowMs = 2_000L, names = names))

        // Once synced the hints resolve; a later unsynced call that is missing the collections keeps them.
        val synced = planOf(first, hintedLibrary(), hinted, nowMs = 3_000L, names = names)
        assertEquals(
            kaiju.sources + Source.Collection(kaijuId),
            synced
                .channel("kaiju")
                .starter.rules.sources,
        )
        assertEquals(synced, planOf(synced, hintedLibrary(synced = false), hinted, nowMs = 4_000L))
    }

    @Test
    fun leftoversAlwaysOnAt33And199() {
        val lineup = firstLineup()
        val kids = lineup.channel("kids-odds")
        assertEquals(LineupIds.leftovers("kids-odds"), kids.id)
        assertEquals(33, kids.number)
        assertEquals(ChannelState.On, kids.state)
        assertEquals(ChannelSource.Leftovers("kids-odds", "PG"), kids.source)
        val grown = lineup.channel("odds")
        assertEquals(LineupIds.leftovers("odds"), grown.id)
        assertEquals(199, grown.number)
        assertEquals(ChannelState.On, grown.state)
        assertEquals(ChannelSource.Leftovers("odds", null), grown.source)
        // They stay on when the library empties.
        val empty = planOf(lineup, libraryOf(emptyMap()), base)
        assertEquals(ChannelState.On, empty.channel("odds").state)
        assertEquals(ChannelState.On, empty.channel("kids-odds").state)
    }

    @Test
    fun aLeftoversCeilingComesFromTheCatalogOnEveryCall() {
        val catalog = TestCatalog(base.recipes, leftovers = StarterCatalog.leftovers)
        val stored =
            firstLineup(catalog).withChannel("kids-odds-and-ends") {
                it.copy(source = ChannelSource.Leftovers("kids-odds-and-ends", null))
            }
        // The same catalog version, synced or not: the ceiling is the catalog's.
        for (synced in listOf(true, false)) {
            val next = planOf(stored, libraryOf(fills(), collectionsSynced = synced), catalog, nowMs = 2_000L)
            assertEquals(ChannelSource.Leftovers("kids-odds-and-ends", "PG"), next.channel("kids-odds-and-ends").source)
        }

        // A leftovers channel whose key left the catalog keeps the ceiling it has.
        val without = TestCatalog(base.recipes, leftovers = StarterCatalog.leftovers.filter { it.number != 33 })
        val kept = planOf(stored, libraryOf(fills()), without, nowMs = 2_000L)
        assertEquals(ChannelSource.Leftovers("kids-odds-and-ends", null), kept.channel("kids-odds-and-ends").source)
    }

    @Test
    fun optInNeverTurnsOnByItself() {
        val late = recipeOf("late", 510, optIn = true)
        val catalog = TestCatalog(base.recipes + late)
        // Four ordinary qualifiers and a full opt-in recipe: the opt-in stays off.
        val four = fills(mapOf("echo" to 0, "tots" to 0, "late" to 500), catalog)
        assertEquals(ChannelState.Shelf, planOf(null, libraryOf(four), catalog).channel("late").state)

        val lineup = planOf(null, libraryOf(fills(mapOf("late" to 500), catalog)), catalog)
        assertTrue(lineup.finalised)
        assertEquals(ChannelState.Shelf, lineup.channel("late").state)
        val again = planOf(lineup, libraryOf(fills(mapOf("late" to 900), catalog)), catalog)
        assertEquals(ChannelState.Shelf, again.channel("late").state)
    }

    // ADR-0026 and Task 6: a shelved studio starter is switched on at 5 (the resolver's floor), whether it was stored
    // at 4 or at 3: never lower than the 4 it said.
    @Test
    fun aShelvedStudioStarterThatSays4IsSwitchedOnAt7() {
        val sources = listOf(Source.Genre("scifi"), Source.Studio("Studio A"))
        val catalog = TestCatalog(base.recipes + recipeOf("scifi", 330, sources = sources))
        for (stored in listOf(3, 4)) {
            val lineup =
                firstLineup(catalog, mapOf("scifi" to QUALIFYING_ITEMS - 1)).withChannel("scifi") {
                    it.copy(source = it.starter.copy(rules = it.starter.rules.copy(formatVersion = stored)))
                }
            assertEquals(ChannelState.Shelf, lineup.channel("scifi").state)
            val scifi = planOf(lineup, libraryOf(fills(catalog = catalog)), catalog, nowMs = 5_000L).channel("scifi")
            assertEquals(ChannelState.On, scifi.state)
            assertEquals(7, scifi.starter.rules.formatVersion, "stored at $stored")
            assertEquals(sources, scifi.starter.rules.sources)
        }
    }

    @Test
    fun userHiddenNeverReturns() {
        val catalog = TestCatalog(base.recipes + recipeOf("scifi", 330))
        val lineup =
            firstLineup(catalog, mapOf("scifi" to 0))
                .withChannel("alpha") { it.copy(state = ChannelState.UserHidden) }
                .withChannel("scifi") { it.copy(state = ChannelState.UserHidden) }
                .withChannel("odds") { it.copy(state = ChannelState.UserHidden) }
        val next = planOf(lineup, libraryOf(fills(mapOf("alpha" to 500, "scifi" to 500), catalog)), catalog)
        assertEquals(ChannelState.UserHidden, next.channel("alpha").state)
        assertEquals(ChannelState.UserHidden, next.channel("scifi").state)
        assertEquals(ChannelState.UserHidden, next.channel("odds").state)
    }

    @Test
    fun channelAddedAfterClockChangeUsesLineupOffset() {
        val catalog = TestCatalog(base.recipes + recipeOf("scifi", 330))
        val lineup = firstLineup(catalog, mapOf("scifi" to 0), offset = -300)
        assertEquals(-300, lineup.utcOffsetMinutes)
        // The device's standard offset is now -240; the lineup keeps the -300 it was set up with.
        val next = planOf(lineup, libraryOf(fills(catalog = catalog)), catalog, offset = -240)
        assertEquals(-300, next.utcOffsetMinutes)
        val scifi = next.channel("scifi")
        assertEquals(ChannelState.On, scifi.state)
        assertEquals(-300, scifi.starter.rules.timing.broadcastDay.utcOffsetMinutes)
    }

    @Test
    fun catalogUpdateRefreshesUneditedOnly() {
        val lineup =
            firstLineup()
                .withChannel("alpha") {
                    it.copy(source = it.starter.copy(rules = it.starter.rules.copy(seed = Seed(42uL))))
                }.withChannel("bravo") { it.copy(source = it.starter.copy(edited = true)) }
        val custom = ChannelSource.Custom(lineup.channel("charlie").starter.rules)
        val withCustom = lineup.withChannel("charlie") { it.copy(source = custom) }
        val wider = listOf(Source.Genre("alpha"), Source.Tag("extra"))
        val v2 =
            TestCatalog(
                base.recipes.map {
                    when (it.key) {
                        "alpha" -> recipeOf("alpha", 110, sources = wider)
                        "bravo" -> recipeOf("bravo", 120, sources = wider)
                        "charlie" -> recipeOf("charlie", 210, sources = wider)
                        else -> it
                    }
                },
                version = 2,
            )
        val next = planOf(withCustom, libraryOf(fills()), v2, nowMs = 9_000L)
        assertEquals(2, next.catalogVersion)
        val alpha = next.channel("alpha").starter
        assertEquals(wider, alpha.rules.sources)
        assertEquals(Seed(42uL), alpha.rules.seed, "the seed is kept")
        assertEquals(
            lineup
                .channel("alpha")
                .starter.rules.timing,
            alpha.rules.timing,
            "the timing is kept",
        )
        assertEquals(lineup.channel("bravo").source, next.channel("bravo").source)
        assertEquals(custom, next.channel("charlie").source)
        assertEquals(lineup.channel("alpha").onSinceMs, next.channel("alpha").onSinceMs)
    }

    @Test
    fun removedRecipeBecomesCustom() {
        val lineup = firstLineup()
        val v2 =
            TestCatalog(
                base.recipes.filter { it.key != "charlie" },
                version = 2,
                leftovers = TEST_LEFTOVERS.filter { it.key != "odds" },
            )
        val next = planOf(lineup, libraryOf(fills()), v2)
        val before = lineup.channel("charlie")
        val after = next.channel("charlie")
        assertEquals(LineupIds.starter("charlie"), after.id)
        assertEquals(ChannelSource.Custom(before.starter.rules), after.source)
        assertEquals(before.copy(source = after.source), after)
        assertEquals(lineup.channel("odds"), next.channel("odds"), "a removed leftovers channel is kept as it is")
    }

    @Test
    fun catalogDowngradeChangesNothing() {
        val catalog = TestCatalog(base.recipes + recipeOf("scifi", 330), version = 2)
        val lineup = firstLineup(catalog, mapOf("scifi" to 0))
        val older = TestCatalog(base.recipes, version = 1)
        val next = planOf(lineup, libraryOf(fills(mapOf("scifi" to 500), catalog), collectionsSynced = true), older)
        assertEquals(lineup, next)
        assertEquals(2, next.catalogVersion)
    }

    @Test
    fun newRecipeAtOccupiedNumberDoesNotCollide() {
        val lineup = firstLineup().withChannel("alpha") { it.copy(numberOverride = 150) }
        val v2 = TestCatalog(base.recipes + recipeOf("nova", 150) + recipeOf("mars", 160), version = 2)
        val next = planOf(lineup, libraryOf(fills(catalog = v2)), v2, nowMs = 9_000L)
        val nova = next.channel("nova")
        assertEquals(ChannelState.Shelf, nova.state)
        assertNull(nova.defaultNumber)
        assertNull(nova.number)
        assertEquals(150, next.channel("alpha").number)
        val mars = next.channel("mars")
        assertEquals(ChannelState.On, mars.state, "a new recipe at a free number that fills turns on")
        assertEquals(160, mars.number)
        assertEquals(nextDayStart(9_000L), mars.onSinceMs, "from the boundary")
        assertIs<ChannelSource.Starter>(nova.source)
    }

    @Test
    fun newerCatalogWaitsForCollections() {
        val lineup = firstLineup()
        val wider = listOf(Source.Genre("alpha"), Source.Tag("extra"))
        val v2 =
            TestCatalog(
                base.recipes.map { if (it.key == "alpha") recipeOf("alpha", 110, sources = wider) else it } +
                    recipeOf("mars", 160),
                version = 2,
            )
        val unsynced = planOf(lineup, libraryOf(fills(catalog = v2), collectionsSynced = false), v2, nowMs = 9_000L)
        assertEquals(1, unsynced.catalogVersion, "the catalog waits")
        assertEquals(lineup.channels, unsynced.channels, "no rules change and no recipe is added")

        val synced = planOf(unsynced, libraryOf(fills(catalog = v2)), v2, nowMs = 10_000L)
        assertEquals(2, synced.catalogVersion)
        assertEquals(
            wider,
            synced
                .channel("alpha")
                .starter.rules.sources,
        )
        assertEquals(ChannelState.On, synced.channel("mars").state)
        assertEquals(nextDayStart(10_000L), synced.channel("mars").onSinceMs, "from the boundary")
    }

    @Test
    fun aNewerCatalogCanBeToldNotToWaitForCollections() {
        val lineup = firstLineup()
        val excluded = listOf(Source.Genre("Kids"))
        val v2 =
            TestCatalog(
                base.recipes.map { if (it.key == "alpha") recipeOf("alpha", 110).copy(exclusions = excluded) else it },
                version = 2,
            )
        val unsynced = libraryOf(fills(catalog = v2), collectionsSynced = false)
        val waiting = LineupPlanner.plan(lineup, SERVER, USER, 0, unsynced, NO_NAMES, 9_000L, nextDayStart(9_000L), v2)
        assertEquals(1, waiting.catalogVersion, "the default still waits")
        assertEquals(lineup.channels, waiting.channels)

        val told =
            LineupPlanner.plan(
                lineup,
                SERVER,
                USER,
                0,
                unsynced,
                NO_NAMES,
                9_000L,
                nextDayStart(9_000L),
                v2,
                withoutCollections = true,
            )
        assertEquals(2, told.catalogVersion)
        assertEquals(
            excluded,
            told
                .channel("alpha")
                .starter.rules.exclusions,
        )
        assertEquals(lineup.channel("bravo").starter.rules, told.channel("bravo").starter.rules)
    }

    @Test
    fun aCollectionPassThatLandsAfterTheGiveUpStillReachesTheStarters() {
        val kaiju = recipeOf("kaiju", 320, hints = listOf("Kaiju"))
        val v1 = TestCatalog(base.recipes + kaiju)
        val v2 = TestCatalog(base.recipes + kaiju, version = 2)
        val lineup = firstLineup(v1, extra = mapOf("kaiju" to QUALIFYING_ITEMS))
        val unsynced = libraryOf(fills(catalog = v2), collectionsSynced = false)
        val told =
            LineupPlanner.plan(
                lineup,
                SERVER,
                USER,
                0,
                unsynced,
                NO_NAMES,
                9_000L,
                nextDayStart(9_000L),
                v2,
                withoutCollections = true,
            )
        assertEquals(2, told.catalogVersion)
        assertEquals(
            kaiju.sources,
            told
                .channel("kaiju")
                .starter.rules.sources,
            "no collection yet",
        )

        val kaijuId = idOf(0xC1)
        val synced =
            libraryOf(fills(catalog = v2), collections = listOf(collection(kaijuId, movies = emptySet())))
        val names = CollectionNames(mapOf(kaijuId to "Kaiju"))
        val later = planOf(told, synced, v2, nowMs = 10_000L, names = names)
        assertEquals(
            kaiju.sources + Source.Collection(kaijuId),
            later
                .channel("kaiju")
                .starter.rules.sources,
        )
    }

    @Test
    fun aGiveUpCatalogBumpKeepsTheCollectionSourcesTheNamesNoLongerGive() {
        val kaiju = recipeOf("kaiju", 320, hints = listOf("Kaiju"))
        val v1 = TestCatalog(base.recipes + kaiju)
        val v2 = TestCatalog(base.recipes + kaiju, version = 2)
        val kaijuId = idOf(0xC1)
        val synced = libraryOf(fills(catalog = v1), collections = listOf(collection(kaijuId, movies = emptySet())))
        val names = CollectionNames(mapOf(kaijuId to "Kaiju"))
        val first = firstLineup(v1, extra = mapOf("kaiju" to QUALIFYING_ITEMS))
        val resolved = planOf(first, synced, v1, nowMs = 8_000L, names = names)
        assertEquals(
            kaiju.sources + Source.Collection(kaijuId),
            resolved
                .channel("kaiju")
                .starter.rules.sources,
        )

        // The catalog bumps after the passes gave up, and the stored names have shrunk meanwhile.
        val unsynced = libraryOf(fills(catalog = v2), collectionsSynced = false)
        val told =
            LineupPlanner.plan(
                resolved,
                SERVER,
                USER,
                0,
                unsynced,
                NO_NAMES,
                9_000L,
                nextDayStart(9_000L),
                v2,
                withoutCollections = true,
            )
        assertEquals(2, told.catalogVersion)
        assertEquals(
            kaiju.sources + Source.Collection(kaijuId),
            told
                .channel("kaiju")
                .starter.rules.sources,
            "the collection it had resolved stays",
        )

        // The first refresh that holds the collections resolves from the names alone, as before.
        val later = planOf(told, libraryOf(fills(catalog = v2)), v2, nowMs = 10_000L, names = NO_NAMES)
        assertEquals(
            kaiju.sources,
            later
                .channel("kaiju")
                .starter.rules.sources,
        )
    }

    @Test
    fun newLeftoversRecipeTurnsOnWhenItsNumberIsFreeAndThereIsRoom() {
        val lineup = firstLineup().withChannel("alpha") { it.copy(numberOverride = 150) }
        val extra =
            listOf(
                LeftoversRecipe("more-odds", "More Odds", "Synthetic.", 198, null),
                LeftoversRecipe("taken-odds", "Taken Odds", "Synthetic.", 150, null),
            )
        val v2 = TestCatalog(base.recipes, version = 2, leftovers = TEST_LEFTOVERS + extra)
        val next = planOf(lineup, libraryOf(fills()), v2, nowMs = 9_000L)
        val more = next.channel("more-odds")
        assertEquals(ChannelState.On, more.state)
        assertEquals(198, more.number)
        assertEquals(ChannelSource.Leftovers("more-odds", null), more.source)
        assertEquals(9_000L, more.onSinceMs)
        val taken = next.channel("taken-odds")
        assertEquals(ChannelState.Shelf, taken.state, "its number is taken, so it waits for the user")
        assertNull(taken.number)
    }

    // The seat rule (#785): a leftovers channel is always on, so a new one with a number is on at a full lineup too (it
    // used to wait on the shelf at the cap), and the planner's picks are not touched.
    @Test
    fun newLeftoversRecipeWithANumberIsOnAtACapToo() {
        val keys = List(48) { "r" + it.toString().padStart(2, '0') }
        val catalog = TestCatalog(keys.mapIndexed { i, k -> recipeOf(k, 200 + i) })
        val fill = keys.associateWith { QUALIFYING_ITEMS }
        val lineup = planOf(null, libraryOf(fill), catalog)
        assertEquals(FREE_ON, lineup.channels.count { it.state == ChannelState.On })
        val more = LeftoversRecipe("more-odds", "More Odds", "Synthetic.", 198, null)
        val v2 = TestCatalog(catalog.recipes, version = 2, leftovers = TEST_LEFTOVERS + more)
        val next = planOf(lineup, libraryOf(fill), v2)
        assertEquals(ChannelState.On, next.channel("more-odds").state)
        assertEquals(198, next.channel("more-odds").number)
        assertEquals(FREE_ON + 1, next.channels.count { it.state == ChannelState.On })
    }

    // #582: LineupDays compares leftovers channels by identity, so a quiet plan must not copy them.
    @Test
    fun aQuietPlanKeepsTheSameLeftoversInstance() {
        val lineup = firstLineup()
        val next = planOf(lineup, libraryOf(fills()), base)
        assertSame(lineup.channel("kids-odds"), next.channel("kids-odds"))
        assertSame(lineup.channel("odds"), next.channel("odds"))
    }

    @Test
    fun newerCatalogUpdatesALeftoversCeiling() {
        val lineup = firstLineup()
        val stricter = TEST_LEFTOVERS.map { if (it.key == "kids-odds") it.copy(maxRating = "G") else it }
        val v2 = TestCatalog(base.recipes, version = 2, leftovers = stricter)
        val next = planOf(lineup, libraryOf(fills()), v2)
        val kids = next.channel("kids-odds")
        assertEquals(ChannelSource.Leftovers("kids-odds", "G"), kids.source)
        assertEquals(lineup.channel("kids-odds").copy(source = kids.source), kids, "only the ceiling changes")
        assertEquals(lineup.channel("odds"), next.channel("odds"))
    }

    // #1004: a rename is a newer catalog; an installed, unedited starter takes the new name and tagline source, and a
    // name the viewer gave a channel stays theirs. The keys, numbers and states do not move.
    @Test
    fun aNewerCatalogRenamesUneditedStartersAndKeepsTheViewersOwnName() {
        val lineup = firstLineup()
        val alpha = LineupIds.starter("alpha")
        val mine = lineup.channels.map { if (it.id == alpha) it.copy(nameOverride = "My Alpha") else it }
        val renamed =
            base.recipes.map { if (it.key == "alpha" || it.key == "bravo") it.copy(name = "New ${it.key}") else it }
        val v2 = TestCatalog(renamed, version = 2)
        val next = planOf(lineup.copy(channels = mine), libraryOf(fills()), v2)

        fun nameOf(key: String) = (next.channel(key).source as ChannelSource.Starter).rules.name
        assertEquals("New bravo", nameOf("bravo"))
        assertEquals("New alpha", nameOf("alpha"))
        assertEquals("My Alpha", next.channel("alpha").nameOverride, "the viewer's own name is kept")
        assertNull(next.channel("bravo").nameOverride)
        assertEquals(lineup.channels.map { it.id to it.number }, next.channels.map { it.id to it.number })
        assertEquals(lineup.channels.map { it.state }, next.channels.map { it.state })
    }

    @Test
    fun aGrownUpRecipeWhoseWholePoolIsChildrensRatedRanksAsEmpty() {
        val four = TestCatalog(five.take(4).map { (k, n) -> recipeOf(k, n) } + recipeOf("tots", 10))
        val tvY =
            libraryOf(fills(catalog = four)).let { lib ->
                lib.copy(items = lib.items.map { if ("Kids" in it.genres) it else kidRated(it) })
            }
        // Only "tots" qualifies; with G ratings the grown-up recipes fill too.
        assertEquals(setOf("tots", "kids-odds", "odds"), planOf(null, tvY, four).onKeys())
        val rated = planOf(null, libraryOf(fills(catalog = four)), four)
        assertTrue(rated.onKeys().containsAll(four.recipes.map { it.key }))
    }

    // kid-hold-6: a TV-Y rating alone is family; a kids tag next to it makes the item kids tier.
    private fun kidRated(item: RuleItem): RuleItem = item.copy(officialRating = "TV-Y", tags = item.tags + "kids")

    private fun rankedFor(snapshot: RuleSnapshot): List<String> {
        val planning = Planning(SERVER, 0, snapshot, NO_NAMES, base, 1_000L, nextDayStart(1_000L))
        val candidates = base.recipes.map { it to planning.resolve(it) }
        return planning.ranked(candidates).map { it.key }
    }

    @Test
    fun rankedLeavesOutAGrownUpRecipeWhoseWholePoolIsChildrensRatedAndKeepsItWhenRatedG() {
        val rated = libraryOf(fills())
        val tvY =
            rated.copy(items = rated.items.map { if ("Kids" in it.genres) it else kidRated(it) })
        assertEquals(listOf("tots"), rankedFor(tvY))
        assertTrue(rankedFor(rated).containsAll(five.map { it.first }))
    }
}
