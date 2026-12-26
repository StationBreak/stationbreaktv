// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.filler.FillerDay
import tv.stationbreak.core.domain.filler.FillerItem
import tv.stationbreak.core.domain.filler.FillerPlan
import tv.stationbreak.core.domain.lineup.repair.repairOf
import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.model.schedule.ScheduleContent
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.rules.Filler
import tv.stationbreak.core.rules.FillerMode
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A day knows whether the rules it was built from asked for filler, and keeps that when it is made unbuilt (#1808). */
class ChannelDayFillerTest {
    private val rules = rules("Filled", Source.Genre("Comedy"))
    private val settings = rules.toSchedulerSettings()
    private val channel = starter("filled", 110, ChannelState.On, rules)
    private val pool =
        (1..6).map {
            ScheduleItem(id(it), ScheduleItemKind.Movie, 60 * 60_000L, ADDED_MS, null, null, null, null, null, null)
        }

    private fun dayOf(filler: FillerPlan?) =
        ChannelDay.of(
            channel,
            "Filled",
            settings,
            20_800L,
            pool,
            NO_FILMS,
            null,
            null,
            TitleKeeps.NONE,
            null,
            filler = filler,
        )

    @Test
    fun aDayBuiltWithAFillerPlanSaysSoAndKeepsItUnbuilt() {
        val plan = FillerPlan(FillerMode.BetweenEveryN, 2, 7uL, 110, lazy { emptyList() }, true)

        val day = dayOf(plan)

        assertTrue(day.fillerOn)
        assertTrue(day.unbuilt().fillerOn, "a repaired day made from its record still reports the filler")
    }

    @Test
    fun aDayBuiltWithoutOneSaysNo() {
        assertFalse(dayOf(null).fillerOn)
    }

    @Test
    fun aRepairedDayGetsFillerOnItsTailAndNoneOnTheAiredPart() {
        val minute = 60_000L
        val items = (1..3).map { FillerItem(id(900 + it), (it + 1) * minute, RatingTier.Kids) }
        val plan = FillerPlan(FillerMode.BetweenEveryN, 1, 7uL, 110, lazy { items }, true)
        val built = dayOf(plan)
        val repair =
            repairOf(
                channel = channel.id.value,
                n = 20_800L,
                atMs = built.epochStartMs + 10 * minute,
                dayEndMs = built.epochEndMs,
            )
        val record = DayRecord(repair, emptyList(), "d", 1L)
        val ids = items.map { it.id }.toSet()

        fun fillerIn(day: ChannelDay) =
            day
                .withRecord(record)
                .day.blocks
                .filter { (it.content as? ScheduleContent.Program)?.itemId in ids }

        val filled = fillerIn(built)
        assertTrue(filled.isNotEmpty() && filled.all { it.startMs >= repair.pinEndMs }, "filler on the tail only")
        assertTrue(fillerIn(dayOf(null)).isEmpty(), "a channel without filler gets none")
        assertEquals(
            dayOf(null)
                .withRecord(record)
                .day.blocks
                .filter { it.startMs < repair.pinEndMs },
            built
                .withRecord(record)
                .day.blocks
                .filter { it.startMs < repair.pinEndMs },
            "the aired part is the record's",
        )
    }

    // #1862 (device test): after Refresh now no station-ID gap aired at either boundary. A repaired day with no build
    // had no filler at all, and the tail never began with a slot after the show on air.
    @Test
    fun aRepairedDayWithNoBuildLaysStationIdGapsAtBothBoundaries() {
        val minute = 60_000L
        val plan = FillerPlan(FillerMode.BetweenEveryN, 1, 7uL, 110, lazy { emptyList() }, true)
        val built = dayOf(plan)
        val repair =
            repairOf(
                channel = channel.id.value,
                n = 20_800L,
                atMs = built.epochStartMs + 10 * minute,
                dayEndMs = built.epochEndMs,
            )
        val record = DayRecord(repair, emptyList(), "d", 1L)

        val blocks =
            built
                .unbuilt()
                .withRecord(record)
                .day.blocks
        val gaps = blocks.filter { it.content == ScheduleContent.Slate && it.lengthMs == FillerDay.STATION_ID_MS }

        assertEquals(repair.pinEndMs, gaps.first().startMs, "boundary 1: a gap right after the show on air")
        val firstShowEnd = blocks.first { it.startMs >= gaps.first().endMs }.endMs
        assertTrue(gaps.any { it.startMs == firstShowEnd }, "boundary 2: a gap after the first rebuilt show")
    }

    @Test
    fun aRepairedDayWithNoBuildAndVideosOnlyLaysNoGap() {
        val minute = 60_000L
        val plan = FillerPlan(FillerMode.BetweenEveryN, 1, 7uL, 110, lazy { emptyList() }, false)
        val built = dayOf(plan)
        val repair =
            repairOf(
                channel = channel.id.value,
                n = 20_800L,
                atMs = built.epochStartMs + 10 * minute,
                dayEndMs = built.epochEndMs,
            )
        val record = DayRecord(repair, emptyList(), "d", 1L)

        val blocks =
            built
                .unbuilt()
                .withRecord(record)
                .day.blocks

        assertTrue(blocks.none { it.lengthMs == FillerDay.STATION_ID_MS }, "its videos are not read without a build")
    }

    @Test
    fun aBuiltRepairedDayPutsAFillerItemRightAfterTheShowOnAir() {
        val minute = 60_000L
        val items = (1..3).map { FillerItem(id(900 + it), (it + 1) * minute, RatingTier.Kids) }
        val plan = FillerPlan(FillerMode.BetweenEveryN, 1, 7uL, 110, lazy { items }, true)
        val built = dayOf(plan)
        val repair =
            repairOf(
                channel = channel.id.value,
                n = 20_800L,
                atMs = built.epochStartMs + 10 * minute,
                dayEndMs = built.epochEndMs,
            )
        val blocks = built.withRecord(DayRecord(repair, emptyList(), "d", 1L)).day.blocks

        val first = blocks.first { it.startMs == repair.pinEndMs }
        assertTrue((first.content as? ScheduleContent.Program)?.itemId in items.map { it.id }, "boundary 1")
    }

    @Test
    fun aScheduledDayTakesItsFillerFromTheViewersChoices() {
        fun under(f: FillerChoices) = Scheduled(channel, settings, 20_800L, moveMarkerMs = null, fillers = f)
        val start = under(FillerChoices.NONE).dayStartMs
        val every2 = FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(2), start)

        assertNull(under(FillerChoices.NONE).filler())
        assertEquals(Filler(FillerMode.BetweenEveryN, 2, null), under(every2).filler()?.filler)
        assertNull(under(every2.with(channel.id, FillerChoice.Off, start)).filler(), "its own Off turns it off")
        assertNull(under(every2.withDefault(FillerChoice.AfterEvery(2), start + 1)).filler(), "from the next day")
    }

    // #1852: a choice made today starts the next day; started at today's day start, today's day takes it.
    @Test
    fun aChoiceStartedAtTheDayOnAirIsTakenByThatDay() {
        fun under(f: FillerChoices) = Scheduled(channel, settings, 20_800L, moveMarkerMs = null, fillers = f)
        val start = under(FillerChoices.NONE).dayStartMs
        val tomorrow = FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(2), start + 1)

        assertNull(under(tomorrow).filler())
        assertEquals(Filler(FillerMode.BetweenEveryN, 2, null), under(tomorrow.startingAt(start)).filler()?.filler)
    }
}
