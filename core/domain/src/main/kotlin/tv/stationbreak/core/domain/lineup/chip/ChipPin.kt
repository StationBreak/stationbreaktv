// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import kotlinx.coroutines.flow.first
import tv.stationbreak.core.domain.kids.KidsLock
import tv.stationbreak.core.domain.kids.PinResult

/**
 * The chip's PIN check (#991): the Family Mode [lock]'s PIN, asked for unless the [grace] window runs. It only reads
 * the lock (`verify`); it has no way to change the PIN, turn the lock off or touch the hours.
 */
class ChipPin(
    private val lock: KidsLock,
    private val grace: PinGrace,
) {
    /**
     * Null when the action may go on: no PIN is set, the window runs, or [pin] is right (which opens the window). The
     * answer that stops it otherwise: the PIN is wanted, or wrong, or locked out.
     */
    suspend fun check(pin: String?): ChipAnswer? =
        when {
            !lock.state.first().pinSet || grace.isOpen -> null
            pin == null -> ChipAnswer.NeedsPin
            else -> verified(pin)
        }

    /** An action went ahead: the window, if it runs, starts over. One with no PIN set has no window to start. */
    fun renew() = grace.renew()

    private suspend fun verified(pin: String): ChipAnswer? =
        when (val result = lock.verify(pin)) {
            PinResult.Ok -> {
                grace.open()
                null
            }

            PinResult.NoPin -> {
                null
            }

            is PinResult.Wrong -> {
                ChipAnswer.Wrong(result.triesLeft)
            }

            is PinResult.LockedOut -> {
                ChipAnswer.LockedOut(result.remainingMillis)
            }

            PinResult.Unavailable -> {
                ChipAnswer.Unavailable
            }
        }
}
