// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.model.UserItemState
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class WatchStatusTest {
    private val runtime = 100.minutes

    private fun kind(
        position: kotlin.time.Duration,
        played: Boolean = false,
    ) = watchStatus(UserItemState(position, played), runtime).kind

    @Test
    fun nothingKnownIsUnwatched() = assertEquals(WatchKind.Unwatched, watchStatus(null, runtime).kind)

    @Test
    fun underTwoMinutesInIsUnwatched() = assertEquals(WatchKind.Unwatched, kind(119.seconds))

    @Test
    fun withinTwoMinutesOfTheEndIsWatched() = assertEquals(WatchKind.Watched, kind(98.minutes))

    @Test
    fun theServersPlayedFlagIsWatched() = assertEquals(WatchKind.Watched, kind(10.minutes, played = true))

    @Test
    fun betweenIsInProgressWithTheMinutesLeftRoundedUp() {
        val status = watchStatus(UserItemState(30.minutes + 1.seconds, false), runtime)
        assertEquals(WatchKind.InProgress, status.kind)
        assertEquals(70, status.minutesLeft)
    }

    @Test
    fun anUnknownRuntimeStillResumes() {
        val status = watchStatus(UserItemState(10.minutes, false), null)
        assertEquals(WatchKind.InProgress, status.kind)
    }
}
