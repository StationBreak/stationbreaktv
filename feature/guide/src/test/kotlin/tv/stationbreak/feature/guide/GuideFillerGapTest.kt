// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.kids.NO_FLOOR
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelAiring
import tv.stationbreak.core.domain.lineup.ChannelRow
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.slate
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import kotlin.time.Instant

/** The guide shows a filler channel's gap between shows as a station break, not "Off the air" (#1916). */
class GuideFillerGapTest {
    private fun cells(
        fillerOn: Boolean,
        vararg blocks: AiringBlock,
    ): List<GuideCell> {
        val channel =
            ChannelAiring(
                CH5,
                5,
                "Test Channel 5",
                Instant.fromEpochMilliseconds(T0),
                null,
                floor = NO_FLOOR,
                fillerOn = fillerOn,
            )
        val window = ScheduleWindow(listOf(ChannelRow(channel, blocks.toList(), T0 + 48 * 60 * MIN)), true)
        return buildGuideModel(window, T0).rows.single().cells
    }

    private fun kinds(
        fillerOn: Boolean,
        vararg blocks: AiringBlock,
    ) = cells(fillerOn, *blocks).map { it.kind }

    @Test
    fun aFillerChannelsGapBetweenShowsIsAStationBreakWithUpNext() {
        val cell = cells(true, program(0, 29, 1), slate(29, 30), program(30, 60, 2))[1]
        assertEquals(CellKind.Break, cell.kind)
        assertEquals(T0 + 30 * MIN, cell.upNextMs)
    }

    @Test
    fun aGapOnAChannelWithoutFillerStaysOffTheAir() {
        assertEquals(
            listOf(CellKind.Program, CellKind.Slate, CellKind.Program),
            kinds(false, program(0, 29, 1), slate(29, 30), program(30, 60, 2)),
        )
    }

    @Test
    fun aSlateThatEndsTheScheduleStaysOffTheAirOnAFillerChannel() {
        assertEquals(listOf(CellKind.Program, CellKind.Slate), kinds(true, program(0, 29, 1), slate(29, 30)))
    }

    @Test
    fun aSlateLongerThanOneFillerSlotIsASignOffOnAFillerChannel() {
        assertEquals(
            listOf(CellKind.Program, CellKind.Slate, CellKind.Program),
            kinds(true, program(0, 30, 1), slate(30, 120), program(120, 150, 2)),
        )
    }
}
