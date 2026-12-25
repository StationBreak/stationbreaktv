// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.builder

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.rules.BroadcastDay
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filler
import tv.stationbreak.core.rules.FillerMode
import tv.stationbreak.core.rules.Ordering
import tv.stationbreak.core.rules.Source
import tv.stationbreak.core.rules.Timing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The filler setting of a draft (ADR-0037, #91): what it writes, at which version, and what it reads back. */
class DraftFillerTest {
    private val offset = 60
    private val comedy = DraftSource.Genre("Comedy", "Comedy")
    private val clips = DraftSource.Tag("clips", "clips")

    private fun draft(filler: DraftFiller? = null) =
        ChannelDraft(
            "Funny",
            listOf(comedy),
            emptyList(),
            DraftFilters(),
            tier = null,
            seed = Seed(42uL),
            filler = filler,
        )

    private fun toRules(
        draft: ChannelDraft,
        previous: ChannelRules? = null,
    ) = DraftRules.toRules(draft, offset, previous?.let { RulesTarget.Edit(it) } ?: RulesTarget.NewChannel(null))

    private fun fromRules(rules: ChannelRules) = DraftRules.fromRules(rules, null) { it.key }

    private fun stored(
        version: Int,
        filler: Filler? = null,
        align: Boolean = false,
        grid: Int? = null,
    ) = ChannelRules(
        formatVersion = version,
        name = "Stored",
        seed = Seed(7uL),
        sources = listOf(Source.Genre("Comedy")),
        exclusions = null,
        maxRating = null,
        ordering = Ordering(OrderingMode.Shuffle),
        timing = Timing(null, align, 24, null, grid, null, BroadcastDay(offset, "06:00")),
        filler = filler,
    )

    @Test
    fun aDraftWithNoFillerWritesNone() {
        val rules = toRules(draft())

        assertNull(rules.filler)
        assertEquals(7, rules.formatVersion)
        assertNull(toRules(draft(DraftFiller())).filler, "Off writes no filler")
    }

    @Test
    fun betweenShowsWritesEveryNBackToBackAtVersionEight() {
        val rules = toRules(draft(DraftFiller(DraftFillerMode.BetweenShows, every = 3, source = clips)))

        assertEquals(Filler(FillerMode.BetweenEveryN, 3, Source.Tag("clips")), rules.filler)
        assertFalse(rules.timing.effectiveAlignToGrid)
        assertEquals(8, rules.formatVersion)
    }

    @Test
    fun padToGridPutsTheChannelOnTheGridAt15Or30() {
        val half = toRules(draft(DraftFiller(DraftFillerMode.PadToGrid)))
        val quarter = toRules(draft(DraftFiller(DraftFillerMode.PadToGrid, gridMinutes = 15)))

        assertEquals(Filler(FillerMode.PadToGrid, null, null), half.filler)
        assertTrue(half.timing.effectiveAlignToGrid)
        assertEquals(30, half.timing.effectiveGridMinutes)
        assertEquals(15, quarter.timing.effectiveGridMinutes)
        assertEquals(8, half.formatVersion)
    }

    @Test
    fun aFillerTheViewerTurnsOnLiftsAnOlderFileToEight() {
        val before = stored(5)

        val after = toRules(draft(DraftFiller(DraftFillerMode.BetweenShows)).copy(origin = null), before)

        assertEquals(8, after.formatVersion, "an edit that turns filler on must be read as scheduled")
        assertEquals(FillerMode.BetweenEveryN, after.fillerMode)
    }

    @Test
    fun betweenShowsTakesAGridAlignedCopyOffTheGrid() {
        val before = stored(8, align = true)

        val after = toRules(draft(DraftFiller(DraftFillerMode.BetweenShows)).copy(origin = null), before)

        assertFalse(after.timing.alignToGrid == true, "betweenEveryN keeps alignToGrid false (ADR-0037)")
    }

    @Test
    fun theFillerOfABuilderChannelReadsBackAndRoundTrips() {
        for (
        filler in
        listOf(
            DraftFiller(DraftFillerMode.BetweenShows, every = 2, source = clips),
            DraftFiller(DraftFillerMode.PadToGrid, gridMinutes = 15),
            DraftFiller(DraftFillerMode.PadToGrid),
        )
        ) {
            val built = toRules(draft(filler))

            val again = fromRules(built)

            assertEquals(filler, again.filler)
            assertNull(again.kept, "the builder shows its own filler: nothing is kept")
            assertEquals(built, toRules(again, built))
        }
    }

    @Test
    fun takingTheFillerOffRemovesItAndTheGridItNeeded() {
        val on = toRules(draft(DraftFiller(DraftFillerMode.PadToGrid, gridMinutes = 15)))

        val off = toRules(fromRules(on).copy(filler = DraftFiller()), on)

        assertNull(off.filler)
        assertFalse(off.timing.effectiveAlignToGrid)
        assertNull(off.timing.gridMinutes)
        assertEquals(8, off.formatVersion, "an edit never lowers a file")
    }

    @Test
    fun aKeptFillerStaysUntilTheViewerChoosesOne() {
        val kept = Filler(FillerMode.PadToGrid, null, Source.Tag("filler"))
        val rules = stored(1, kept, align = true)

        val draft = fromRules(rules)

        assertTrue(KeptItem.Filler in assertNotNull(draft.kept).items, "a version 1 filler is not scheduled: kept")
        assertNull(draft.filler)
        assertEquals(rules, toRules(draft, rules))
        assertTrue(KeptItem.Filler in draft.keptInForce)
        val chosen = draft.copy(filler = DraftFiller(DraftFillerMode.BetweenShows))
        assertFalse(KeptItem.Filler in chosen.keptInForce)
        assertEquals(FillerMode.BetweenEveryN, toRules(chosen, rules).fillerMode)
    }

    @Test
    fun aBuiltInGridLayoutWithBetweenFillerStaysKept() {
        val rules = stored(8, Filler(FillerMode.BetweenEveryN, 2, null), align = true)

        val draft = fromRules(rules)

        assertNull(draft.filler)
        assertTrue(KeptItem.Filler in assertNotNull(draft.kept).items)
    }

    @Test
    fun aFillerWithAnUnknownFieldOrAnHourlyGridStaysKept() {
        val extra = JsonObject(mapOf("future" to JsonPrimitive(1)))

        assertNull(fromRules(stored(8, Filler(FillerMode.PadToGrid, null, null, extra), align = true)).filler)
        assertNull(fromRules(stored(8, Filler(FillerMode.PadToGrid, null, null), align = true, grid = 60)).filler)
    }

    @Test
    fun theSettingsProblemsAreNamed() {
        assertNull(draft(DraftFiller()).problem())
        assertEquals(
            DraftProblem.FillerInvalid,
            draft(DraftFiller(DraftFillerMode.BetweenShows, every = 0)).problem(),
        )
        assertEquals(
            DraftProblem.FillerInvalid,
            draft(DraftFiller(DraftFillerMode.BetweenShows, every = 1001)).problem(),
        )
        assertEquals(
            DraftProblem.FillerInvalid,
            draft(DraftFiller(DraftFillerMode.PadToGrid, gridMinutes = 20)).problem(),
        )
        assertEquals(
            DraftProblem.FillerInvalid,
            draft(DraftFiller(DraftFillerMode.PadToGrid, source = comedy)).problem(),
        )
        assertNull(draft(DraftFiller(DraftFillerMode.Off, every = 0)).problem(), "an off setting is never wrong")
    }
}
