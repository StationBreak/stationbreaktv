// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.watched.PlayedIds
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** The played list on the lineup service (#95): wanted only with a policy, stored, published, and keyed on. */
class LineupServicePlayedTest {
    private val library = CountingLibrary().apply { seed(fillingLibrary()) }
    private val store = InMemoryLineupStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)
    private val played = PlayedIds.of(listOf(CanonicalId.parse("d".repeat(32))))

    private fun held() = checkNotNull(service.lineup(ACCOUNT).value)

    @Test
    fun anAccountWithNoPolicyDoesNotWantThePlayedList() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)

            assertFalse(service.wantsPlayed(ACCOUNT))
        }

    @Test
    fun aListIsStoredPublishedAndTheSameListIsLeftAlone() =
        runBlocking<Unit> {
            store.saveWatchedChoices(ACCOUNT, WatchedChoices.NONE.with(ChannelId("starter:one"), WatchedPolicy.Skip, 0))
            service.refresh(ACCOUNT, LIBRARIES)
            assertTrue(service.wantsPlayed(ACCOUNT))
            val before = held()

            assertTrue(service.setPlayed(ACCOUNT, played))

            val after = held()
            assertEquals(played, after.watched.played)
            assertEquals(played, store.playedIds(ACCOUNT))
            assertTrue(after.revision > before.revision)
            assertTrue(service.setPlayed(ACCOUNT, played))
            assertEquals(after.revision, held().revision)
        }

    @Test
    fun aChannelsPolicyIsStoredPublishedAndStartsAtTheNextDay() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val channel = ChannelId("starter:one")
            val before = held()

            assertTrue(service.setWatchedPolicy(ACCOUNT, channel, WatchedPolicy.Skip))

            val after = held()
            assertEquals(WatchedPolicy.Skip, after.watched.choices.chosen(channel))
            assertEquals(WatchedPolicy.Include, after.watched.choices.policyOf(channel, NOON.toEpochMilliseconds()))
            assertEquals(after.watched.choices, store.watchedChoices(ACCOUNT))
            assertTrue(after.revision > before.revision)
            assertTrue(service.wantsPlayed(ACCOUNT))
            assertTrue(service.setWatchedPolicy(ACCOUNT, channel, WatchedPolicy.Include))
            assertFalse(service.wantsPlayed(ACCOUNT))
        }
}
