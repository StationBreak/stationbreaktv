// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.model.schedule.ScheduleContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The shape of a day with filler. Which item a slot takes is [FillerPacker]'s walk order (its own vectors pin that);
 * these tests pin where blocks land, what moves and what is dropped, with the pick read from the packer.
 */
class FillerDayTest {
    private val minute = 60_000L
    private val start = 1_760_000_000_000L
    private val seed = 7uL

    // #1862: a repaired day's tail follows the show on air, so a slot comes first, then every Nth program as usual.
    @Test
    fun aLeadingSlotComesBeforeTheFirstProgram_andTheCadenceStillCountsFromIt() {
        val day = listOf(program(1, 0, 20), program(2, 20, 20), program(3, 40, 20))
        val end = start + 120 * minute
        val gap = FillerDay.STATION_ID_MS

        val out = FillerDay.betweenEveryN(day, end, 2, seed, number, emptyList(), true, leading = true)

        assertEquals(ScheduleBlock(day[0].startMs, day[0].startMs + gap, ScheduleContent.Slate), out[0])
        assertEquals(day[0].startMs + gap, out[1].startMs, "the first program moved by the gap")
        val gaps = out.count { it.content == ScheduleContent.Slate && it.lengthMs == gap }
        assertEquals(2, gaps, "leading, then after 2")
        assertEquals(end, out.last().endMs)
    }

    @Test
    fun aLeadingSlotNeedsRoom_andAnEmptyTailStaysEmpty() {
        val day = listOf(program(1, 0, 20))
        val tight = start + 20 * minute + FillerDay.STATION_ID_MS - 1

        val out = FillerDay.betweenEveryN(day, tight, 1, seed, number, emptyList(), true, leading = true)

        assertEquals(ScheduleContent.Slate, out.first().content, "no room for the gap and the program: it is dropped")
        val none = FillerDay.betweenEveryN(emptyList(), tight, 1, seed, number, pool, true, leading = true)
        assertEquals(emptyList(), none)
    }

    @Test
    fun aLeadingSlotIsAFillerItemWhenOneFits() {
        val day = listOf(program(1, 0, 20))
        val end = start + 120 * minute

        val out = FillerDay.betweenEveryN(day, end, 1, seed, number, pool, true, leading = true)

        assertEquals(ScheduleBlock(day[0].startMs, day[0].startMs + pickAt(0, 15).runtimeMs, out[0].content), out[0])
        assertTrue((out[0].content as ScheduleContent.Program).itemId in pool.map { it.id })
    }

    private val number = 100

    private fun id(n: Int) = CanonicalId.parse(n.toString(16).padStart(32, '0'))

    private fun filler(
        n: Int,
        minutes: Long,
    ) = FillerItem(id(n), minutes * minute, RatingTier.Kids)

    private val pool = listOf(filler(901, 2), filler(902, 3), filler(903, 5))

    private fun program(
        n: Int,
        from: Long,
        minutes: Long,
    ) = ScheduleBlock(start + from * minute, start + (from + minutes) * minute, ScheduleContent.Program(id(n)))

    private fun slate(
        from: Long,
        to: Long,
    ) = ScheduleBlock(start + from * minute, start + to * minute, ScheduleContent.Slate)

    private fun pickAt(
        minuteAt: Long,
        roomMinutes: Long,
    ) = checkNotNull(FillerPacker.pickOne(seed, number, pool, start + minuteAt * minute, roomMinutes * minute))

    @Test
    fun padToGridFillsASlateAndMovesNothing() {
        val day = listOf(program(1, 0, 22), slate(22, 30), program(2, 30, 25), slate(55, 60))

        val out = FillerDay.padToGrid(day, seed, number, pool)

        assertEquals(day[0], out.first())
        assertTrue(day[2] in out, "the second program has not moved")
        assertEquals(start + 60 * minute, out.last().endMs)
        assertEquals(out.zipWithNext().all { (a, b) -> a.endMs == b.startMs }, true, "no hole")
        val packedFirst = FillerPacker.packGap(seed, number, pool, start + 22 * minute, start + 30 * minute)
        assertEquals(
            packedFirst.pieces.map {
                it.id
            },
            out.drop(1).takeWhile { it != day[2] }.mapNotNull { (it.content as? ScheduleContent.Program)?.itemId },
        )
    }

    @Test
    fun padToGridWithNothingToFillChangesNothing() {
        val day = listOf(program(1, 0, 30), slate(30, 31))

        assertEquals(day, FillerDay.padToGrid(day, seed, number, emptyList()))
    }

