// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.model.ChannelId

/** The channel's watched row (#95): says the setting the channel is on, cycles on Select, and is free. */
class ChannelsWatchedTest {
    private val a = ChannelId("starter:a")

    @Test
    fun theRowSaysWhichSettingTheChannelIsOn() {
        assertEquals(Choice.WatchedInclude, watchedChoiceOf(WatchedPolicy.Include))
        assertEquals(Choice.WatchedSkip, watchedChoiceOf(WatchedPolicy.Skip))
        assertEquals(Choice.WatchedPrefer, watchedChoiceOf(WatchedPolicy.PreferUnwatched))
    }

    @Test
    fun selectGoesThroughEverySettingAndBackToTheDefault() {
        assertEquals(WatchedPolicy.Skip, WatchedPolicy.Include.nextWatched())
        assertEquals(WatchedPolicy.PreferUnwatched, WatchedPolicy.Skip.nextWatched())
        assertEquals(WatchedPolicy.Include, WatchedPolicy.PreferUnwatched.nextWatched())
    }

    @Test
    fun rowsCarryTheChosenPolicyAndNeverNeedPro() {
        val chosen = WatchedChoices.NONE.with(a, WatchedPolicy.Skip, 0L)

        assertEquals(WatchedPolicy.Skip, chosen.chosen(a))
        assertEquals(WatchedPolicy.Include, chosen.chosen(ChannelId("starter:b")))
        WATCHED_CHOICES.forEach { assertNull(proNeedOf(it, null, isPro = false, canAddCustom = true)) }
        assertFalse(Choice.WatchedSkip in FILLER_CHOICES)
    }
}
