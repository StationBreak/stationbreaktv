// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.details

import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.model.UserItemState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

@OptIn(SecretAccess::class)
class TitleStatusReaderTest {
    private val server = FakeMediaServer()
    private val sessions = SessionRepository(InMemorySecretStore(), server)
    private val reader = TitleStatusReader(server, sessions)
    private val id = CanonicalId.parse("1".padStart(32, '0'))

    private suspend fun signIn() {
        val info = ServerInfo("Home", ServerId("srv1"), ServerVersion(12, 2, 0))
        val address = ServerAddress(Scheme.Https, "h.example", 443)
        sessions.save(Session(UserId("u1"), AccessToken("fake-token-0123"), info, address, null, true))
    }

    @Test
    fun theServersStateIsRead() =
        runTest {
            signIn()
            server.userDataResult = ServerResult.Success(UserItemState(42.minutes, false))
            assertEquals(UserItemState(42.minutes, false), reader.read(id))
        }

    @Test
    fun nobodySignedInIsUnknown() =
        runTest {
            assertNull(reader.read(id))
            assertEquals(0, server.userDataCalls.size)
        }

    @Test
    fun aFailedReadIsUnknown() =
        runTest {
            signIn()
            server.userDataResult = ServerResult.Failure(MediaServerError.Timeout())
            assertNull(reader.read(id))
        }
}
