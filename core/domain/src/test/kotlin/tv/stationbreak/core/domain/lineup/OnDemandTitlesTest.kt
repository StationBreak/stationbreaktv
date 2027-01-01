// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.test.Test
import kotlin.test.assertEquals

class OnDemandTitlesTest {
    private fun movie(
        n: Int,
        added: Long,
    ) = ScheduleItem(id(n), ScheduleItemKind.Movie, 1L, added, null, null, 1999, null, null, null)

    private fun episode(
        n: Int,
        series: Int,
        added: Long,
    ) = ScheduleItem(id(n), ScheduleItemKind.Episode, 1L, added, null, null, null, id(series), 1, n)

    private val all: (CanonicalId) -> Boolean = { true }

    @Test
    fun `a show is one title whatever its episodes and is as new as its newest`() {
        val titles = OnDemandTitles.of(listOf(episode(1, 9, 10), episode(2, 9, 30), movie(3, 20)), all)
        assertEquals(listOf(id(9), id(3)), titles.map { it.id })
        assertEquals(30, titles.first().addedAtMs)
    }

    @Test
    fun `titles the filter refuses are never offered`() {
        val titles = OnDemandTitles.of(listOf(movie(1, 10), movie(2, 20)), { it != id(2) })
        assertEquals(listOf(id(1)), titles.map { it.id })
    }

    @Test
    fun `recently added lists a title once across channels, newest first`() {
        val a = OnDemandChannel(ScheduleFixtures.CH5, 5, "Five", null, OnDemandTitles.of(listOf(movie(1, 10)), all))
        val b =
            OnDemandChannel(
                ScheduleFixtures.CH7,
                7,
                "Seven",
                null,
                OnDemandTitles.of(listOf(movie(1, 10), movie(2, 20)), all),
            )
        assertEquals(listOf(id(2), id(1)), OnDemandTitles.recentlyAdded(listOf(a, b)).map { it.id })
    }
}
