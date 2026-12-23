// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import javax.inject.Inject
import javax.inject.Singleton

/**
 * A read-only window on the recent flips ([LiveChannel.flips]) of the live channel running now (#553), for the screen
 * that lists them. [LiveChannel] belongs to one viewing, so the log is empty each time live TV starts; this only
 * points at the running one and holds nothing of its own: with no channel running there are no flips.
 */
@Singleton
class RecentFlips
    @Inject
    constructor() {
        @Volatile
        private var channel: LiveChannel? = null

        /** The newest [LiveTimings.flipLogSize] flips of the running channel, newest last; none with none running. */
        val flips: List<TuneReport.Flip> get() = channel?.flips.orEmpty()

        /** Points at the channel now running, or at none (null) when it has ended. Only the live screen calls it. */
        internal fun running(running: LiveChannel?) {
            channel = running
        }
    }
