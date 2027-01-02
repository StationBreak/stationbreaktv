// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.details

import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ResumePoint
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

@OptIn(SecretAccess::class)
class ResumeReaderTest {
    private val server = FakeMediaServer()
    private val sessions = SessionRepository(InMemorySecretStore(), server)
    private val reader = ResumeReader(server, sessions)
    private val point = ResumePoint(ItemId("a".repeat(32)), 10.minutes, 30.minutes)

    private suspend fun signIn() {
        val info = ServerInfo("Home", ServerId("srv1"), ServerVersion(12, 2, 0))
        val address = ServerAddress(Scheme.Https, "h.example", 443)
        sessions.save(Session(UserId("u1"), AccessToken("fake-token-0123"), info, address, null, true))
    }

    @Test
    fun theServersListIsReadWithTheLimitAsked() =
        runTest {
            signIn()
            server.resumePointsResult = ServerResult.Success(listOf(point))
            assertEquals(listOf(point), reader.read(5))
            assertEquals(listOf(5), server.resumeLimits)
        }

    @Test
    fun nobodySignedInIsNoneAndAsksNothing() =
        runTest {
            assertEquals(emptyList(), reader.read())
            assertEquals(0, server.resumeLimits.size)
        }

    @Test
    fun aFailedReadIsNone() =
        runTest {
            signIn()
            server.resumePointsResult = ServerResult.Failure(MediaServerError.Timeout())
            assertEquals(emptyList(), reader.read())
        }
}
