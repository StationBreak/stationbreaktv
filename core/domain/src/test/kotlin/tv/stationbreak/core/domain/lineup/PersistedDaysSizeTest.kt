// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.rules.Source
import java.lang.management.ManagementFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/**
 * How big the file of a realistic day is, and what reading it costs beside building the day: about 52 channels over
 * 20,000 items (as `DayBuildEquivalenceTest`'s timing harness). It prints its numbers and asserts only generous bounds:
 * the file stays well under the store's cap, and reading it allocates less than working the pools out does (the
 * device's cold build also reads the library snapshot, which allocates far more and is not counted here).
 */
class PersistedDaysSizeTest {
    private val lineupDays = LineupDays(TestCatalog, fillersOn = { true })
    private val genres = listOf("Comedy", "Crime", "Western", "Horror", "Science Fiction", "Animation", "Kids", "Drama")
    private val ratings = listOf("G", "PG", "PG-13", "R", "TV-MA", null, "")

    private fun library(count: Int): List<RuleItem> =
        (1..count).map { n ->
            movie(
                n,
                genres[n % genres.size],
                genres[(n / 7) % genres.size],
                rating = ratings[(n / 3) % ratings.size],
                runtimeMs = RUNTIMES[n % RUNTIMES.size],
            )
        }

    private fun custom(n: Int) =
        channel(
            "custom-$n",
            400 + n,
            ChannelState.On,
            ChannelSource.Custom(rules("Custom $n", Source.Genre(genres[n % genres.size]))),
        )

