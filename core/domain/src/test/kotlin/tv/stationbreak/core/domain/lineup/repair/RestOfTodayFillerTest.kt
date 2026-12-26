// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import tv.stationbreak.core.domain.lineup.RebuildPending
import tv.stationbreak.core.domain.lineup.RestOfTodayService
import tv.stationbreak.core.domain.lineup.RestOfTodayStatus
import tv.stationbreak.core.domain.lineup.TodayEnds
import tv.stationbreak.core.domain.lineup.TodayFiller
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.domain.lineup.starter
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/** A change of the filler choices waits for a rebuild of the rest of today, which lays them in the tails (#1852). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RestOfTodayFillerTest : HouseholdRepairTestBase() {
    private val movies = (0 until 2).map { film(400 + it, "Comedy", rating = "PG-13") }
    private val teens = starter("frights", 70, ChannelState.On, rules("Teens", Source.Genre("Comedy")))
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(atMs)
        }
    private val fillers = MutableSharedFlow<LibraryAccount>(extraBufferCapacity = 1)
    private var rebuilds = 0
    private var arounds = 0

    private fun kotlinx.coroutines.test.TestScope.serviceOf(rig: Rig): RestOfTodayService {
        val pending =
            RebuildPending(
                rig.household,
                flowOf(ACCOUNT),
                rig.service,
                TodayEnds { _, _ -> atMs + 86_400_000L },
                backgroundScope,
                clock,
                fillers = fillers,
            )
        return RestOfTodayService(
            { rebuilds++.let { RebuildOutcome.Done } },
            pending,
            backgroundScope,
            TodayFiller { rebuild ->
                arounds++
                rebuild()
            },
        )
    }

    @Test
    fun aFillerChange_isPending_andARebuildRunsAroundTheFillerStart() =
        runTest {
            val service = serviceOf(household(movies, teens))
            runCurrent()
            assertEquals(RestOfTodayStatus.Idle(false), service.status.value)

            fillers.emit(ACCOUNT)
            runCurrent()
            assertEquals(RestOfTodayStatus.Idle(true), service.status.value)

            assertEquals(RebuildOutcome.Done, service.rebuild())
            runCurrent()

            assertEquals(1, rebuilds)
            assertEquals(1, arounds)
            assertEquals(RestOfTodayStatus.Idle(false), service.status.value)
        }

    @Test
    fun withNoChange_aRebuildDoesNotTouchTheFillerStart() =
        runTest {
            val service = serviceOf(household(movies, teens))
            runCurrent()

            assertEquals(RebuildOutcome.NothingToDo, service.rebuild())

            assertEquals(0, rebuilds)
            assertEquals(0, arounds)
        }
}
