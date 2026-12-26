// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // Test data: the sizes and runtimes are the libraries'.

package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

/**
 * #790, the day build on stress libraries: 10,000 invented titles in shapes far from one household's (every title in
 * one genre, none with a genre or tag, all with the same facts, runtimes of one minute and fifteen hours).
 * The day build finishes within a bound and the day file it would write stays under what `FileDayStore` reads back. The
 * audit's stress libraries (`core:engine`, `StressLibrariesTest`) cover the planner on the same shapes, and more
 * (one series of thousands of episodes, big collections, 25,000 titles); the Fire TV timings are a device run.
 */
class DayBuildStressTest {
    private val days = LineupDays(TestCatalog, fillersOn = { true })
    private val persisted = PersistedDays(MemoryDayStore(), "app-1", {}, PersistedDays.HOLDS)
    private val atMs = NOON.toEpochMilliseconds()
    private val genres = listOf("Comedy", "Crime", "Drama", "Animation", "Horror", "Science Fiction")
    private val ratings = listOf("G", "PG", "PG-13", "R", "TV-MA")

    private fun lineup(): Lineup {
        fun custom(
            n: Int,
            source: Source,
        ) = channel(
            "custom-$n",
            400 + n,
            ChannelState.On,
            ChannelSource.Custom(rules("Custom $n", source, timing = timing())),
        )
        return lineupOf(
            starter("toons", 10, ChannelState.On, rules("Toons", Source.Genre("Animation"), maxRating = "G")),
            starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))),
            starter("whodunit", 210, ChannelState.On, rules("Whodunit", Source.Genre("Crime"))),
            starter("frights", 310, ChannelState.Shelf, rules("Frights", Source.Genre("Horror"))),
            custom(1, Source.Genre("Drama")),
            custom(2, Source.Tag("late")),
            custom(3, Source.Genre("Comedy")),
            leftovers("kids-odds-and-ends", 99, "PG"),
            leftovers("odds-and-ends", 199, null),
        )
    }

    private fun minutes(n: Int) = 60_000L * n

    // Nothing a recipe matches on but a rating and a runtime.
    private fun bare(n: Int) = movie(n, rating = ratings[n % ratings.size], runtimeMs = minutes(30 + n % 120))

    private fun broad(n: Int) =
        movie(
            n,
            genres[n % genres.size],
            genres[(n / 7) % genres.size],
            rating = ratings[n % ratings.size],
            tags = if (n % 11 == 0) listOf("late") else emptyList(),
            runtimeMs = minutes(60 + n % 90),
        )

    private val shapes: Map<String, List<RuleItem>> =
        mapOf(
            "broad" to (1..SIZE).map(::broad),
            "one-genre" to (1..SIZE).map { movie(it, "Comedy", rating = ratings[it % ratings.size]) },
            "no-facts" to (1..SIZE).map(::bare),
            "near-identical" to (1..SIZE).map { movie(it, "Drama", rating = "PG-13", runtimeMs = 6_000_000L) },
            "extreme-runtimes" to
                (1..SIZE).map { movie(it, genres[it % genres.size], runtimeMs = minutes(if (it % 2 == 0) 1 else 900)) },
        )

    @Test
    fun theDayBuildGetsThroughEveryShapeAndTheDayFileStaysUnderTheLimit() {
        val lineup = lineup()
        val scheduled = days.scheduled(lineup, atMs, null)
        val key = persisted.keyOf(ACCOUNT, LIBRARIES, 1L, 0, days.inputsOf(lineup, null), 1, scheduled)
        for ((shape, items) in shapes) {
            val snapshots =
                scheduled.map { it.cutoffMs }.distinct().associateWith { cutoff ->
                    RuleSnapshot(cutoff, setOf(LIBRARY_ID), items, emptyMap(), emptyMap(), collectionsSynced = true)
                }
            val (built, took) = measureTimedValue { days.days(lineup, scheduled, snapshots) }
            assertTrue(took < BOUND, "$shape: the day build took $took, over $BOUND")
            assertTrue(built.any { it.pool.isNotEmpty() }, "$shape: no channel has a pool")
            val file = DaySnapshotCodec.encode(key, built.sortedBy { it.channel.id.value })
            assertTrue(file.size < FILE_DAY_MAX_BYTES, "$shape: the day file is ${file.size} bytes")
        }
    }

    private companion object {
        const val SIZE = 10_000

        // The slowest local run is a few seconds; the bound is generous so a slow CI runner does not flake it.
        val BOUND = 60.seconds

        /** `FileDayStore.MAX_BYTES` (`data:settings`, which this module cannot see): a bigger file reads as lost. */
        const val FILE_DAY_MAX_BYTES = 16 * 1024 * 1024
    }
}
