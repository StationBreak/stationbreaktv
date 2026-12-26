// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleCollection
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.RatingLadder
import tv.stationbreak.core.rules.Source
import tv.stationbreak.core.testing.SeededGen
import tv.stationbreak.core.testing.forAllCases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The evaluator against [NaivePool], the reference written from the doc, on 1,000 seeded random inputs. */
class PoolPropertyTest {
    private val names = listOf("Comedy", "comedy", "COMEDY", "Drama", "drama", "Sci-Fi", "Sci-Fi ", "İstanbul")
    private val studioNames = listOf("Acme", "acme", "ACME", "Beta", "beta", "Gamma")
    private val ratings =
        listOf(null, "", " ", "NR", "Unrated", "G", "PG", "pg", "PG-13", "R", "TV-Y7", "TV-MA", "junk", "NC-17")
    private val ceilings = RatingLadder.names.toList().sorted()
    private val libs = listOf(LIB, idOf(0xB0))
    private val seasons = List(3) { idOf(0x200 + it) }

    private fun <T> SeededGen.maybe(
        percent: Int,
        value: T,
    ): T? = if (chance(percent)) value else null

    private fun SeededGen.someNames(): List<String> = List(nextInt(0..3)) { pick(names) }

    private fun SeededGen.someStudios(): List<String> = List(nextInt(0..2)) { pick(studioNames) }

    @Test
    fun theEvaluatorEqualsTheNaiveReference() {
        var unresolvedExclusionCases = 0
        var failClosedNameCases = 0
        var studioFailClosedMatters = 0
        forAllCases("pool", 0x504F4F4CL.toULong(), 1000) { gen ->
            val snap = snapshotOf(gen)
            val rules = rulesOf(gen)
            val pool = PoolEvaluator.evaluate(rules, snap)
            val naive = NaivePool.evaluate(rules, snap)
            assertEquals(naive.items, pool.items, "items")
            assertEquals(naive.matchedBySource, pool.counts.matchedBySource, "matchedBySource")
            assertEquals(naive.excluded, pool.counts.excluded, "excluded")
            assertEquals(naive.blockedByCeiling, pool.counts.blockedByCeiling, "blockedByCeiling")
            assertEquals(naive.episodesWithUnknownSeries, pool.counts.episodesWithUnknownSeries, "unknown series")
            assertEquals(naive.unresolvedSources, pool.counts.unresolvedSources, "unresolvedSources")
            assertEquals(naive.unresolvedExclusions, pool.counts.unresolvedExclusions, "unresolvedExclusions")
            if (naive.unresolvedExclusions.isNotEmpty()) unresolvedExclusionCases++
            if (failClosedNames(rules, snap)) failClosedNameCases++
            // Version 9 must change the pool in some cases, or the studio rule is not being compared at all.
            val atEight = PoolEvaluator.evaluate(rules.copy(formatVersion = 8), snap).items
            if (rules.formatVersion >= 9 && pool.items != atEight) studioFailClosedMatters++
            assertEquals(snap.collectionsSynced, pool.counts.collectionsSynced, "collectionsSynced")
        }
        // The generators must reach the fail-closed paths, or the comparison above proves nothing about them.
        assertTrue(unresolvedExclusionCases > 50, "cases with an unresolved exclusion: $unresolvedExclusionCases")
        assertTrue(failClosedNameCases > 50, "cases with a missing series under a name exclusion: $failClosedNameCases")
        assertTrue(studioFailClosedMatters > 15, "cases where format 9 changes the pool: $studioFailClosedMatters")
    }

    private fun failClosedNames(
        rules: ChannelRules,
        snap: RuleSnapshot,
    ): Boolean {
        val byName = rules.effectiveExclusions.any { it is Source.Genre || it is Source.Tag }
        val ghost =
            snap.items.any {
                val id = it.item.seriesId
                it.item.kind == ScheduleItemKind.Episode && id != null && id !in snap.series
            }
        return byName && ghost
    }

