// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import tv.stationbreak.core.domain.kids.MonotonicClock
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * The PIN grace window of the household title chip (#991): after one correct PIN, further chip actions (hide, unhide,
 * move, mark explicit, put back) do not ask again for [window]. It is for maintenance work, flagging several titles in
 * a row, and is no change to hours of operation or to Family Mode: it unlocks nothing but the chip.
 *
 * - [open] starts it, at a correct PIN entry; [renew] starts it over, which each chip action does while it runs; [end]
 *   closes it at once (the app went to the background, or the screen turned off).
 * - It is timed on [clock], which counts sleep and is not set by anyone, so setting the wall clock cannot stretch it.
 * - It lives in memory only: a new process starts with it closed. Its state is never written anywhere.
 */
class PinGrace(
    private val clock: MonotonicClock,
    private val window: Duration = WINDOW,
) {
    private val until = AtomicLong(CLOSED)

    /** Whether the window is running now. */
    val isOpen: Boolean
        get() = until.get().let { it != CLOSED && clock.elapsedMillis() < it }

    /** Starts the window from now: a correct PIN was entered. */
    fun open() = until.set(clock.elapsedMillis() + window.inWholeMilliseconds)

    /** Starts the window over from now when it is running; a closed window stays closed. */
    fun renew() {
        if (isOpen) open()
    }

    /** Closes the window at once. */
    fun end() = until.set(CLOSED)

    companion object {
        /** How long the window runs after a correct PIN, and after each chip action inside it. */
        val WINDOW: Duration = 5.minutes

        private const val CLOSED = Long.MIN_VALUE
    }
}
