// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.model.schedule.ScheduleItemKind

/** Which show a station-ID card promotes later today, and that only every third break does (#1887). */
class LaterPromoTest {
    private fun at(
        hour: Int,
        minute: Int = 0,
    ) = (hour * 60 + minute).toLong()

    // The test day starts at local midnight; "now" is 10:00 and the broadcast day (from 06:00) runs to 24:00.
    private fun day(nowHour: Int = 10) =
        PromoDay(
            T0 + at(nowHour) * MIN,
            T0 + at(24) * MIN,
            at(6).toInt(),
        ) { ((it - T0) / MIN % (24 * 60)).toInt() }

    private fun episode(
        from: Long,
        minutes: Long,
        n: Int,
    ) = AiringBlock(
        T0 + from * MIN,
        T0 + (from + minutes) * MIN,
        Airing.Program(id(n), 0, ProgramInfo(id(n), ScheduleItemKind.Episode, "Episode $n", "Series $n", 1, n)),
    )

    private fun promo(
        blocks: List<AiringBlock>,
        index: Int = 0,
        last: String? = null,
        day: PromoDay = day(),
    ) = laterPromo(blocks, day, PromoTurn(index, last))

    @Test
    fun onlyEveryThirdBreakPromotes() {
        assertEquals(listOf(false, false, true, false, false, true), (0..5).map { promoBreak(it) })
    }

    @Test
    fun aShowLessThanNinetyMinutesOnIsLeftOutWhileAnotherQualifies() {
        val soon = episode(at(11), 30, 1)
        val far = episode(at(13), 30, 2)

        assertEquals("Series 2", promo(listOf(soon, far))?.title)
    }

    @Test
    fun lateInTheDayAShowFortyFiveMinutesOnIsTheFallback() {
        val soon = episode(at(23, 15), 30, 1)

        assertEquals("Series 1", promo(listOf(soon), day = day(22))?.title)
        assertNull("too near even for the fallback", promo(listOf(episode(at(10, 30), 30, 1))))
    }

    @Test
    fun aShowInTheNextBroadcastDayIsNeverPromoted() {
        val tomorrow = episode(at(24, 30), 60, 1)

        assertNull(promo(listOf(tomorrow)))
    }

    @Test
    fun primeTimeBeatsAnAfternoonShowBeforeSevenAndAFeatureBeatsAnEpisode() {
        val afternoon = episode(at(14, 15), 30, 1)
        val prime = episode(at(20, 15), 30, 2)
        val info = ProgramInfo(id(3), ScheduleItemKind.Movie, "Big Movie", null, null, null)
        val movie = program(at(21, 15), at(23, 15), 3, info = info)

        assertEquals("Series 2", promo(listOf(afternoon, prime))?.title)
        assertEquals("Big Movie", promo(listOf(afternoon, prime, movie))?.title)
    }

    @Test
    fun tiesTurnWithTheBreakNumber() {
        val a = episode(at(14, 15), 30, 1)
        val b = episode(at(15, 15), 30, 2)

        assertEquals(
            listOf("Series 1", "Series 2", "Series 1", "Series 2"),
            (0..3).map { promo(listOf(a, b), index = it)?.title },
        )
    }

    @Test
    fun theLastPickIsNotRepeatedUnlessItIsTheOnlyShow() {
        val a = episode(at(14, 15), 30, 1)
        val b = episode(at(15, 15), 30, 2)
        val first = promo(listOf(a, b))

        assertEquals("Series 1", first?.title)
        assertEquals("Series 2", promo(listOf(a, b), last = first?.key)?.title)
        assertEquals(first?.key, promo(listOf(a), last = first?.key)?.key)
    }

    @Test
    fun theRestOfAShowAlreadyOnAndAShowWithNoNameAreNotPromoted() {
        val resumed = program(at(14), at(15), 1, mediaStartMs = 30 * MIN)
        val nameless = program(at(16), at(17), 2, info = null)

        assertNull(promo(listOf(resumed, nameless)))
    }

    @Test
    fun theTimeOfDayWordsTheShow() {
        fun bucketAt(
            hour: Int,
            minute: Int = 0,
            now: Int = 7,
        ) = promo(listOf(episode(at(hour, minute), 30, 1)), day = day(now))?.bucket

        assertEquals(PromoBucket.Morning, bucketAt(10))
        assertEquals(PromoBucket.Afternoon, bucketAt(14))
        assertEquals(PromoBucket.Tonight, bucketAt(20))
        assertEquals(PromoBucket.LateTonight, bucketAt(23, 30))
        assertEquals(PromoBucket.LateTonight, bucketAt(2, 0, now = 0))
    }

    @Test
    fun aShowLessThanAnHourOnIsWordedGenerically() {
        assertEquals(PromoBucket.Generic, promo(listOf(episode(at(13, 50), 30, 1)), day = day(13))?.bucket)
    }
}