    private fun snapshotOf(gen: SeededGen): RuleSnapshot {
        val seriesIds = List(gen.nextInt(1..4)) { idOf(0x100 + it) }
        val series =
            seriesIds.map {
                RuleSeries(it, gen.pick(ratings), gen.someNames(), gen.someNames(), gen.someStudios())
            }
        // One series is sometimes missing from the map though episodes point to it.
        val held = if (gen.chance(50)) series.drop(1) else series
        val items = List(gen.nextInt(0..40)) { itemOf(gen, idOf(0x1000 + it), seriesIds) }
        val itemIds = items.map { it.item.id }
        val collections = List(gen.nextInt(0..3)) { collectionOf(gen, idOf(0x300 + it), itemIds, seriesIds) }
        return RuleSnapshot(
            cutoffMs = 0L,
            libraries = if (gen.chance(80)) libs.toSet() else setOf(LIB),
            items = items,
            series = held.associateBy { it.id },
            collections = collections.associateBy { it.id },
            collectionsSynced = gen.chance(50),
        )
    }

    private fun itemOf(
        gen: SeededGen,
        id: CanonicalId,
        seriesIds: List<CanonicalId>,
    ): RuleItem {
        val library = gen.pick(libs)
        val rating = gen.pick(ratings)
        val genres = gen.someNames()
        val tags = gen.someNames()
        val year = if (gen.chance(25)) null else gen.nextInt(1985..2005)
        return if (gen.chance(50)) {
            movie(id, library, rating, genres, tags, year, gen.maybe(20, 1_000L), gen.someStudios())
        } else {
            val series = if (gen.chance(10)) null else gen.pick(seriesIds)
            val season = gen.maybe(60, gen.pick(seasons))
            episode(id, series, season, library, rating, genres, tags, year, gen.maybe(20, 1_000L), gen.someStudios())
        }
    }

    private fun collectionOf(
        gen: SeededGen,
        id: CanonicalId,
        itemIds: List<CanonicalId>,
        seriesIds: List<CanonicalId>,
    ): RuleCollection {
        // Members are drawn from the same IDs whatever their kind, so a movie ID may sit under "episodes".
        fun members(from: List<CanonicalId>): Set<CanonicalId> =
            if (from.isEmpty()) emptySet() else List(gen.nextInt(0..4)) { gen.pick(from) }.toSet()
        return RuleCollection(id, members(itemIds), members(itemIds), members(seriesIds), members(seasons))
    }

    private fun rulesOf(gen: SeededGen): ChannelRules {
        val seriesIds = List(5) { idOf(0x100 + it) }
        val collectionIds = List(4) { idOf(0x300 + it) }

        fun source(): Source =
            when (gen.nextInt(7)) {
                0 -> {
                    Source.Library(gen.pick(libs + idOf(0xC0)))
                }

                1 -> {
                    Source.Series(gen.pick(seriesIds))
                }

                2 -> {
                    Source.Collection(gen.pick(collectionIds))
                }

                3 -> {
                    Source.Genre(gen.pick(names))
                }

                4 -> {
                    Source.Tag(gen.pick(names))
                }

                5 -> {
                    Source.Studio(gen.pick(studioNames))
                }

                else -> {
                    val from = gen.nextInt(1985..2005)
                    Source.YearRange(from, from + gen.nextInt(0..10))
                }
            }
        val sources = List(gen.nextInt(1..4)) { source() }
        // A studio exclusion is added often, so that version 9's fail-closed rule is reached by many cases.
        val studioExclusion = if (gen.chance(70)) listOf(Source.Studio(gen.pick(studioNames))) else emptyList()
        val exclusions = List(gen.nextInt(0..3)) { source() } + studioExclusion
        val ceiling = if (gen.chance(60)) gen.pick(ceilings) else null
        val version = gen.pick(listOf(3, 4, 8, 9, 9, 9))
        return rules(
            sources,
            exclusions.ifEmpty { if (gen.chance(50)) null else exclusions },
            ceiling,
            formatVersion = version,
        )
    }
}
