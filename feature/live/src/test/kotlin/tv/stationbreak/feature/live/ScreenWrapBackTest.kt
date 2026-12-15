// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import org.junit.Assert.assertEquals
import org.junit.Test

/** A full wrap back to the channel just committed, before its sitting has written a state (#388). */
class ScreenWrapBackTest {
    private val old = ChannelTag(5, "Test Channel 5")
    private val new = ChannelTag(9, "Test Channel 9")

    private fun screen() = Screen(LiveState.Watching(null))

    @Test
    fun theWrapKeepsTheCommitsNumberOverSnowNotTheOldChannel() {
        val s = screen()
        s.commit(LiveState.Choosing(new, overPicture = false))
        s.choose(LiveState.Choosing(ChannelTag(2, "Test Channel 2"), overPicture = false))
        s.wrapBack()
        assertEquals(LiveState.Choosing(new, overPicture = false), s.flow.value)
    }

    @Test
    fun theNewSittingsFirstStateEndsTheHoldAfterTheWrap() {
        val s = screen()
        s.commit(LiveState.Choosing(new, overPicture = false))
        s.choose(LiveState.Choosing(old, overPicture = false))
        s.wrapBack()
        s.handOver()
        s.value = LiveState.NoChannels
        assertEquals(LiveState.NoChannels, s.flow.value)
    }

    @Test
    fun theHoldEndsWhenTheSittingHandedOverBeforeTheWrap() {
        val s = screen()
        s.commit(LiveState.Choosing(new, overPicture = false))
        s.handOver()
        s.choose(LiveState.Choosing(old, overPicture = false))
        s.wrapBack()
        assertEquals(LiveState.Choosing(new, overPicture = false), s.flow.value)
        s.value = LiveState.NoChannels
        assertEquals(LiveState.NoChannels, s.flow.value)
    }

    @Test
    fun aDropWithNoCommitWaitingShowsWhatTheSittingShows() {
        val s = screen()
        s.choose(LiveState.Choosing(new, overPicture = true))
        s.wrapBack()
        assertEquals(LiveState.Watching(null), s.flow.value)
    }

    @Test
    fun aWrapAfterTheFirstStateIsAPlainDrop() {
        val s = screen()
        s.commit(LiveState.Choosing(new, overPicture = false))
        s.handOver()
        s.value = LiveState.NoChannels
        s.choose(LiveState.Choosing(old, overPicture = false))
        s.wrapBack()
        assertEquals(LiveState.NoChannels, s.flow.value)
    }

    @Test
    fun theEndOfTheRunClearsAPendingCommit() {
        val s = screen()
        s.commit(LiveState.Choosing(new, overPicture = false))
        s.drop()
        assertEquals(LiveState.Watching(null), s.flow.value)
    }
}
