// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filters
import tv.stationbreak.core.rules.Ordering
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Rules read from the lineup file (a stored, imported or restored lineup) under format 4
 * (docs/adr/0026-studio-fold-2.md, Versioning, the upgrade): with the gate off they come out as written; once it has
 * passed, rules that say 3 and hold a studio feature come out saying 4 with nothing else changed, the same file read
 * twice is written once, and every other file is left alone.
 */
class LineupCodecFormat4Test {
    // Rules that say 3, with a curated order and an unknown field, which the upgrade must keep.
    private fun v3(
        name: String,
        source: Source,
        exclusions: List<Source>? = null,
        filters: Filters? = null,
    ) = ChannelRules(
        formatVersion = 3,
        name = name,
        seed = Seed(name.hashCode().toULong()),
        sources = listOf(source),
        exclusions = exclusions,
        maxRating = null,
        ordering = Ordering(OrderingMode.Curated, repeatGapMinutes = 90),
        timing = timing(),
        filler = null,
        filters = filters,
        extras = JsonObject(mapOf("futureField" to JsonPrimitive("kept"))),
    )

    private val studioSource = v3("Studio", Source.Studio("Studio A"))
    private val studioExclusion = v3("Not B", Source.Genre("Comedy"), exclusions = listOf(Source.Studio("Studio B")))
    private val studiosFilter =
        v3("Filtered", Source.Genre("Comedy"), filters = studiosFilterOf("Studio C"))
    private val noStudios = v3("Plain", Source.Genre("Drama"))

    private fun studiosFilterOf(name: String) = Filters(null, null, null, null, null, null, studios = listOf(name))

    private val version2 =
        rules("Two", Source.Genre("Drama")).copy(formatVersion = 2, ordering = Ordering(OrderingMode.Rotation))
    private val version1 = rules("One", Source.Genre("Drama"))
    private val alreadyFour = studioSource.copy(formatVersion = 4, name = "Four")

    private val lineup: Lineup =
        lineupOf(
            channel("custom-1", 600, ChannelState.On, ChannelSource.Custom(studioSource)),
            channel("custom-2", 601, ChannelState.On, ChannelSource.Custom(studioExclusion)),
            channel("custom-3", 602, ChannelState.On, ChannelSource.Custom(studiosFilter)),
            channel("custom-4", 603, ChannelState.On, ChannelSource.Custom(noStudios)),
            channel("custom-5", 604, ChannelState.On, ChannelSource.Custom(version2)),
            channel("custom-6", 605, ChannelState.On, ChannelSource.Custom(version1)),
            channel("custom-7", 606, ChannelState.On, ChannelSource.Custom(alreadyFour)),
            channel(
                "starter:studio",
                110,
                ChannelState.On,
                ChannelSource.Starter("studio", false, studioExclusion, previousRules = studioSource, rulesFromMs = 5L),
            ),
        )

