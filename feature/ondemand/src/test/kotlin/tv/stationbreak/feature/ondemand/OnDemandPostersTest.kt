// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.LogoCache
import tv.stationbreak.core.domain.details.LogoStore
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId

@OptIn(SecretAccess::class, ExperimentalCoroutinesApi::class)
class OnDemandPostersTest {
    private val server = FakeMediaServer()
    private val sessions =
        SessionRepository(
            tv.stationbreak.core.domain
                .InMemorySecretStore(),
            server,
        )
    private val held = mutableMapOf<Pair<String, String>, ByteArray>()
    private val store =
        object : LogoStore {
            override fun get(
                account: String,
                key: String,
            ) = held[account to key]

            override fun put(
                account: String,
                key: String,
                bytes: ByteArray,
            ) {
                held[account to key] = bytes
            }

            override fun retainOnly(account: String?) = Unit
        }
    private val info = ServerInfo("Home", ServerId("srv1"), ServerVersion(12, 2, 0))
    private val address = ServerAddress(Scheme.Https, "s.example", 443)
    private val session = Session(UserId("u1"), AccessToken("fake-token-0123"), info, address, null, true)

    @Test
    fun aCardAsksTheServerForItsOwnItemsPosterAtThePosterHeight() =
        runTest {
            sessions.save(session)
            val dispatcher = StandardTestDispatcher(testScheduler)
            val cache = LogoCache(server, sessions, store, CoroutineScope(SupervisorJob() + dispatcher), dispatcher)
            val posters = CachedPosters(cache, decoder = { null }, cpu = dispatcher)

            val shown = posters.load(OnDemandCard(id(3), "Three"))

            assertNull(shown)
            assertEquals(listOf(ItemId(id(3).value)), server.posterCalls)
            assertEquals(listOf(LogoCache.POSTER_HEIGHT_PX), server.posterHeights)
        }
}
