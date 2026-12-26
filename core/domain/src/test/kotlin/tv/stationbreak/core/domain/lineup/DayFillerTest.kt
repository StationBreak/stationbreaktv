// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleContent
import tv.stationbreak.core.rules.Filler
import tv.stationbreak.core.rules.FillerMode
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A channel whose rules ask for filler airs it in its built day, and a channel with no filler is untouched (#91). */
class DayFillerTest {
    private val days = LineupDays(TestCatalog, fillersOn = { true })
    private val features = (1..40).map { movie(it, "Drama", runtimeMs = 22 * 60_000L) }
    private val clips =
        (200..205).map { movie(it, "Comedy", tags = listOf("filler"), rating = "G", runtimeMs = 45_000L) }

    private fun channelWith(filler: Filler?): Lineup {
        val base = rules("Station", Source.Genre("Drama"))
        val withFiller = base.copy(formatVersion = 8, filler = filler)
        return lineupOf(channel("custom", 120, ChannelState.On, ChannelSource.Custom(withFiller)))
    }

    private fun builtDay(lineup: Lineup) =
        days.scheduled(lineup, NOON.toEpochMilliseconds(), null).let { scheduled ->
            val snaps =
                scheduled.map { it.cutoffMs }.distinct().associateWith {
                    val items = features + clips
                    RuleSnapshot(it, setOf(LIBRARY_ID), items, seriesOf(items), emptyMap(), collectionsSynced = true)
                }
            days.days(lineup, scheduled, snaps).single().day
        }

    private val clipIds = clips.map { it.item.id }.toSet()

    private fun airedClips(day: tv.stationbreak.core.scheduler.Day) =
        day.blocks.count { (it.content as? ScheduleContent.Program)?.itemId in clipIds }

    @Test
    fun aChannelWithPadToGridAirsFillerInItsGaps() {
        val plain = builtDay(channelWith(null))
        val padded = builtDay(channelWith(Filler(FillerMode.PadToGrid, null, Source.Tag("filler"))))

        assertEquals(0, airedClips(plain))
        assertTrue(airedClips(padded) > 0, "the grid gaps hold clips")
        assertEquals(plain.endMs, padded.endMs)
        assertTrue(padded.blocks.zipWithNext().all { (a, b) -> a.endMs == b.startMs }, "no hole")
        val programs = plain.blocks.filter { it.content is ScheduleContent.Program }
        assertTrue(programs.all { it in padded.blocks }, "no program moved")
    }

    @Test
    fun betweenEveryNPutsASlotAfterEveryNthProgram() {
        val everyTwo = Filler(FillerMode.BetweenEveryN, 2, Source.Tag("filler"))

        val day = builtDay(channelWith(everyTwo))

        assertTrue(airedClips(day) > 0)
        val order = day.blocks.map { (it.content as? ScheduleContent.Program)?.itemId }
        val firstClip = order.indexOfFirst { it in clipIds }
        assertEquals(2, order.take(firstClip).count { it != null }, "after the second program")
    }

    @Test
    fun aChannelWithNoSourceAirsNoClips() {
        val day = builtDay(channelWith(Filler(FillerMode.PadToGrid, null, null)))

        assertEquals(0, airedClips(day))
    }
}
