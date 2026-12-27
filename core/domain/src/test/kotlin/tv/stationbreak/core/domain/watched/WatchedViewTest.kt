// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** What the day build reads of what the viewer watched (#95): the pool each policy leaves, and the day's key input. */
class WatchedViewTest {
    private val ch = ChannelId("starter:a")
    private val other = ChannelId("starter:b")
    private val hour = 3_600_000L

    private fun movie(n: Int): ScheduleItem {
        val kind = ScheduleItemKind.Movie
        return ScheduleItem(CanonicalId.parse(id(n)), kind, hour, 0, null, null, null, null, null, null)
    }

    private fun id(n: Int) = "00000000-0000-0000-0000-${n.toString().padStart(12, '0')}"

    private fun view(
        policy: WatchedPolicy,
        playedIds: List<Int>,
    ) = WatchedView(
        WatchedChoices.NONE.with(ch, policy, DAY),
        PlayedIds.of(playedIds.map { CanonicalId.parse(id(it)) }),
    )

    @Test
    fun includeKeepsEveryTitleAndReadsNoPlayedList() {
        val pool = (1..3).map(::movie)
        val v = view(WatchedPolicy.Include, listOf(1))

        assertEquals(pool, v.poolOf(ch, DAY, pool))
        assertEquals("", v.inputOf(ch, DAY))
    }

    @Test
    fun skipDropsPlayedTitlesOnlyOnItsChannelAndFromItsDay() {
        val pool = (1..3).map(::movie)
        val v = view(WatchedPolicy.Skip, listOf(2))

        assertEquals(listOf(movie(1), movie(3)), v.poolOf(ch, DAY, pool))
        assertEquals(pool, v.poolOf(ch, DAY - 1, pool))
        assertEquals(pool, v.poolOf(other, DAY, pool))
    }

    @Test
    fun skipLeavesAChannelWhoseEveryTitleWasPlayedWithNothingToAir() {
        val pool = (1..3).map(::movie)

        assertEquals(emptyList(), view(WatchedPolicy.Skip, listOf(1, 2, 3)).poolOf(ch, DAY, pool))
    }

    @Test
    fun preferUnwatchedDropsPlayedTitlesOnlyWhileADaysWorthIsLeft() {
        val plenty = (1..30).map(::movie)
        val v = view(WatchedPolicy.PreferUnwatched, listOf(1, 2, 3))

        assertEquals(plenty.drop(3), v.poolOf(ch, DAY, plenty))

        val few = (1..5).map(::movie)
        assertEquals(few, v.poolOf(ch, DAY, few))
    }

    @Test
    fun theKeyInputChangesWithThePlayedListOnlyForAChannelThatReadsIt() {
        val a = view(WatchedPolicy.Skip, listOf(1))
        val b = view(WatchedPolicy.Skip, listOf(1, 2))

        assertNotEquals(a.inputOf(ch, DAY), b.inputOf(ch, DAY))
        assertEquals("", a.inputOf(other, DAY))
        assertEquals("", WatchedView.NONE.keyText())
        assertNotEquals(a.keyText(), b.keyText())
    }

    private companion object {
        const val DAY = 1_700_000_000_000L
    }
}
