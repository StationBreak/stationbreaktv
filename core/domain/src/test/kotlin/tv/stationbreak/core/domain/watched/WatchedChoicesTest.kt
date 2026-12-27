// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.model.ChannelId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A viewer's watched policy (#95): what a channel does by default, from when, and how it is kept as text. */
class WatchedChoicesTest {
    private val a = ChannelId("starter:a")
    private val b = ChannelId("starter:b")

    @Test
    fun aChannelWithNoChoiceIncludesPlayedTitles() {
        assertEquals(WatchedPolicy.Include, WatchedChoices.NONE.policyOf(a, DAY))
        assertTrue(WatchedChoices.NONE.isEmpty)
    }

    @Test
    fun aChoiceAppliesFromTheDayItWasMadeForAndNotBefore() {
        val choices = WatchedChoices.NONE.with(a, WatchedPolicy.Skip, DAY)

        assertEquals(WatchedPolicy.Include, choices.policyOf(a, DAY - 1))
        assertEquals(WatchedPolicy.Skip, choices.policyOf(a, DAY))
        assertEquals(WatchedPolicy.Include, choices.policyOf(b, DAY))
    }

    @Test
    fun includeTakesTheChannelsEntryAway() {
        val skipping = WatchedChoices.NONE.with(a, WatchedPolicy.Skip, DAY).with(b, WatchedPolicy.PreferUnwatched, DAY)

        val back = skipping.with(a, WatchedPolicy.Include, DAY)

        assertEquals(mapOf(b to WatchedPolicy.PreferUnwatched), back.channels)
        assertTrue(back.with(b, WatchedPolicy.Include, DAY).isEmpty)
    }

    @Test
    fun theTextReadsBackTheSameChoicesInOneOrder() {
        val choices = WatchedChoices.NONE.with(b, WatchedPolicy.PreferUnwatched, DAY).with(a, WatchedPolicy.Skip, DAY)

        assertEquals("$DAY\nstarter:a=Skip\nstarter:b=PreferUnwatched", choices.text())
        assertEquals(choices, WatchedChoices.parse(choices.text()))
        assertEquals("", WatchedChoices.NONE.text())
    }

    @Test
    fun textThatDoesNotReadIsNoChoicesAndABadLineIsSkipped() {
        assertEquals(WatchedChoices.NONE, WatchedChoices.parse(""))
        assertEquals(WatchedChoices.NONE, WatchedChoices.parse("not a number\nstarter:a=Skip"))
        val read = WatchedChoices.parse("$DAY\nstarter:a=Skip\nstarter:b=Nonsense\n=Skip\nstarter:c=Include\nnoequals")

        assertEquals(mapOf(a to WatchedPolicy.Skip), read.channels)
        assertEquals(DAY, read.fromMs)
    }

    @Test
    fun theStringShowsNoChannelAndNoPolicy() {
        assertFalse("starter" in WatchedChoices.NONE.with(a, WatchedPolicy.Skip, DAY).toString())
    }

    private companion object {
        const val DAY = 1_700_000_000_000L
    }
}
