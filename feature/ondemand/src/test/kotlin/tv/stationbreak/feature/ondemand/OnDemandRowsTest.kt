// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.OnDemandCatalog
import tv.stationbreak.core.domain.lineup.OnDemandChannel
import tv.stationbreak.core.domain.lineup.OnDemandTitle
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.ScheduleItemKind

class OnDemandRowsTest {
    private fun title(n: Int) = OnDemandTitle(id(n), ScheduleItemKind.Movie, n.toLong(), null)

    private val list =
        OnDemandCatalog(
            channels =
                listOf(
                    OnDemandChannel(CH5, 5, "Five", null, listOf(title(2), title(1))),
                    OnDemandChannel(CH7, 7, "Seven", null, listOf(title(3))),
                ),
            recentlyAdded = listOf(title(3), title(2), title(1)),
        )

    private fun rowsOf(
        list: OnDemandCatalog,
        names: Map<CanonicalId, String>,
    ): OnDemandState {
        val index = BrowseIndex.of(list, names, emptyMap())
        return if (index.isEmpty) OnDemandState.Empty else index.state(BrowseView(), null)
    }

    private fun ready(state: OnDemandState): OnDemandState.Ready {
        assertTrue(state is OnDemandState.Ready)
        return state as OnDemandState.Ready
    }

    private val names = mapOf(id(1) to "One", id(2) to "Two", id(3) to "Three")

    @Test
    fun `the rail is recently added, then the channels in dial order`() {
        val ready = ready(rowsOf(list, names))
        assertTrue(ready.rows[0] is OnDemandRow.RecentlyAdded)
        assertEquals(listOf(5, 7), ready.rows.filterIsInstance<OnDemandRow.OfChannel>().map { it.number })
        assertEquals(listOf("Three", "Two", "One"), ready.rows[0].cards.map { it.title })
        assertEquals(0, ready.selected)
    }

    @Test
    fun `a title with no name is left out and a row left empty is not listed`() {
        val ready = ready(rowsOf(list, mapOf(id(1) to "One")))
        assertEquals(listOf("One"), ready.rows[0].cards.map { it.title })
        assertEquals(listOf(5), ready.rows.filterIsInstance<OnDemandRow.OfChannel>().map { it.number })
    }

    @Test
    fun `nothing named is an empty browse`() {
        assertEquals(OnDemandState.Empty, rowsOf(list, emptyMap()))
    }

    @Test
    fun `a title opened from a channel row is that channel's`() {
        val ready = ready(rowsOf(list, names)).copy(selected = 2)
        val card = OnDemandCard(id(3), "Three")
        assertEquals(7, ready.channelOf(card)?.number)
    }

    @Test
    fun `a title opened from recently added is the first channel in dial order that carries it`() {
        val ready = ready(rowsOf(list, names))
        assertEquals(5, ready.channelOf(OnDemandCard(id(1), "One"))?.number)
        assertEquals(7, ready.channelOf(OnDemandCard(id(3), "Three"))?.number)
    }

    @Test
    fun `a title no channel carries has no channel`() {
        val ready = ready(rowsOf(list, names))
        assertEquals(null, ready.channelOf(OnDemandCard(id(9), "Nine")))
    }
}
