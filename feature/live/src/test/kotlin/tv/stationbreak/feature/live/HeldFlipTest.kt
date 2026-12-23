// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The pace of a held flip key, on virtual key-event times: slow and steady, faster after a long hold (#447). */
class HeldFlipTest {
    private val defaults = LiveTimings()

    private fun pace(timings: LiveTimings = defaults) =
        HeldFlip(timings.flipRepeatDelay, timings.flipRepeatEvery, timings.flipFastAfter, timings.flipFastEvery)
            .also { it.press(0) }

    /** The times up to [to] (ms), a repeat every 50 ms as a Fire TV remote sends, at which [pace] steps. */
    private fun steps(
        pace: HeldFlip,
        to: Long,
    ) = (50L..to step 50L).filter { pace.repeatSteps(it) }

    @Test
    fun theDefaultsAreTwoSecondsThenAStepEvery120Milliseconds() {
        assertEquals(2.seconds, defaults.flipFastAfter)
        assertEquals(120.milliseconds, defaults.flipFastEvery)
    }

    @Test
    fun aHoldShorterThanTheLongHoldStepsAsBefore() {
        val plain = HeldFlip(defaults.flipRepeatDelay, defaults.flipRepeatEvery).also { it.press(0) }
        val fast = pace()
        assertEquals(steps(plain, 1_950), steps(fast, 1_950))
        assertEquals(listOf(400L, 650L, 900L, 1_150L, 1_400L, 1_650L, 1_900L), steps(pace(), 1_950))
    }

    @Test
    fun afterTheLongHoldItStepsFaster() {
        val after = steps(pace(), 3_000).filter { it > 2_000 }
        // A repeat every 50 ms on a 120 ms grid from 2 s: steps at the first repeat on or after each grid point.
        assertEquals(listOf(2_150L, 2_250L, 2_400L, 2_500L, 2_600L, 2_750L, 2_850L, 3_000L), after)
        assertTrue(after.zipWithNext { a, b -> b - a }.all { it <= 150L })
    }

    @Test
    fun theFirstFastStepComesOneFastIntervalAfterTheLongHold() {
        val p = pace()
        assertTrue(p.repeatSteps(1_900))
        assertFalse(p.repeatSteps(2_000))
        assertFalse(p.repeatSteps(2_100))
        assertTrue(p.repeatSteps(2_150))
    }

    @Test
    fun theFasterValuesAreHonoured() {
        val timings = LiveTimings(flipFastAfter = 1.seconds, flipFastEvery = 100.milliseconds)
        val p = pace(timings)
        assertTrue(p.repeatSteps(1_100))
        assertFalse(p.repeatSteps(1_150))
        assertTrue(p.repeatSteps(1_200))
    }

    @Test
    fun aHoldNeverSpeedsUpWithoutAFastAfter() {
        val p = HeldFlip(defaults.flipRepeatDelay, defaults.flipRepeatEvery).also { it.press(0) }
        assertEquals(12, steps(p, 4_000).count { it > 1_000 })
    }

    @Test
    fun aNewPressStartsTheLongHoldAgain() {
        val p = pace()
        assertTrue(p.repeatSteps(2_500))
        p.press(10_000)
        assertTrue(p.repeatSteps(10_400))
        assertFalse(p.repeatSteps(10_450))
    }

    @Test
    fun aFastAfterBeforeTheFirstRepeatIsTakenAsTheFirstRepeat() {
        val p = pace(LiveTimings(flipRepeatDelay = 5.seconds))
        assertFalse(p.repeatSteps(4_950))
        assertTrue(p.repeatSteps(5_000))
        assertTrue(p.repeatSteps(5_150))
    }

    @Test
    fun aFastEveryThatIsNotPositiveIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { LiveTimings(flipFastEvery = 0.milliseconds) }
    }
}
