// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.TitleWeights
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The days file (spec 23, #757, #1289): a curated day's weights, its home set and its keeps go to disk and come back.
 * Only a file of the current format is read; any other, format 7 and 8 included, is a miss.
 */
class DaySnapshotCodecTest {
    private val days = LineupDays(TestCatalog, fillersOn = { true })
    private val noon = NOON.toEpochMilliseconds()
    private val store = MemoryDayStore()
    private val events = mutableListOf<DaySnapshotEvent>()
    private val persisted = PersistedDays(store, "app-1", { events += it }, PersistedDays.HOLDS)
    private val lineup = CuratedLibrary.lineup()
    private val scheduled = days.scheduled(lineup, noon, null)
    private val key =
        persisted.keyOf(ACCOUNT, LIBRARIES, 1L, lineup.utcOffsetMinutes, days.inputsOf(lineup, null), 1, scheduled)

    private fun inKeyOrder(built: List<ChannelDay>) = built.sortedBy { it.channel.id.value }

    @Test
    fun weightsRoundTrip() {
        // Today, and the day after the boundary (another window of the capped series).
        for (atMs in listOf(noon, noon + CuratedLibrary.DAY_MS)) {
            val at = days.scheduled(lineup, atMs, null)
            val keyAt = persisted.keyOf(ACCOUNT, LIBRARIES, 1L, 0, days.inputsOf(lineup, null), 1, at)
            val built = inKeyOrder(days.curatedDays(lineup, atMs))
            assertTrue(built.any { !it.weights.isEmpty } && built.any { it.weights.isEmpty })

            val file = DaySnapshotCodec.encode(keyAt, built)
            val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read
            val body = DaySnapshotCodec.body(file, header, built.size)

            assertEquals(built.map { it.weights.entries }, body.map { it.weights.entries })
            assertEquals(built.map { it.pool }, body.map { it.pool })
        }
    }

    // A file the version-5 code wrote (checked in): its header has no curation digest and its body no titles or
    // weights. It misses as Format, before its key or body is read.
    @Test
    fun aRealVersionFiveFileMissesWithFormat() {
        val file = checkNotNull(javaClass.getResourceAsStream("/days/days-v5.bin")).readBytes()
        val text = file.decodeToString()
        assertTrue(text.startsWith("{\"format\":5,"))
        assertTrue("\"curation\"" !in text && "\"titles\"" !in text && "\"weights\"" !in text)
        val old =
            lineupOf(
                starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))),
                leftovers("odds-and-ends", 199, null),
            )
        val at = days.scheduled(old, noon, null)
        val keyAt = persisted.keyOf(ACCOUNT, LIBRARIES, 1L, 0, days.inputsOf(old, null), 1, at)
        store.files[ACCOUNT to PersistedDays.nameOf(keyAt)] = file

        assertNull(runBlocking { persisted.load(ACCOUNT, keyAt, at, days::restore) })
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Format), events.last())
    }

    @Test
    fun aWeightOutsideItsRangeOrForATitleTwiceIsAFault() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        val text = DaySnapshotCodec.encode(key, built).decodeToString()
        val at = text.indexOf("\"weights\":[[")
        assertTrue(at > 0, "the weights are written as [title row, weight] pairs")
        val pair = text.substring(at + "\"weights\":[".length, text.indexOf(']', at) + 1)
        val (row, _) = pair.removeSurrounding("[", "]").split(',')

        for (bad in listOf("[$row,4]", "[$row,0]", "[-1,2]", "[$row,2],[$row,3]")) {
            val broken = text.replaceFirst("\"weights\":[$pair", "\"weights\":[$bad")
            // The checksum is put right, so only the body's own checks can refuse it.
            val file = withChecksum(broken)
            val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read
            assertFailsWith<Exception>(bad) { DaySnapshotCodec.body(file, header, built.size) }
        }
    }

    // A weight for a title the day does not air (the comedy channel's first title, written on the western channel's
    // day) is refused, as a film map entry outside the day's pool is.
    @Test
    fun aWeightForATitleTheDayDoesNotAirIsAFault() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        val text = DaySnapshotCodec.encode(key, built).decodeToString()
        val first = text.indexOf("\"weights\":[[")
        val second = text.indexOf("\"weights\":[[", first + 1)
        assertTrue(first > 0 && second > first, "two days have weights")
        val laughsRow = text.substring(first + "\"weights\":[[".length).substringBefore(',')
        val westernsPair = text.substring(second + "\"weights\":[".length).substringBefore(']') + "]"
        val broken = text.substring(0, second) + text.substring(second).replaceFirst(westernsPair, "[$laughsRow,2]")
        val file = withChecksum(broken)
        val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read

        assertFailsWith<Exception> { DaySnapshotCodec.body(file, header, built.size) }
        // The control: the file as written reads.
        val good = withChecksum(text)
        DaySnapshotCodec.body(good, DaySnapshotCodec.header(good) as DaySnapshotCodec.Header.Read, built.size)
    }

    @Test
    fun aVersionFiveFileMissesWithFormat() {
        assertEquals(10, DaySnapshotCodec.VERSION)
        val built = days.curatedDays(lineup, noon)
        assertTrue(runBlocking { persisted.save(ACCOUNT, key, built) })
        val (where, bytes) = store.only()
        val text = bytes.decodeToString()
        val older = text.replaceFirst("\"format\":${DaySnapshotCodec.VERSION}", "\"format\":5")
        store.files[where] = older.encodeToByteArray()

        assertNull(runBlocking { persisted.load(ACCOUNT, key, scheduled, days::restore) })
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Format), events.last())
        store.files[where] = bytes
        assertNotNull(runBlocking { persisted.load(ACCOUNT, key, scheduled, days::restore) })
    }

    @Test
    fun homeSetsRoundTripAndAnEmptySetIsNotAnUnknownOne() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        assertTrue(built.any { it.homed?.isNotEmpty() == true } && built.any { it.homed == emptySet<Any>() })

        val file = DaySnapshotCodec.encode(key, built)
        val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read
        val body = DaySnapshotCodec.body(file, header, built.size)

        assertEquals(built.map { it.homed }, body.map { it.homed })
    }

    @Test
    fun aDayWithNoKnownHomesIsWrittenWithoutThemAndReadsBackUnknown() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        val unknown = built.map { it.unbuiltCopy() }

        val file = DaySnapshotCodec.encode(key, unknown)
        val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read
        val body = DaySnapshotCodec.body(file, header, built.size)

        assertTrue("\"homes\"" !in file.decodeToString())
        assertTrue(body.all { it.homed == null })
    }

    // #1444: the new empty reason is written by name in the same format; a name this build does not know (a file a
    // later build wrote) is a miss that rebuilds, not a crash.
    @Test
    fun theNewEmptyReasonRoundTripsByName_andAnUnknownNameIsAnUnreadableMiss() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        val reason = HiddenReason.NoTitleSaysWhoItIsFor
        val marked = built.mapIndexed { i, day -> if (i == 0) day.withHidden(reason) else day }
        val file = DaySnapshotCodec.encode(key, marked)
        val text = file.decodeToString()
        assertTrue("\"NoTitleSaysWhoItIsFor\"" in text)
        val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read
        assertEquals(HiddenReason.NoTitleSaysWhoItIsFor, DaySnapshotCodec.body(file, header, built.size)[0].hidden)

        assertTrue(runBlocking { persisted.save(ACCOUNT, key, marked) })
        val (where, bytes) = store.only()
        val unknown = bytes.decodeToString().replaceFirst("NoTitleSaysWhoItIsFor", "ANameFromALaterBuild")
        store.files[where] = withChecksum(unknown)
        assertNull(runBlocking { persisted.load(ACCOUNT, key, scheduled, days::restore) })
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Unreadable), events.last())
    }

    private fun ChannelDay.withHidden(reason: HiddenReason): ChannelDay =
        days.restore(
            s = scheduled.first { it.channel.id == channel.id },
            pool = pool,
            films = films,
            hidden = reason,
            weights = weights,
            homed = homed,
            keeps = tv.stationbreak.core.model.schedule.TitleKeeps.NONE,
        )

    // The same day with its home set not known: what a day read from a file of format 7 is.
    private fun ChannelDay.unbuiltCopy(): ChannelDay =
        days.restore(
            s = scheduled.first { it.channel.id == channel.id },
            pool = pool,
            films = films,
            hidden = hidden,
            weights = weights,
            homed = null,
            keeps = tv.stationbreak.core.model.schedule.TitleKeeps.NONE,
        )

    @Test
    fun aHomeTwiceOrOfATitleTheDayDoesNotAirIsAFault() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        val text = DaySnapshotCodec.encode(key, built).decodeToString()
        val at = text.indexOf("\"homes\":[")
        assertTrue(at > 0, "the homes are written as title rows")
        val rows = text.substring(at + "\"homes\":[".length, text.indexOf(']', at))
        val first = rows.split(',').first()

        for (bad in listOf("$rows,$first", "-1", "99999")) {
            val broken = text.replaceFirst("\"homes\":[$rows]", "\"homes\":[$bad]")
            val file = withChecksum(broken)
            val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read
            assertFailsWith<Exception>(bad) { DaySnapshotCodec.body(file, header, built.size) }
        }
    }

    // A file the version-7 code wrote (checked in): its days have weights but no home sets and no keeps. It is not
    // read (a capped day of it would restore with no cap), whatever else of its key matches: a clean miss.
    @Test
    fun aRealVersionSevenFileIsAFormatMiss() {
        val file = DaysV7Fixture.bytes
        val text = file.decodeToString()
        assertTrue(text.startsWith("{\"format\":7,"))
        assertTrue("\"weights\"" in text && "\"homes\"" !in text)

        val keyOfFile = DaysV7Fixture.keyFor(key)
        store.files[ACCOUNT to PersistedDays.nameOf(keyOfFile)] = file
        val loaded = runBlocking { persisted.load(ACCOUNT, keyOfFile, scheduled, days::restore) }

        assertNull(loaded)
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Format), events.last())
    }

    // A file of an earlier format (9, with no build time; 8, with no keeps) is not read either: the same text with the
    // format number moved.
    @Test
    fun aVersionNineFileMissesWithFormat() {
        val built = days.curatedDays(lineup, noon)
        assertTrue(runBlocking { persisted.save(ACCOUNT, key, built) })
        val (where, bytes) = store.only()
        store.files[where] = bytes.decodeToString().replaceFirst("\"format\":10", "\"format\":9").encodeToByteArray()

        assertNull(runBlocking { persisted.load(ACCOUNT, key, scheduled, days::restore) })
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Format), events.last())
    }

    // The upgrade as it happens in the field: the old build's file, under another build's key, is a Format miss (its
    // header says so before its key is compared) and nothing of its body is read.
    @Test
    fun aFormatSevenFileOfAnotherAppBuildMissesAndIsNeverDecoded() {
        val file = checkNotNull(javaClass.getResourceAsStream("/days/days-v7.bin")).readBytes()
        val other = PersistedDays(store, "app-2", { events += it }, PersistedDays.HOLDS)
        val keyOther =
            other.keyOf(ACCOUNT, LIBRARIES, 1L, lineup.utcOffsetMinutes, days.inputsOf(lineup, null), 1, scheduled)
        store.files[ACCOUNT to PersistedDays.nameOf(keyOther)] = file

        assertNull(runBlocking { other.load(ACCOUNT, keyOther, scheduled, days::restore) })
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Format), events.last())
    }

    // #1214: the build time is kept with the days and is no part of what must match; only the days that were on air
    // when the file was built are given to a build of another generation.
    @Test
    fun theBuildTimeRoundTripsAndDecidesWhichDaysAnotherGenerationTakes() {
        val built = days.curatedDays(lineup, noon)
        val dayStart = scheduled.minOf { it.dayStartMs }
        val builtAt =
            persisted.keyOf(ACCOUNT, LIBRARIES, 1L, lineup.utcOffsetMinutes, key.inputs, 1, scheduled, builtAtMs = noon)
        assertTrue(runBlocking { persisted.save(ACCOUNT, builtAt, built) })

        assertEquals(noon, runBlocking { persisted.loadBuilt(ACCOUNT, key, scheduled, days::restore) }?.second)
        val later = key.copy(generation = 2L)
        assertNull(runBlocking { persisted.load(ACCOUNT, later, scheduled, days::restore) })
        assertEquals(scheduled.map { it.channel.id }.toSet(), onAirFor(later, noon).keys)
        assertTrue(onAirFor(later, dayStart - 1).isEmpty(), "nothing has started by then")
        assertTrue(onAirFor(later.copy(inputs = "other"), noon).isEmpty(), "another lineup takes nothing")

        // A file built before its day started gives nothing to another generation.
        assertTrue(runBlocking { persisted.save(ACCOUNT, builtAt.copy(builtAtMs = dayStart - 1), built) })
        assertTrue(onAirFor(later, noon).isEmpty())
    }

    // #1414: a day with nothing to air (a first build before the first sync) showed the viewer nothing, so another
    // generation does not take it over.
    @Test
    fun aBuildWithNothingToAirIsNotGivenToAnotherGeneration() {
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), emptyList(), emptyMap(), emptyMap(), collectionsSynced = true)
            }
        val empty = days.days(lineup, scheduled, snapshots)
        assertTrue(empty.all { it.pool.isEmpty() })
        val builtAt =
            persisted.keyOf(ACCOUNT, LIBRARIES, 1L, lineup.utcOffsetMinutes, key.inputs, 1, scheduled, builtAtMs = noon)
        assertTrue(runBlocking { persisted.save(ACCOUNT, builtAt, empty) })

        val later = key.copy(generation = 2L)
        assertTrue(onAirFor(later, noon).isEmpty())
    }

    private fun onAirFor(
        wanted: DayKey,
        nowMs: Long,
    ) = runBlocking { persisted.onAirOfAnyGeneration(ACCOUNT, wanted, scheduled, days::restore, nowMs) }

    @Test
    fun onlyTheCurrentFormatIsRead() {
        // VERSION - 1 while its body is a strict subset of the current one, VERSION once a change breaks that; format 9
        // broke it (a day of 8 has no keeps).
        assertEquals(DaySnapshotCodec.VERSION, DaySnapshotCodec.OLDEST_READ)
    }

    // A home set that names a title the windowed day does not air is cut to the titles it does, so the day saves and
    // reads back (a reader refuses a home the day does not air).
    @Test
    fun aHomeSetNamingATitleOutsideTheDayIsCutAndTheDayStillRoundTrips() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        val base = built.first { it.channel.id == CuratedLibrary.laughsId }
        val aired = base.pool.first().groupId
        val stranger = id(0x7777)
        assertTrue(base.pool.none { it.groupId == stranger })
        val widened =
            ChannelDay.of(
                channel = base.channel,
                name = base.name,
                settings = base.settings,
                n = base.n,
                pool = base.pool,
                films = base.films,
                hidden = base.hidden,
                ceilingRank = base.ceilingRank,
                keeps = tv.stationbreak.core.model.schedule.TitleKeeps.NONE,
                homed = setOf(aired, stranger),
                weights = base.weights,
            )

        assertEquals(setOf(aired), widened.homed)
        val all = built.map { if (it.channel.id == base.channel.id) widened else it }
        assertTrue(runBlocking { persisted.save(ACCOUNT, key, all) })
        val loaded = checkNotNull(runBlocking { persisted.load(ACCOUNT, key, scheduled, days::restore) })
        assertEquals(setOf(aired), loaded.first { it.channel.id == base.channel.id }.homed)
    }

    // The keeps of a day come back as written, one for a series the pool lacks too; a cap below 1, a row outside the
    // table (4294967297 is 2^32 + 1, not row 1) and a series twice are faults, even under a good checksum.
    @Test
    fun theKeepsRoundTripAndABadKeepIsAFault() {
        val built = inKeyOrder(days.curatedDays(lineup, noon))
        val base = built.first { d -> d.pool.any { it.seriesId != null } }
        val series = checkNotNull(base.pool.first { it.seriesId != null }.seriesId)
        // A series the day's pool does not air is kept too (a repaired tail pool can bring one back).
        val strange = id(0x7777)
        assertTrue(base.pool.none { it.seriesId == strange })
        // A cap far above any series, so the window keeps the whole pool and the day pool is as it was.
        val keeps =
            tv.stationbreak.core.model.schedule.TitleKeeps
                .of(mapOf(series to 1_000_000_000_000L, strange to 5L))
        val withKeeps =
            ChannelDay.of(
                base.channel,
                base.name,
                base.settings,
                base.n,
                base.pool,
                base.films,
                base.hidden,
                base.ceilingRank,
                keeps,
                base.homed,
                base.weights,
            )
        assertEquals(base.pool, withKeeps.pool)
        val all = built.map { if (it.channel.id == base.channel.id) withKeeps else it }
        assertTrue(runBlocking { persisted.save(ACCOUNT, key, all) })
        val loaded = checkNotNull(runBlocking { persisted.load(ACCOUNT, key, scheduled, days::restore) })
        assertEquals(keeps.entries, loaded.first { it.channel.id == base.channel.id }.keeps.entries)

        val text = store.only().second.decodeToString()
        val at = text.indexOf("\"keeps\":[[")
        assertTrue(at > 0, "the keeps are written as [title row, cap] pairs")
        val pair = text.substring(at + "\"keeps\":[".length, text.indexOf("]", at) + 1)
        val row = pair.substring(1).substringBefore(',')
        for (bad in listOf("[$row,0]", "[$row,1],[$row,2]", "[99999,5]", "[4294967297,5]")) {
            val file = withChecksum(text.replaceFirst("\"keeps\":[$pair", "\"keeps\":[$bad"))
            val header = DaySnapshotCodec.header(file) as DaySnapshotCodec.Header.Read
            assertFailsWith<Exception>(bad) { DaySnapshotCodec.body(file, header, built.size) }
        }
    }

    @Test
    fun aNewerFormatFileMissesWithFormatAndIsNeverDecoded() {
        val built = days.curatedDays(lineup, noon)
        assertTrue(runBlocking { persisted.save(ACCOUNT, key, built) })
        val (where, bytes) = store.only()
        val newer = bytes.decodeToString().replaceFirst("\"format\":10", "\"format\":11")
        store.files[where] = newer.encodeToByteArray()

        assertNull(runBlocking { persisted.load(ACCOUNT, key, scheduled, days::restore) })
        assertEquals(DaySnapshotEvent.Miss(DaySnapshotMiss.Format), events.last())
    }

    @Test
    fun theCurationVersionIsAHold() {
        assertTrue(tv.stationbreak.core.engine.lineup.curation.Curation.VERSION_NAME in PersistedDays.HOLDS)
        val restored =
            days.restore(
                s = scheduled.first(),
                pool = emptyList(),
                films = NO_FILMS,
                hidden = null,
                weights = TitleWeights.NONE,
                homed = null,
                keeps = tv.stationbreak.core.model.schedule.TitleKeeps.NONE,
            )
        assertEquals(TitleWeights.NONE, restored.weights)
    }

    // [text] with its header's CRC-32 worked out again over its key and body, as the codec does.
    private fun withChecksum(text: String): ByteArray {
        val newline = text.indexOf('\n')
        val header =
            kotlinx.serialization.json.Json
                .parseToJsonElement(text.substring(0, newline)) as kotlinx.serialization.json.JsonObject
        val keyText = header.getValue("key").toString()
        val crc =
            java.util.zip
                .CRC32()
                .apply {
                    update(keyText.encodeToByteArray())
                    update(text.substring(newline + 1).encodeToByteArray())
                }.value
        val fixed = text.substring(0, newline).replace(Regex("\"crc\":\\d+"), "\"crc\":$crc")
        return (fixed + text.substring(newline)).encodeToByteArray()
    }
}
