// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import android.content.Intent
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import tv.stationbreak.core.domain.lineup.chip.PinGrace

/**
 * Ends the chip's PIN grace window (#991) when the app is away: the process lifecycle's stop (the platform's "no
 * activity is showing", which waits a moment after the last one stops so a rotation does not end it), and the screen
 * turning off ([onBroadcast], fed by a receiver the app registers in code). Nothing else ends it but its own timer.
 */
internal class GraceEnder(
    private val grace: PinGrace,
) : DefaultLifecycleObserver {
    override fun onStop(owner: LifecycleOwner) = grace.end()

    /** The action of a broadcast the app received: the screen turning off ends the window; any other does not. */
    fun onBroadcast(action: String?) {
        if (action == Intent.ACTION_SCREEN_OFF) grace.end()
    }
}