    @Test
    fun everyNthProgramGetsASlotAndTheRestShifts() {
        val day = listOf(program(1, 0, 20), program(2, 20, 20), program(3, 40, 20), program(4, 60, 20))
        val end = start + 120 * minute

        val out = FillerDay.betweenEveryN(day, end, 2, seed, number, pool, true)

        val slot = pickAt(40, 15)
        assertEquals(day[0], out[0])
        assertEquals(day[1], out[1])
        assertEquals(ScheduleContent.Program(slot.id), out[2].content)
        assertEquals(slot.runtimeMs, out[2].lengthMs)
        assertEquals(day[2].startMs + slot.runtimeMs, out[3].startMs, "the third program moved by the slot")
        assertEquals(end, out.last().endMs)
    }

    @Test
    fun theCountSkipsFillerAndSlates() {
        val day = listOf(program(1, 0, 20), slate(20, 25), program(2, 25, 20), program(3, 45, 20))
        val end = start + 120 * minute

        val out = FillerDay.betweenEveryN(day, end, 2, seed, number, pool, true)

        val slot = pickAt(45, 15)
        assertEquals(ScheduleContent.Program(slot.id), out[3].content, "after the second program, not the second block")
        assertEquals(1, out.count { (it.content as? ScheduleContent.Program)?.itemId in pool.map(FillerItem::id) })
    }

    @Test
    fun aProgramThatNoLongerEndsInTheDayIsDroppedAndTheDayClosesOnASlate() {
        val day = listOf(program(1, 0, 30), program(2, 30, 30))
        val end = start + 61 * minute

        val out = FillerDay.betweenEveryN(day, end, 1, seed, number, pool, true)

        assertTrue(out.none { it.endMs > end })
        assertEquals(end, out.last().endMs)
        assertEquals(ScheduleContent.Slate, out.last().content)
        assertTrue(day[1] !in out)
    }

    @Test
    fun withNoFillerItemsEveryNthProgramIsFollowedByAStationIdGap() {
        val day = listOf(program(1, 0, 20), program(2, 20, 20), program(3, 40, 20))
        val end = start + 120 * minute

        val out = FillerDay.betweenEveryN(day, end, 1, seed, number, emptyList(), true)

        val gap = FillerDay.STATION_ID_MS
        assertEquals(day[0], out[0])
        assertEquals(ScheduleBlock(day[0].endMs, day[0].endMs + gap, ScheduleContent.Slate), out[1])
        assertEquals(day[1].startMs + gap, out[2].startMs, "the second program moved by the gap")
        assertEquals(3, out.count { it.content is ScheduleContent.Slate && it.lengthMs == gap })
        assertEquals(end, out.last().endMs)
    }

    @Test
    fun theStationIdGapNeedsExactlyItsLengthOfRoom() {
        val day = listOf(program(1, 0, 20), program(2, 20, 20))
        val gap = FillerDay.STATION_ID_MS

        val exact = FillerDay.betweenEveryN(day, start + 40 * minute + gap, 2, seed, number, emptyList(), true)
        val short = FillerDay.betweenEveryN(day, start + 40 * minute + gap - 1, 2, seed, number, emptyList(), true)

        assertEquals(ScheduleBlock(day[1].endMs, day[1].endMs + gap, ScheduleContent.Slate), exact.last())
        assertTrue(short.none { it.lengthMs == gap })
    }

    @Test
    fun withTheStationIdOffNoItemMeansNoSlot() {
        val day = listOf(program(1, 0, 20), program(2, 20, 20))
        val end = start + 120 * minute

        assertEquals(day + slate(40, 120), FillerDay.betweenEveryN(day, end, 1, seed, number, emptyList(), false))
    }

    @Test
    fun whenNoItemFitsTheStationIdGapStillAirsIfTheDayHasRoomForIt() {
        val short = listOf(FillerItem(id(950), 20 * minute, RatingTier.Kids))
        val day = listOf(program(1, 0, 20), program(2, 20, 20))

        val roomy = FillerDay.betweenEveryN(day, start + 41 * minute, 2, seed, number, short, true)
        val tight = FillerDay.betweenEveryN(day, start + 40 * minute + 10_000L, 2, seed, number, short, true)

        assertEquals(ScheduleContent.Slate, roomy[2].content)
        assertEquals(FillerDay.STATION_ID_MS, roomy[2].lengthMs)
        assertTrue(tight.none { it.lengthMs == FillerDay.STATION_ID_MS }, "10 s of room is not enough")
    }

    @Test
    fun noSlotWhenNothingFitsTheRoom() {
        val day = listOf(program(1, 0, 20), program(2, 20, 20))
        val end = start + 40 * minute

        assertEquals(day, FillerDay.betweenEveryN(day, end, 2, seed, number, pool, true))
    }

    @Test
    fun theSameInputsGiveTheSameDayWhateverTheOrderOfThePool() {
        val day = listOf(program(1, 0, 20), program(2, 20, 20), program(3, 40, 20))
        val end = start + 100 * minute

        assertEquals(
            FillerDay.betweenEveryN(day, end, 1, seed, number, pool, true),
            FillerDay.betweenEveryN(day, end, 1, seed, number, pool.reversed(), true),
        )
    }
}