    private fun loaded(
        bytes: ByteArray,
        gatePassed: Boolean,
    ) = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed)).lineup

    private fun rulesOf(lineup: Lineup): List<ChannelRules> =
        lineup.channels.flatMap {
            when (val source = it.source) {
                is ChannelSource.Custom -> listOf(source.rules)
                is ChannelSource.Starter -> listOfNotNull(source.rules, source.previousRules)
                else -> emptyList()
            }
        }

    @Test
    fun withTheGateOffNothingIsUpgraded() {
        val bytes = LineupCodec.encode(lineup)
        assertEquals(lineup, loaded(bytes, gatePassed = false))
    }

    @Test
    fun theAppDefaultIsPastTheGate() {
        val bytes = LineupCodec.encode(lineup)
        val byDefault = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes)).lineup
        assertEquals(loaded(bytes, gatePassed = true), byDefault)
    }

    @Test
    fun withTheGateOnStudioFilesThatSay3Say4AndNothingElseChanges() {
        val read = loaded(LineupCodec.encode(lineup), gatePassed = true)
        val expected =
            listOf(
                studioSource.copy(formatVersion = 4),
                studioExclusion.copy(formatVersion = 4),
                studiosFilter.copy(formatVersion = 4),
                noStudios,
                version2,
                version1,
                alreadyFour,
                studioExclusion.copy(formatVersion = 4),
                studioSource.copy(formatVersion = 4),
            )
        assertEquals(expected, rulesOf(read))
        assertEquals(lineup.channels.map { it.id }, read.channels.map { it.id })
    }

    @Test
    fun theSameFileReadTwiceIsWrittenOnce() {
        val once = LineupCodec.encode(loaded(LineupCodec.encode(lineup), gatePassed = true))
        val twice = LineupCodec.encode(loaded(once, gatePassed = true))
        assertContentEquals(once, twice)
    }

    @Test
    fun aFileThatSays4IsReadAsItIsEitherWay() {
        for (gate in listOf(false, true)) {
            val read = rulesOf(loaded(LineupCodec.encode(lineup), gatePassed = gate))
            assertEquals(alreadyFour, read[6], "gate $gate")
        }
    }

    @Test
    fun theDecodeCountsTheRulesItUpgraded() {
        val bytes = LineupCodec.encode(lineup)
        val upgraded = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed = true))
        // Three custom channels, and the starter's rules and previous rules.
        assertEquals(5, upgraded.upgradedRules)
        val before = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed = false))
        assertEquals(0, before.upgradedRules)
        val again = LineupCodec.decode(LineupCodec.encode(upgraded.lineup), gatePassed = true)
        assertEquals(0, assertIs<LineupCodec.Decoded.Loaded>(again).upgradedRules, "nothing is left to upgrade")
    }

    @Test
    fun theRulesFormatsCountEveryRulesFileAndTheUpgrades() {
        val bytes = LineupCodec.encode(lineup)
        val upgraded = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed = true))
        val formats = RulesFormats.of(upgraded.lineup, upgraded.upgradedRules)
        assertEquals(RulesFormats(v1 = 1, v2 = 1, v3 = 1, v4 = 6, upgraded = 5), formats)
        assertEquals("rules formats v1=1 v2=1 v3=1 v4=6 v5=0 v6=0 v7=0 upgraded=5", formats.line())
        assertEquals(RulesFormats(v1 = 1, v2 = 1, v3 = 6, v4 = 1, upgraded = 0), RulesFormats.of(lineup, 0))
    }

    // A version 5 file (the spread day end) says 5 and is not a 3: the one-time rewrite and its invariant leave it
    // alone, and the formats count it as 5.
    @Test
    fun adr0026RewriteLeavesAV5StudioFileAlone() {
        val five = studioSource.copy(formatVersion = 5, name = "Five")
        val withFive =
            lineupOf(
                channel("custom-1", 600, ChannelState.On, ChannelSource.Custom(five)),
                channel("custom-2", 601, ChannelState.On, ChannelSource.Custom(studioSource)),
            )
        val decoded = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(LineupCodec.encode(withFive), true))
        assertEquals(listOf(five, studioSource.copy(formatVersion = 4)), rulesOf(decoded.lineup))
        assertEquals(1, decoded.upgradedRules, "only the file that said 3")
        val formats = RulesFormats.of(decoded.lineup, decoded.upgradedRules)
        assertEquals(RulesFormats(v4 = 1, v5 = 1, upgraded = 1), formats)
        assertEquals("rules formats v1=0 v2=0 v3=0 v4=1 v5=1 v6=0 v7=0 upgraded=1", formats.line())
    }

    // Rules format 7 (the fair curated walk): a build that reads 7 keeps the file as 7 on every save, counts it, and
    // keeps a 6 at 6 (the one-time move is the marker's, never the codec's).
    @Test
    fun aV7FileIsReadCountedAndWrittenBackAsV7() {
        val seven = studioSource.copy(formatVersion = 7, name = "Seven", ordering = Ordering(OrderingMode.Curated))
        val six = studioSource.copy(formatVersion = 6, name = "Six", ordering = Ordering(OrderingMode.Curated))
        val lineup =
            lineupOf(
                channel("custom-1", 600, ChannelState.On, ChannelSource.Custom(seven)),
                channel("custom-2", 601, ChannelState.On, ChannelSource.Custom(six)),
            )
        val bytes = LineupCodec.encode(lineup)
        val decoded = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed = true))
        assertEquals(listOf(7, 6), rulesOf(decoded.lineup).map { it.formatVersion })
        val formats = RulesFormats.of(decoded.lineup, decoded.upgradedRules)
        assertEquals(RulesFormats(v6 = 1, v7 = 1), formats)
        assertEquals("rules formats v1=0 v2=0 v3=0 v4=0 v5=0 v6=1 v7=1 upgraded=0", formats.line())
        assertContentEquals(bytes, LineupCodec.encode(decoded.lineup), "byte for byte")
    }

    // Rules format 6 (curated passes): a build that reads 6 keeps the file as 6 on every save, counts it, and never
    // raises a lower file to 6 (the one-time move is a later change).
    @Test
    fun aV6FileIsReadCountedAndWrittenBackAsV6() {
        val six = studioSource.copy(formatVersion = 6, name = "Six", ordering = Ordering(OrderingMode.Curated))
        val five = studioSource.copy(formatVersion = 5, name = "Five", ordering = Ordering(OrderingMode.Curated))
        val lineup =
            lineupOf(
                channel("custom-1", 600, ChannelState.On, ChannelSource.Custom(six)),
                channel("custom-2", 601, ChannelState.On, ChannelSource.Custom(five)),
            )
        val bytes = LineupCodec.encode(lineup)
        val decoded = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed = true))
        assertEquals(listOf(six, five), rulesOf(decoded.lineup), "a 6 stays 6 and a 5 stays 5")
        assertEquals(0, decoded.upgradedRules)
        val formats = RulesFormats.of(decoded.lineup, decoded.upgradedRules)
        assertEquals(RulesFormats(v5 = 1, v6 = 1), formats)
        assertEquals("rules formats v1=0 v2=0 v3=0 v4=0 v5=1 v6=1 v7=0 upgraded=0", formats.line())
        assertContentEquals(bytes, LineupCodec.encode(decoded.lineup), "byte for byte")
        for (gate in listOf(false, true)) {
            val again = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes, gatePassed = gate))
            assertEquals(listOf(6, 5), rulesOf(again.lineup).map { it.formatVersion }, "gate $gate")
        }
    }
}
