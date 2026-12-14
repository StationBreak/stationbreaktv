// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.audit

import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.RatingMap
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** #1123: [CeilingOracle] reads a country rating on its own, and fails closed on a string it does not read. */
class CeilingOracleTest {
    // The ladder's ranks by name: ALL is the lowest, then 7, PG (10), 13, 14, 16, 18.
    private val all = 0
    private val seven = 1
    private val family = 2
    private val thirteen = 3
    private val fourteen = 4
    private val sixteen = 5
    private val eighteen = 6
    private val explicit = 7

    @Test
    fun readsCountryAgesAndAllAgesWordsOnTheLadder() {
        val expected =
            mapOf(
                "DE-6" to seven,
                "DE-12" to thirteen,
                "de:16" to sixteen,
                "DE-18" to eighteen,
                "KR-ALL" to all,
                "TV-14" to fourteen,
            )
        for ((raw, rank) in expected) assertEquals(rank, CeilingOracle.rankOf(raw), raw)
    }

    // #1124: the spellings the pool admits under a ceiling that are not a country age, read from the oracle's own list.
    @Test
    fun readsTheOtherSpellingsThePoolAdmits() {
        val expected =
            mapOf(
                "AU-PG" to family,
                "GP" to family,
                "PG13" to thirteen,
                "SG-PG13" to thirteen,
                "NZ-PGR" to family,
                "Rated PG" to family,
                "SAM 13" to thirteen,
                "C8" to family,
                "M" to sixteen,
                "A" to eighteen,
            )
        for ((raw, rank) in expected) assertEquals(rank, CeilingOracle.rankOf(raw), raw)
    }

    // #987: the boards' labels, read from the oracle's own list, with the prefixes the engine reads.
    @Test
    fun readsTheBoardRatingsAfterAPrefix() {
        val expected =
            mapOf(
                "GB-U" to all,
                "UK:U" to all,
                "United Kingdom:12A" to thirteen,
                "12A" to thirteen,
                "GB-15" to sixteen,
                "FSK-0" to all,
                "FSK-12" to thirteen,
                "FSK 16" to sixteen,
                "ab 6" to seven,
                "DE:FSK 16" to sixteen,
                "Germany:FSK 18" to eighteen,
                "Keine Jugendfreigabe" to eighteen,
                "JP-G" to all,
                "Japan:PG12" to thirteen,
                "R 15+" to sixteen,
                "AU-M" to sixteen,
                "MA 15+" to sixteen,
                "Australia:MA15+" to sixteen,
                "AU-R" to explicit,
                "Australia:X18+" to explicit,
                "Singapore:R21" to explicit,
                "GB-R18" to explicit,
                "US:PG" to family,
                "US-R" to sixteen,
            )
        for ((raw, rank) in expected) assertEquals(rank, CeilingOracle.rankOf(raw), raw)
    }

    @Test
    fun aBareAllAgesWordIsFamilyAtMost() {
        for (word in listOf("U", "ALL", "GA", "ATP", "UNIVERSAL")) {
            assertEquals(family, CeilingOracle.rankOf(word), word)
        }
    }

    @Test
    fun aBareAgeIsFamilyAtLeast() {
        for ((raw, rank) in mapOf("6" to family, "12+" to thirteen)) assertEquals(rank, CeilingOracle.rankOf(raw), raw)
    }

    // #1143: the oracle is a safety net, never more lenient than the engine: a rank no lower than its level, and
    // none where the engine reads the rating as unknown. A board's label is read after its own board only.
    @Test
    fun neverReadsAnyRatingMoreLeniently() {
        val systems = listOf("CA", "US:", "TV", "PG", "ZZ", "KR", "FR", "GB", "UK", "DE", "JP", "AU", "SG")
        val prefixes =
            listOf("") + systems.map { "$it-" } + listOf("Germany:", "Canada-", "Australia:", "Singapore/", "Japan-")
        val labels =
            listOf("PG", "U", "G", "ALL", "ALL AGES", "NR", "R", "R18", "R18+", "R 18+", "X18", "X18+", "12A", "PG12") +
                listOf("R15+", "M", "MA15+", "M18", "R21", "Keine Jugendfreigabe", "PG13", "NC-17", "GP")
        val leaks =
            prefixes.flatMap { p -> labels.map { p + it } }.filter { raw ->
                val oracle = CeilingOracle.rankOf(raw) ?: return@filter false
                oracle < (RatingMap.levelOf(raw) ?: explicit)
            }
        assertEquals(emptyList(), leaks)
        for (raw in listOf("CA-PG", "ca:pg", "TV-U", "FR-12A", "Canada-R15+", "ALL AGES", "All Ages")) {
            assertNull(CeilingOracle.rankOf(raw), raw)
        }
        for (raw in listOf("US:Approved", "US-APPROVED")) assertNull(CeilingOracle.rankOf(raw), raw)
        assertEquals(family, CeilingOracle.rankOf("GB-PG"))
        // The engine's own reads stay: the systems of the XML that have an all-ages `ALL` or `G`.
        for (raw in listOf("KR-ALL", "ES-ALL", "CA-G", "NZ-G", "SG-G")) assertEquals(all, CeilingOracle.rankOf(raw))
        for (raw in listOf("ZZ-ALL", "CA-ALL", "ZZ-G")) assertNull(CeilingOracle.rankOf(raw), raw)
    }

