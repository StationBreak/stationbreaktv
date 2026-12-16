// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The choke point both adapters share: a token goes only after the cleartext gate and a server-id check. */
class TokenGateTest {
    private val home = ServerAddress(Scheme.Https, "tv.example", 443)
    private val other = ServerAddress(Scheme.Https, "other.example", 443)
    private var answer: ServerResult<ResolvedServer> = resolved(home, "id-1")
    private var probes = 0
    private val gate =
        TokenGate({
            probes++
            answer
        }, AdapterLog.NONE)

    private fun resolved(
        address: ServerAddress,
        id: String,
    ) = ServerResult.Success(ResolvedServer(address, ServerInfo("s", ServerId(id), ServerVersion(1, 0, 0))))

    private fun session(
        address: ServerAddress = home,
        id: String = "id-1",
        token: String = "t1",
    ) = Session(UserId("u"), AccessToken(token), info(id), address, null, false)

    private fun info(id: String) = ServerInfo("s", ServerId(id), ServerVersion(1, 0, 0))

    private var sent = 0

    private fun call(
        session: Session,
        result: ServerResult<String> = ServerResult.Success("ok"),
    ) = runBlocking {
        gate.guarded(session) {
            sent++
            result
        }
    }

    @Test
    fun theCleartextGateComesFirstAndNothingIsProbedOrSent() {
        val plain = session(ServerAddress(Scheme.Http, "tv.example", 80))
        assertIs<ServerResult.Failure>(call(plain))
        assertEquals(0, probes)
        assertEquals(0, sent)
    }

    @Test
    fun anUnknownTokenIsCheckedOnceAgainstTheServerThenSent() {
        assertIs<ServerResult.Success<String>>(call(session()))
        assertIs<ServerResult.Success<String>>(call(session()))
        assertEquals(1, probes)
        assertEquals(2, sent)
    }

    @Test
    fun anotherServerAtTheAddressIsAMismatchAndNothingIsSent() {
        answer = resolved(home, "someone-else")
        val failure = assertIs<ServerResult.Failure>(call(session()))
        assertIs<MediaServerError.ServerMismatch>(failure.error)
        assertEquals(0, sent)
        assertFalse(gate.isCleared(session()))
    }

    @Test
    fun aServerThatMovedIsRedirectedAndNothingIsSent() {
        answer = resolved(other, "id-1")
        val failure = assertIs<ServerResult.Failure>(call(session()))
        assertIs<MediaServerError.Redirected>(failure.error)
        assertEquals(0, sent)
    }

    @Test
    fun aBoundTokenIsNeverReboundToAnotherAddress() {
        gate.remember(session())
        answer = resolved(other, "id-1")
        val failure = assertIs<ServerResult.Failure>(call(session(address = other)))
        assertIs<MediaServerError.ServerMismatch>(failure.error)
        assertEquals(0, probes)
        assertEquals(0, sent)
    }

    @Test
    fun aSessionExpiredAnswerForgetsTheToken() {
        gate.remember(session())
        assertTrue(gate.isCleared(session()))
        call(session(), ServerResult.Failure(MediaServerError.SessionExpired()))
        assertFalse(gate.isCleared(session()))
    }

    @Test
    fun isClearedNeedsTheBindingAndSendsNothing() {
        assertFalse(gate.isCleared(session()))
        gate.remember(session())
        assertTrue(gate.isCleared(session()))
        gate.forget(session())
        assertFalse(gate.isCleared(session()))
        assertEquals(0, probes)
    }
}
