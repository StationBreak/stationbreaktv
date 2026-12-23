// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import tv.stationbreak.core.domain.kids.MonotonicClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The chip's PIN grace window (#991): five minutes from a correct PIN, started over by each action. */
class PinGraceTest {
    private var now = 1_000_000L
    private val grace = PinGrace(MonotonicClock { now })

    private fun after(duration: kotlin.time.Duration) {
        now += duration.inWholeMilliseconds
    }

    @Test
    fun theWindowIsFiveMinutes() {
        assertEquals(5.minutes, PinGrace.WINDOW)
    }

    @Test
    fun itIsClosedUntilAPinIsEntered() {
        assertFalse(grace.isOpen)
    }

    @Test
    fun aCorrectPinOpensItForTheWholeWindow() {
        grace.open()
        assertTrue(grace.isOpen)
        after(PinGrace.WINDOW - 1.seconds)
        assertTrue(grace.isOpen)
    }

    @Test
    fun itClosesAtTheEndOfTheWindow() {
        grace.open()
        after(PinGrace.WINDOW)
        assertFalse(grace.isOpen)
    }

    @Test
    fun anActionInsideTheWindowStartsItOver() {
        grace.open()
        after(4.minutes)
        grace.renew()
        after(4.minutes)
        assertTrue(grace.isOpen)
        after(1.minutes + 1.seconds)
        assertFalse(grace.isOpen)
    }

    @Test
    fun anActionAfterTheWindowDoesNotOpenIt() {
        grace.open()
        after(PinGrace.WINDOW)
        grace.renew()
        assertFalse(grace.isOpen)
    }

    @Test
    fun anActionWithNoWindowDoesNotOpenIt() {
        grace.renew()
        assertFalse(grace.isOpen)
    }

    @Test
    fun endingItClosesItAtOnce() {
        grace.open()
        grace.end()
        assertFalse(grace.isOpen)
        // A late action does not bring it back.
        grace.renew()
        assertFalse(grace.isOpen)
    }

    @Test
    fun aWindowThatWasEndedOpensAgainOnlyWithAPin() {
        grace.open()
        grace.end()
        grace.open()
        assertTrue(grace.isOpen)
    }

    @Test
    fun aClockThatStartsAtZeroIsNotMistakenForClosed() {
        now = 0L
        grace.open()
        assertTrue(grace.isOpen)
    }

    @Test
    fun aShorterWindowIsHonoured() {
        val short = PinGrace(MonotonicClock { now }, 10.seconds)
        short.open()
        after(9.seconds)
        assertTrue(short.isOpen)
        after(1.seconds)
        assertFalse(short.isOpen)
    }
}
