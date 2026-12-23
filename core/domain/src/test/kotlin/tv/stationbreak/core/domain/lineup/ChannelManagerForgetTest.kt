// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Forgetting an account's channels through the port the channel screen uses: free, and it never throws. */
class ChannelManagerForgetTest {
    private val library = CountingLibrary().apply { seed(fillingLibrary()) }
    private val store = RecordingStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)

    // Not Pro: forgetting is a privacy action, free for everyone.
    private val manager = ChannelManager(service, FakeProEntitlement(), IGNORED_SWITCH_ONS) { LIBRARIES }

    private suspend fun seedWithACustomChannel() {
        val lineup =
            lineupOf(
                starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))),
                channel("custom-1", 600, ChannelState.On, ChannelSource.Custom(rules("Mine", Source.Genre("Drama")))),
            )
        store.inner.save(ACCOUNT, LineupCodec.encode(lineup))
        service.loaded(ACCOUNT)
    }

    @Test
    fun forgetRemovesTheStoredLineupIncludingTheViewersOwnChannelsAndIsFreeOfPro() =
        runBlocking<Unit> {
            seedWithACustomChannel()
            assertNotNull(service.lineup(ACCOUNT).value)

            assertTrue(manager.forget(ACCOUNT))

            assertNull(store.inner.peek(ACCOUNT), "the file is gone, the custom channel with it")
            assertNull(service.lineup(ACCOUNT).value, "the lineup in memory is gone")
            assertEquals(1, store.calls.count { it == "forget" })
        }

    @Test
    fun forgetTouchesOnlyThatAccount() =
        runBlocking<Unit> {
            seedWithACustomChannel()
            val other = LibraryAccount(ServerId("c0".repeat(16)), UserId(USER.value))
            store.inner.save(other, LineupCodec.encode(lineupOf()))

            assertTrue(manager.forget(ACCOUNT))

            assertNotNull(store.inner.peek(other))
        }

    @Test
    fun forgetIsFalseWhenTheStoreCouldNotRemoveTheLineup() =
        runBlocking<Unit> {
            seedWithACustomChannel()
            val stuck =
                object : LineupStore by store {
                    override suspend fun forget(account: LibraryAccount): Boolean = false
                }
            val stuckManager =
                ChannelManager(
                    LineupService(stuck, library, clock, { 0 }, {}, TestCatalog),
                    FakeProEntitlement(),
                    IGNORED_SWITCH_ONS,
                ) { LIBRARIES }

            assertFalse(stuckManager.forget(ACCOUNT))
            assertNotNull(store.inner.peek(ACCOUNT), "nothing was claimed to be gone")
        }

    @Test
    fun forgetNeverThrowsButForCancellation() =
        runBlocking<Unit> {
            val throwing =
                object : LineupStore by store {
                    override suspend fun forget(account: LibraryAccount): Boolean = error("disk gone")
                }
            val failing =
                ChannelManager(
                    LineupService(throwing, library, clock, { 0 }, {}, TestCatalog),
                    FakeProEntitlement(),
                    IGNORED_SWITCH_ONS,
                ) { LIBRARIES }
            assertFalse(failing.forget(ACCOUNT))

            val cancelling =
                object : LineupStore by store {
                    override suspend fun forget(account: LibraryAccount): Boolean = throw CancellationException("stop")
                }
            val cancelled =
                ChannelManager(
                    LineupService(cancelling, library, clock, { 0 }, {}, TestCatalog),
                    FakeProEntitlement(),
                    IGNORED_SWITCH_ONS,
                ) { LIBRARIES }
            assertFailsWith<CancellationException> { cancelled.forget(ACCOUNT) }
        }
}
