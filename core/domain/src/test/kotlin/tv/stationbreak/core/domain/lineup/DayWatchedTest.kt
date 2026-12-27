// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.watched.PlayedIds
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.domain.watched.WatchedView
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleContent
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A channel set to skip what the viewer played airs none of it in its built day, and keys a different day (#95). */
class DayWatchedTest {
    private val days = LineupDays(TestCatalog, fillersOn = { true })
    private val features = (1..40).map { movie(it, "Drama", runtimeMs = 22 * 60_000L) }
    private val lineup =
        lineupOf(
            channel("custom", 120, ChannelState.On, ChannelSource.Custom(rules("Station", Source.Genre("Drama")))),
        )
    private val played = features.take(10).map { it.item.id }
    private val id = lineup.channels.single().id

    private fun viewOf(policy: WatchedPolicy): WatchedView {
        val choices = WatchedChoices.NONE.with(id, policy, Long.MIN_VALUE)
        return WatchedView(choices, PlayedIds.of(played))
    }

    private fun airedIds(view: WatchedView): Set<CanonicalId> =
        days.scheduled(lineup, NOON.toEpochMilliseconds(), null, null, watched = view).let { scheduled ->
            val snaps =
                scheduled.map { it.cutoffMs }.distinct().associateWith {
                    val series = seriesOf(features)
                    RuleSnapshot(it, setOf(LIBRARY_ID), features, series, emptyMap(), collectionsSynced = true)
                }
            days
                .days(lineup, scheduled, snaps)
                .single()
                .day.blocks
                .mapNotNull { (it.content as? ScheduleContent.Program)?.itemId }
                .toSet()
        }

    @Test
    fun aSkippingChannelAirsNoPlayedTitleAndAnIncludingOneStillDoes() {
        assertTrue(airedIds(viewOf(WatchedPolicy.Include)).any { it in played }, "the default airs them")
        assertTrue(airedIds(viewOf(WatchedPolicy.Skip)).none { it in played }, "skip leaves them out")
    }

    @Test
    fun thePolicyAndThePlayedListChangeTheLineupKeyOnlyWhenAPolicyIsSet() {
        val none = days.inputsOf(lineup, null, null)

        val noChoice = WatchedView(WatchedChoices.NONE, PlayedIds.of(played))
        assertEquals(none, days.inputsOf(lineup, null, null, watched = noChoice))
        val skipping = days.inputsOf(lineup, null, null, watched = viewOf(WatchedPolicy.Skip))
        assertNotEquals(none, skipping)
        val more = WatchedView(viewOf(WatchedPolicy.Skip).choices, PlayedIds.of(played + features[10].item.id))
        assertNotEquals(skipping, days.inputsOf(lineup, null, null, watched = more))
    }

    @Test
    fun theDaysInputChangesWithThePlayedListOnlyForASkippingChannel() {
        fun input(view: WatchedView): String {
            val s = days.scheduled(lineup, NOON.toEpochMilliseconds(), null, null, watched = view)
            return days.dayInputsOf(lineup, s, NOON.toEpochMilliseconds(), null).getValue(id).watched
        }

        assertEquals("", input(viewOf(WatchedPolicy.Include)))
        assertNotEquals("", input(viewOf(WatchedPolicy.Skip)))
    }
}
