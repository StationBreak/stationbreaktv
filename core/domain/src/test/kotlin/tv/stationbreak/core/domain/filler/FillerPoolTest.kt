// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.rules.BroadcastDay
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filler
import tv.stationbreak.core.rules.FillerMode
import tv.stationbreak.core.rules.Source
import tv.stationbreak.core.rules.Timing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FillerPoolTest {
    private val library = id(0xA0)

    private fun id(n: Int) = CanonicalId.parse(n.toString(16).padStart(32, '0'))

    private fun clip(
        n: Int,
        tags: List<String>,
        rating: String? = null,
        runtimeMs: Long = 30_000L,
        deletedAtMs: Long? = null,
    ) = RuleItem(
        item =
            ScheduleItem(
                id = id(n),
                kind = ScheduleItemKind.Movie,
                runtimeMs = runtimeMs,
                createdAtMs = 0L,
                deletedAtMs = deletedAtMs,
                premiereDate = null,
                productionYear = null,
                seriesId = null,
                seasonNumber = null,
                episodeNumber = null,
            ),
        libraryId = library,
        seasonId = null,
        officialRating = rating,
        genres = emptyList(),
        tags = tags,
    )

    private fun snapshot(vararg items: RuleItem): RuleSnapshot =
        RuleSnapshot(0L, setOf(library), items.toList(), emptyMap(), emptyMap(), true)

    private fun rules(filler: Filler?) =
        ChannelRules(
            formatVersion = 8,
            name = null,
            seed = Seed(1uL),
            sources = listOf(Source.Library(library)),
            exclusions = null,
            maxRating = "PG",
            ordering = null,
            timing = Timing(null, null, null, null, null, null, BroadcastDay(0, null)),
            filler = filler,
        )

    private val padded = Filler(FillerMode.PadToGrid, null, Source.Tag("filler"))

    @Test
    fun theSourceDecidesAndEachItemCarriesTheEnginesTier() {
        val snap =
            snapshot(clip(1, listOf("filler"), "R"), clip(2, listOf("filler"), "G"), clip(3, listOf("other"), "G"))

        val pool = FillerPool.of(rules(padded), padded, snap)

        assertEquals(listOf(id(1), id(2)), pool.map { it.id })
        assertEquals(RatingTier.of(snap.items[0], null), pool[0].tier)
        assertEquals(RatingTier.of(snap.items[1], null), pool[1].tier)
        assertEquals(RatingTier.Adult, pool[0].tier)
    }

    @Test
    fun theChannelsCeilingDoesNotHoldFillerBack() {
        val snap = snapshot(clip(1, listOf("filler"), "R"))

        assertEquals(1, FillerPool.of(rules(padded), padded, snap).size)
    }

    @Test
    fun aGoneClipOrOneWithNoRuntimeIsLeftOut() {
        val snap =
            snapshot(
                clip(1, listOf("filler"), deletedAtMs = 5L),
                clip(2, listOf("filler"), runtimeMs = 1L),
                clip(3, listOf("filler")),
            )

        assertEquals(listOf(id(2), id(3)), FillerPool.of(rules(padded), padded, snap).map { it.id })
    }

    @Test
    fun noFillerNoModeOrNoSourceGivesNothing() {
        val snap = snapshot(clip(1, listOf("filler")))

        assertTrue(FillerPool.of(rules(null), Filler(FillerMode.None, null, null), snap).isEmpty())
        assertTrue(
            FillerPool
                .of(
                    rules(Filler(FillerMode.None, null, Source.Tag("filler"))),
                    Filler(FillerMode.None, null, Source.Tag("filler")),
                    snap,
                ).isEmpty(),
        )
        val bumperOnly = Filler(FillerMode.PadToGrid, null, null)
        assertTrue(FillerPool.of(rules(bumperOnly), bumperOnly, snap).isEmpty())
    }
}