    private fun lineupWith(customs: Int) =
        lineupOf(
            starter("toons", 10, ChannelState.On, rules("Toons", Source.Genre("Animation"), maxRating = "G")),
            starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))),
            starter("whodunit", 210, ChannelState.On, rules("Whodunit", Source.Genre("Crime"))),
            starter("westerns", 220, ChannelState.On, rules("Westerns", Source.Genre("Western"))),
            starter("frights", 310, ChannelState.On, rules("Frights", Source.Genre("Horror"))),
            starter("rockets", 320, ChannelState.On, rules("Rockets", Source.Genre("Science Fiction"))),
            *(0 until customs).map(::custom).toTypedArray(),
            leftovers("kids-odds-and-ends", 99, "PG"),
            leftovers("odds-and-ends", 199, null),
        )

    private val lineup = lineupWith(CUSTOMS)

    // The seat rule (ADR-0023 addendum) lets the viewer's channels sit on top of the planner's 48, so a lineup of
    // 60, 75 or every starter on (about 100) is normal. The file of those days must still stay well under the
    // store's cap; the sizes are printed so the addendum can quote them.
    @Test
    fun theFileOfALargerLineupStaysUnderTheCap() {
        val items = library(ITEMS)
        for (target in LARGER_LINEUPS) {
            val larger = lineupWith(target - BASE_CHANNELS)
            val scheduled = lineupDays.scheduled(larger, NOON.toEpochMilliseconds(), null)
            assertTrue(scheduled.size >= target - 2, "about $target channels: ${scheduled.size}")
            val snapshots =
                scheduled.map { it.cutoffMs }.distinct().associateWith {
                    RuleSnapshot(it, setOf(LIBRARY_ID), items, emptyMap(), emptyMap(), collectionsSynced = true)
                }
            val built = lineupDays.days(larger, scheduled, snapshots)
            val store = MemoryDayStore()
            val persisted = PersistedDays(store, "1:1")
            val key =
                persisted.keyOf(
                    ACCOUNT,
                    LIBRARIES,
                    1,
                    larger.utcOffsetMinutes,
                    lineupDays.inputsOf(larger, null),
                    TestCatalog.version,
                    scheduled,
                )
            runBlocking { persisted.save(ACCOUNT, key, built) }
            val fileBytes = store.only().second.size
            println("PersistedDaysSize larger channels=${scheduled.size} items=$ITEMS fileKb=${fileBytes / KB}")
            assertTrue(fileBytes < CAP_BYTES / 2, "the file of $target channels is $fileBytes bytes")
        }
    }

    private fun allocated(): Long {
        val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        return threads.currentThreadAllocatedBytes
    }

    // The fastest of a few runs, and the least it allocated.
    private fun best(run: () -> Unit): Pair<Long, Long> {
        var ms = Long.MAX_VALUE
        var bytes = Long.MAX_VALUE
        repeat(RUNS) {
            val before = allocated()
            val mark = TimeSource.Monotonic.markNow()
            run()
            ms = minOf(ms, mark.elapsedNow().inWholeMilliseconds)
            bytes = minOf(bytes, allocated() - before)
        }
        return ms to bytes
    }

    @Test
    fun theFileOfAFiftyChannelDayIsSmallAndCheapToRead() {
        val items = library(ITEMS)
        val scheduled = lineupDays.scheduled(lineup, NOON.toEpochMilliseconds(), null)
        assertTrue(scheduled.size >= FIFTY, "about 52 channels: ${scheduled.size}")
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), items, emptyMap(), emptyMap(), collectionsSynced = true)
            }
        // Warm the JIT on both paths, then measure one of each.
        repeat(2) { lineupDays.days(lineup, scheduled, snapshots) }
        val store = MemoryDayStore()
        val persisted = PersistedDays(store, "1:1")
        val inputs = lineupDays.inputsOf(lineup, null)
        val offset = lineup.utcOffsetMinutes
        val key = persisted.keyOf(ACCOUNT, LIBRARIES, 1, offset, inputs, TestCatalog.version, scheduled)
        val built = lineupDays.days(lineup, scheduled, snapshots)
        runBlocking { persisted.save(ACCOUNT, key, built) }
        repeat(2) { runBlocking { persisted.load(ACCOUNT, key, scheduled, lineupDays::restore) } }

        val (buildMs, buildBytes) = best { lineupDays.days(lineup, scheduled, snapshots) }
        val (readMs, readBytes) = best { runBlocking { persisted.load(ACCOUNT, key, scheduled, lineupDays::restore) } }
        val read = runBlocking { persisted.load(ACCOUNT, key, scheduled, lineupDays::restore) }
        val (encodeMs, encodeBytes) = best { DaySnapshotCodec.encode(key, built.sortedBy { it.channel.id.value }) }

        val fileBytes = store.only().second.size
        val poolEntries = built.sumOf { it.pool.size }
        val distinct = built.flatMapTo(HashSet()) { it.pool }.size
        println(
            "PersistedDaysSize channels=${scheduled.size} items=$ITEMS poolEntries=$poolEntries " +
                "distinctItems=$distinct " +
                "fileKb=${fileBytes / KB} buildMs=$buildMs buildAllocKb=${buildBytes / KB} readMs=$readMs " +
                "readAllocKb=${readBytes / KB} encodeMs=$encodeMs encodeAllocKb=${encodeBytes / KB}",
        )
        assertEquals(describe(built), describe(checkNotNull(read)))
        assertTrue(fileBytes < CAP_BYTES, "the file is $fileBytes bytes")
        assertTrue(readBytes < buildBytes, "reading allocated $readBytes bytes, building $buildBytes")
    }

    // Programmed starters (spec 23) over films and series: the days carry weights and windowed series, and the file
    // still stays well under the cap.
    @Test
    fun theFileOfACuratedFiftyChannelDayStaysUnderTheCap() {
        val episodes =
            (0 until SERIES).flatMap { s ->
                val series = id(SERIES_IDS + s * (EPISODES + 1))
                (1..EPISODES).map { e ->
                    RuleItem(
                        ScheduleItem(
                            id(SERIES_IDS + s * (EPISODES + 1) + e),
                            ScheduleItemKind.Episode,
                            1_800_000L,
                            ADDED_MS,
                            null,
                            null,
                            2001,
                            series,
                            1,
                            e,
                        ),
                        LIBRARY_ID,
                        null,
                        "TV-14",
                        listOf(genres[s % genres.size]),
                        emptyList(),
                    )
                }
            }
        val items = (library(ITEMS / 2) + episodes).sortedBy { it.item.id.value }
        val curated =
            lineup.copy(
                channels =
                    lineup.channels.map {
                        val source = it.source
                        if (source is ChannelSource.Starter) {
                            val rules = source.rules
                            val sources = rules.sources.toTypedArray()
                            it.copy(source = source.copy(rules = programmed(rules.name.orEmpty(), *sources)))
                        } else {
                            it
                        }
                    },
            )
        val scheduled = lineupDays.scheduled(curated, NOON.toEpochMilliseconds(), null)
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), items, emptyMap(), emptyMap(), collectionsSynced = true)
            }
        val store = MemoryDayStore()
        val persisted = PersistedDays(store, "1:1")
        val inputs = lineupDays.inputsOf(curated, null)
        val offset = curated.utcOffsetMinutes
        val key = persisted.keyOf(ACCOUNT, LIBRARIES, 1, offset, inputs, TestCatalog.version, scheduled)
        val built = lineupDays.days(curated, scheduled, snapshots)
        assertTrue(runBlocking { persisted.save(ACCOUNT, key, built) })
        val read = runBlocking { persisted.load(ACCOUNT, key, scheduled, lineupDays::restore) }

        val fileBytes = store.only().second.size
        println("PersistedDaysSize curated channels=${scheduled.size} items=${items.size} fileKb=${fileBytes / KB}")
        assertTrue(built.any { !it.weights.isEmpty }, "a day has weights")
        assertEquals(describe(built), describe(checkNotNull(read)))
        assertTrue(fileBytes < CAP_BYTES, "the file is $fileBytes bytes")
    }

    private companion object {
        const val SERIES = 400
        const val EPISODES = 25
        const val SERIES_IDS = 100_000
        const val ITEMS = 20_000
        const val CUSTOMS = 42
        const val FIFTY = 48 // at least the planner's picks; the day has 52

        // The six starters and two leftovers channels every lineup here has, besides its custom channels.
        const val BASE_CHANNELS = 8
        val LARGER_LINEUPS = intArrayOf(60, 75, 100)
        const val KB = 1024
        const val RUNS = 5
        const val CAP_BYTES = 16 * 1024 * 1024
        val RUNTIMES = longArrayOf(5_400_000L, 7_200_000L, 3_600_000L, 1_800_000L, 10_800_000L, 60_000L, 9_000_000L)
    }
}