    @Test
    fun anUnknownStringHasNoRank() {
        val unknown =
            listOf(
                "ZZ-invented",
                "DE-",
                "DE-six",
                "",
                "  ",
                "12 12",
                "DE-6/DE-12",
                "AU PG",
                "Rated",
                "FSK-7",
                "UK:",
                "GB-12PG",
                "JP-PG15",
                "AU-MA16+",
                "ab",
                "FSK",
            )
        for (raw in unknown) assertNull(CeilingOracle.rankOf(raw), raw)
        assertNull(CeilingOracle.rankOf(null))
    }

    // grown-up-hold-16: every app channel judges a known rated series and ignores an episode rated above the ceiling.
    // Open keeps both ratings.
    @Test
    fun aKnownRatedSeriesDecidesOnEveryAppChannel() {
        val series = show("TV-Y")
        val kids = channel(PoolPolicy.KidsOnly, "TV-Y7")
        assertTrue(CeilingOracle.within(kids, episode("TV-PG", series), series))
        assertTrue(CeilingOracle.within(kids, episode("NR", series), series))
        assertTrue(CeilingOracle.within(kids, episode("TV-14", series), show("TV-Y7")))
        assertFalse(CeilingOracle.within(kids, episode("TV-Y", series), show("TV-PG")))
        assertFalse(CeilingOracle.within(kids, episode("TV-PG", series), show(null)))
        assertFalse(CeilingOracle.within(kids, episode("TV-PG", series), show("")))
        assertTrue(CeilingOracle.within(kids, episode("G", series), show(" ")))
        assertFalse(CeilingOracle.within(kids, episode("TV-Y", series), null))
        val g = channel(PoolPolicy.KidsOnly, "G")
        assertTrue(CeilingOracle.within(g, episode("TV-Y7", series), series))
        assertFalse(CeilingOracle.within(g, episode("G", series), show("TV-Y7")))
        val capped = episode("TV-PG", series)
        assertTrue(CeilingOracle.within(channel(PoolPolicy.GrownUp, "TV-Y7"), capped, series))
        assertTrue(CeilingOracle.within(channel(PoolPolicy.Custom, "TV-Y7"), capped, series))
        assertTrue(CeilingOracle.within(channel(PoolPolicy.ExplicitOnly, "TV-MA"), capped, series))
        assertFalse(CeilingOracle.within(channel(PoolPolicy.Open, "TV-Y7"), capped, series))
        assertFalse(CeilingOracle.within(channel(PoolPolicy.GrownUp, "PG"), episode("G", series), show("R")))
        // #1361: `Approved` is rank 0 on the rules ladder (kept on Open), unrated under a ceiling elsewhere.
        val approved = show(null)
        for (policy in listOf(PoolPolicy.KidsOnly, PoolPolicy.Custom, PoolPolicy.GrownUp)) {
            for (raw in listOf("Approved", "Rated Approved")) {
                val ok = CeilingOracle.within(channel(policy, "G"), episode(raw, approved), approved)
                assertFalse(ok, "$policy $raw")
            }
        }
        assertTrue(CeilingOracle.within(channel(PoolPolicy.Open, "G"), episode("Approved", approved), approved))
    }

    private fun show(rating: String?) = RuleSeries(SnapshotFixture.showId, rating, emptyList(), emptyList())

    private fun episode(
        rating: String?,
        show: RuleSeries,
    ) = RuleItem(
        item =
            ScheduleItem(
                SnapshotFixture.id(2),
                ScheduleItemKind.Episode,
                1L,
                1L,
                null,
                null,
                null,
                show.id,
                1,
                1,
            ),
        libraryId = SnapshotFixture.library,
        seasonId = null,
        officialRating = rating,
        genres = emptyList(),
        tags = emptyList(),
        studios = emptyList(),
    )

    private fun channel(
        policy: PoolPolicy,
        ceiling: String,
    ) = GateChannel(
        key = "ceiling",
        id = ChannelId("ceiling"),
        number = null,
        leftovers = false,
        ceiling = ceiling,
        policy = policy,
        items = emptyList(),
        homed = emptySet(),
    )
}
