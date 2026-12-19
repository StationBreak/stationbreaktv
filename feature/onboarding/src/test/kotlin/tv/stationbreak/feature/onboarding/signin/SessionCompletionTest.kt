// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.signin

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemoryLibrarySetup
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.InMemoryServerSettings
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId

class SessionCompletionTest {
    private val server = FakeMediaServer()
    private val handOff = SignedInHandOff()
    private val completion =
        SessionCompletion(
            SessionRepository(InMemorySecretStore(), server),
            handOff,
            InMemoryLibrarySetup(InMemoryServerSettings()),
        )
    private val address = ServerAddress(Scheme.Https, "jellyfin.example.test", 443)
    private val info = ServerInfo("Home", ServerId("srv1"), ServerVersion(12, 2, 0))
    private val session = Session(UserId("u"), AccessToken("dummy-token-0001"), info, address, null, false)

    @Test
    fun aWantedSessionIsHandedOn() =
        runTest {
            assertNotNull(completion.complete(session, { true }, "sam"))
            assertEquals(session, handOff.peek()?.session)
        }

    @Test
    fun anUnwantedSessionIsSignedOutWithoutRunningTheExtraSave() =
        runTest {
            var ran = false
            val result = completion.complete(session, { false }, null) { true.also { ran = true } }

            assertNull(result)
            assertFalse(ran)
            assertEquals(listOf(session), server.revokeCalls)
            assertNull(handOff.peek())
        }

    @Test
    fun anExtraSaveThatFailsSignsTheSessionOutAndHandsNothingOn() =
        runTest {
            assertNull(completion.complete(session, { true }, null) { false })

            assertEquals(listOf(session), server.revokeCalls)
            assertNull(handOff.peek())
        }
}
