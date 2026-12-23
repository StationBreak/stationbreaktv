// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ServerChoice
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The PIN link and `resume` against a fake plex.tv (a local MockWebServer); every token is a random fake. */
@OptIn(SecretAccess::class)
class PlexSignInTest {
    private val tv = FakePlexTv()
    private val logged = CopyOnWriteArrayList<String>()
    private val userToken = fake("token")
    private val code = "ab12"

    // The read-only record of GET /api/v2/user (#1505): an integer id, and strings for the rest. Values invented.
    private val account = json("""{"id": 4242, "uuid": "u-1", "username": "sam", "title": "sam"}""")

    @AfterTest
    fun tearDown() = tv.close()

    // Real time, short limits: the HTTP calls are real threads, so a virtual clock would jump past them (the
    // defaults, 1 s and 5 minutes, are pinned in defaultsArePollOnceASecondForFiveMinutes).
    private val fast = PlexPinLimits(interval = 20.milliseconds, total = 600.milliseconds)

    private val secrets = MemorySecrets()
    private val serverRaw = fake("server")
    private val chosenAddress = ServerAddress(Scheme.Https, "chosen.example.net", 32400)
    private val chosen =
        PlexChosenServer(
            ServerInfo("Home", PlexIds.server("machine-1"), ServerVersion(1, 41, 3), ServerKind.Plex),
            chosenAddress,
            AccessToken(serverRaw),
            relayed = false,
        )
    private var found: ServerResult<List<PlexChosenServer>> = ServerResult.Success(listOf(chosen))
    private val discovered = CopyOnWriteArrayList<AccessToken>()
    private var hang = false

    private fun server(
        vararg interceptors: Interceptor,
        limits: PlexPinLimits = fast,
    ) = PlexMediaServer(
        PlexSignIn(PlexTvClient(tv.transport(*interceptors)), limits, { logged += it }, PlexUserTokens(secrets)) {
            discovered += it
            if (hang) awaitCancellation()
            found
        },
        noServerCalls(),
    )

    private fun pin(token: String? = null) =
        json("""{"id": 7, "code": "$code", "authToken": ${token?.let { "\"$it\"" }}, "clientIdentifier": "x"}""")

    /** Create answers a PIN, then each poll answers the next of [polls]; the last repeats. */
    private fun script(vararg polls: mockwebserver3.MockResponse) {
        var n = 0
        tv.reply = {
            val sent = tv.log.last()
            when {
                sent.method == "POST" -> pin()
                sent.url.encodedPath == "/api/v2/user" -> account
                else -> polls[minOf(n++, polls.lastIndex)]
            }
        }
    }

    @Test
    fun theCodeIsShownThenWaitingThenSignedInToTheServerWithItsOwnToken() =
        runBlocking {
            script(pin(), pin(), pin(userToken))
            val states = server().quickConnect(tv.address).toList()
            assertEquals(QuickConnectState.CodeIssued(code), states[0])
            assertEquals(QuickConnectState.Waiting, states[1])
            val signedIn = assertIs<QuickConnectState.SignedIn>(states[2])
            assertEquals(3, states.size)
            assertEquals(AccessToken(serverRaw), signedIn.session.token)
            assertEquals(ServerKind.Plex, signedIn.session.server.kind)
            assertEquals(listOf("POST", "GET", "GET", "GET", "GET"), tv.log.map { it.method })
            // The last plex.tv call asks who the account is, with the user token in its header alone.
            val who = tv.log.last()
            assertEquals("/api/v2/user", who.url.encodedPath)
            assertEquals(userToken, who.headers["X-Plex-Token"])
            assertFalse(userToken in who.url.toString())
        }

    private val other =
        PlexChosenServer(
            ServerInfo("Den", PlexIds.server("machine-2"), ServerVersion(1, 41, 3), ServerKind.Plex),
            ServerAddress(Scheme.Https, "other.example.net", 32400),
            AccessToken(fake("server-2")),
            relayed = false,
        )

    // Plays the user: answers a server picker with [answer] the moment it is shown.
    private suspend fun linkAnswering(answer: ServerId?): List<QuickConnectState> {
        script(pin(), pin(userToken))
        found = ServerResult.Success(listOf(chosen, other))
        val plex = server()
        return plex
            .quickConnect(tv.address)
            .onEach { if (it is QuickConnectState.ChooseServer && answer != null) plex.chooseServer(answer) }
            .toList()
    }

    @Test
    fun severalReachableServersAreOfferedAndTheChosenOneIsSignedInWithItsOwnRecord() =
        runBlocking {
            val states = linkAnswering(PlexIds.server("machine-2"))

            val offered = states.filterIsInstance<QuickConnectState.ChooseServer>().single()
            val home = ServerChoice(PlexIds.server("machine-1"), "Home")
            val names = listOf(home, ServerChoice(PlexIds.server("machine-2"), "Den"))
            assertEquals(names, offered.servers)
            val session = assertIs<QuickConnectState.SignedIn>(states.last()).session
            assertEquals(PlexIds.server("machine-2"), session.server.id)
            assertEquals(other.accessToken, session.token)
            val denKey = PlexUserTokens.keyFor(PlexIds.server("machine-2"), PlexIds.user("4242"))
            assertEquals(setOf(denKey), secrets.values.keys)
        }

    @Test
    fun aDiscoveryThatNeverAnswersIsATimeoutAndKeepsNoRecord() =
        runBlocking {
            script(pin(), pin(userToken))
            hang = true

            val last = server().quickConnect(tv.address).toList().last()

            assertEquals(QuickConnectState.Failed(MediaServerError.Timeout()), last)
            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun noAnswerToTheServerPickerIsExpiredAndKeepsNoRecord() =
        runBlocking {
            val states = linkAnswering(null)

            assertEquals(QuickConnectState.Expired, states.last())
            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun anAnswerNamingAServerThatWasNotOfferedIsIgnored() =
        runBlocking {
            val states = linkAnswering(ServerId("not-offered"))

            assertEquals(QuickConnectState.Expired, states.last())
            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun anAnswerWithNoSignInWaitingDoesNothing() {
        server().chooseServer(PlexIds.server("machine-1"))
        assertTrue(secrets.values.isEmpty())
    }

    @Test
    fun aPollThatSaysTheCodeIsGoneIsExpired() =
        runBlocking {
            script(pin(), status(404))
            val states = server().quickConnect(tv.address).toList()
            assertEquals(
                listOf(QuickConnectState.CodeIssued(code), QuickConnectState.Waiting, QuickConnectState.Expired),
                states,
            )
        }

    @Test
    fun anUnexpectedPollErrorKeepsWaitingUntilTheClaim() =
        runBlocking {
            script(status(500), status(503), json("not json"), pin(userToken))
            val states = server().quickConnect(tv.address).toList()
            assertEquals(QuickConnectState.Waiting, states[1])
            assertEquals(1, states.count { it == QuickConnectState.Waiting })
            assertTrue(states.last() is QuickConnectState.SignedIn)
        }

    @Test
    fun aPollThatKeepsFailingUntilTheLimitSaysFailedNotExpired() =
        runBlocking {
            script(status(503))
            val states = server().quickConnect(tv.address).toList()
            assertTrue(states.last() is QuickConnectState.Failed, "ended ${states.last()}")
        }

    @Test
    fun anUnclaimedPinExpiresAtTheLimit() =
        runBlocking {
            script(pin())
            val states = server().quickConnect(tv.address).toList()
            assertEquals(QuickConnectState.Expired, states.last())
            assertTrue(tv.log.size > 3, "polled ${tv.log.size} times")
        }

    @Test
    fun defaultsArePollOnceASecondForFiveMinutes() {
        assertEquals(PlexPinLimits(1.seconds, 5.minutes), PlexPinLimits())
    }

    @Test
    fun aFailureToCreateThePinFailsTheFlowWithNoPoll() =
        runBlocking {
            tv.reply = { status(500) }
            val states = server().quickConnect(tv.address).toList()
            assertEquals(listOf(QuickConnectState.Failed(MediaServerError.ServerError())), states)
            assertEquals(1, tv.log.size)
        }

    @Test
    fun cancellingTheCollectorSendsNothingMore() =
        runBlocking {
            script(pin())
            val slow = PlexPinLimits(20.milliseconds, 1.minutes)
            val job = launch { server(limits = slow).quickConnect(tv.address).collect { } }
            while (tv.log.size < 3) delay(10)
            job.cancelAndJoin()
            val sent = tv.log.size
            delay(200)
            assertEquals(sent, tv.log.size)
        }

    // The same server, as the account the sign-in is for (4242) and as a second account on it (kids PIN recovery).
    private val ownKey = PlexUserTokens.keyFor(PlexIds.server("machine-1"), PlexIds.user("4242"))
    private val otherKey = PlexUserTokens.keyFor(PlexIds.server("machine-1"), PlexIds.user("777"))
    private val userId = PlexIds.user("4242")

    private fun stored(): StoredSession {
        val token = AccessToken(serverRaw)
        return StoredSession(userId, token, PlexIds.server("machine-1"), chosenAddress, null, ServerKind.Plex)
    }

    private fun withUserToken() {
        secrets.values[ownKey] = userToken
    }

    @Test
    fun resumeKeepsTheServerTokenAndSendsOnlyTheUserTokenToTheUserEndpoint() =
        runBlocking {
            withUserToken()
            tv.reply = { json("{}") }
            val session = assertIs<ServerResult.Success<*>>(server().resume(stored())).value
            assertEquals(AccessToken(serverRaw), assertIs<Session>(session).token)
            assertEquals(
                "/api/v2/user",
                tv.log
                    .single()
                    .url.encodedPath,
            )
            assertEquals(userToken, tv.log.single().headers["X-Plex-Token"])
        }

    @Test
    fun resumeKeepsTheStoredUserServerAndAddressAndChecksTheTokenAtTheUserPath() =
        runBlocking {
            withUserToken()
            tv.reply = { json("{}") }
            val chosen = ServerAddress(Scheme.Https, "chosen.example.net", 32400)
            val token = AccessToken(serverRaw)
            val home = PlexIds.server("machine-1")
            val stored = StoredSession(PlexIds.user("4242"), token, home, chosen, null, ServerKind.Plex)

            val session = assertIs<Session>(assertIs<ServerResult.Success<*>>(server().resume(stored)).value)

            assertEquals(PlexIds.user("4242"), session.userId)
            assertEquals(PlexIds.server("machine-1"), session.server.id)
            assertEquals(chosen, session.address)
            assertEquals(listOf("/api/v2/user"), tv.log.map { it.url.encodedPath })
        }

    @Test
    fun resumeDiscardsOnlyAnInvalidToken() =
        runBlocking {
            withUserToken()
            tv.reply = { status(401) }
            assertEquals(ServerResult.Failure(MediaServerError.SessionExpired()), server().resume(stored()))
        }

    @Test
    fun resumeDoesNotDiscardOnAnythingElse() =
        runBlocking {
            withUserToken()
            for (reply in listOf(status(500), status(404), status(302))) {
                tv.reply = { reply }
                assertEquals(ServerResult.Failure(MediaServerError.Unknown()), server().resume(stored()))
            }
            val offline = Interceptor { throw IOException("offline") }
            val result = assertIs<ServerResult.Failure>(server(offline).resume(stored()))
            assertFalse(result.error is MediaServerError.SessionExpired)
            assertFalse(result.error is MediaServerError.ServerMismatch)
        }

    @Test
    fun aPasswordSignInIsNotSupportedSendsNothingAndWipesThePassword() =
        runBlocking {
            val password = "hunter2".toCharArray()
            val result = server().signIn(SignInRequest(PLEX_TV, "u", password, null))
            assertEquals(ServerResult.Failure(MediaServerError.NotSupported()), result)
            assertTrue(password.all { it == '\u0000' })
            assertEquals(0, tv.log.size)
        }

    @Test
    fun revokeSendsNothingAndReportsNotRevokedSoSignOutIsHonest() =
        runBlocking {
            val s =
                assertIs<QuickConnectState.SignedIn>(
                    run {
                        script(pin(userToken))
                        server().quickConnect(tv.address).toList().last()
                    },
                ).session
            assertEquals(setOf(ownKey), secrets.values.keys) // the record exists until sign-out clears it
            val before = tv.log.size
            assertEquals(ServerResult.Failure(MediaServerError.NotSupported()), server().revoke(s))
            assertEquals(before, tv.log.size)
            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun noTokenOrCodeReachesTheLogOrAnyState() =
        runBlocking {
            script(pin(), pin(userToken))
            val states = server().quickConnect(tv.address).toList()
            val shown = states.filterNot { it is QuickConnectState.SignedIn || it is QuickConnectState.CodeIssued }
            for (text in logged + shown.map { it.toString() }) {
                assertFalse(text.contains(userToken) || text.contains(code), "a secret reached: $text")
            }
            assertTrue(logged.isNotEmpty())
        }

    @Test
    fun theUserTokenIsKeptInItsOwnRecordAndOnlyDiscoveryGetsIt() =
        runBlocking {
            script(pin(userToken))
            server().quickConnect(tv.address).toList()

            assertEquals(mapOf(ownKey to userToken), secrets.values)
            assertEquals(listOf(AccessToken(userToken)), discovered)
        }

    @Test
    fun theSessionIsTheServersWithItsIdAddressAndNoUserToken() =
        runBlocking {
            script(pin(userToken))
            val last = server().quickConnect(tv.address).toList().last()
            val session = assertIs<QuickConnectState.SignedIn>(last).session

            assertEquals(chosen.info, session.server)
            assertEquals(chosenAddress, session.address)
            assertEquals(AccessToken(serverRaw), session.token)
            assertEquals(PlexIds.user("4242"), session.userId)
        }

    @Test
    fun theSessionIsForTheRealAccountIdAndAResumeKeepsIt() =
        runBlocking {
            script(pin(userToken))
            val last = server().quickConnect(tv.address).toList().last()
            val session = assertIs<QuickConnectState.SignedIn>(last).session
            val stored =
                StoredSession(session.userId, session.token, session.server.id, session.address, null, ServerKind.Plex)
            tv.reply = { json("{}") }

            val resumed = assertIs<Session>(assertIs<ServerResult.Success<*>>(server().resume(stored)).value)

            assertEquals(PlexIds.user("4242"), session.userId)
            assertEquals(PlexIds.user("4242"), resumed.userId)
            // The lineup (`LineupService.ownerOf`) takes an account only when both of its ids are canonical.
            assertTrue(CanonicalId.parseCanonicalOrNull(session.server.id.value) != null)
            assertTrue(CanonicalId.parseCanonicalOrNull(session.userId.value) != null)
        }

    @Test
    fun anAccountAnswerThatIsNotAPositiveIntegerIdFailsTheSignInAndKeepsNothing() =
        runBlocking {
            val answers =
                listOf("""{"id": 4242.5}""", """{"id": 0}""", """{"id": -3}""", """{"uuid": "u"}""", "{", "[]")
            for (bad in answers) {
                secrets.values.clear()
                tv.log.clear()
                tv.reply = {
                    val sent = tv.log.last()
                    when {
                        sent.method == "POST" -> pin()
                        sent.url.encodedPath == "/api/v2/user" -> json(bad)
                        else -> pin(userToken)
                    }
                }

                val last = server().quickConnect(tv.address).toList().last()

                assertEquals(QuickConnectState.Failed(MediaServerError.ServerError()), last, bad)
                assertTrue(secrets.values.isEmpty(), bad)
                assertTrue(discovered.isEmpty(), bad)
            }
        }

    @Test
    fun anAccountCallThatFailsFailsTheSignInBeforeAnyServerIsLookedUp() =
        runBlocking {
            tv.reply = {
                val sent = tv.log.last()
                when {
                    sent.method == "POST" -> pin()
                    sent.url.encodedPath == "/api/v2/user" -> status(500)
                    else -> pin(userToken)
                }
            }

            val last = server().quickConnect(tv.address).toList().last()

            assertIs<QuickConnectState.Failed>(last)
            assertTrue(secrets.values.isEmpty())
            assertTrue(discovered.isEmpty())
        }

    @Test
    fun noReachableServerFailsAndLeavesNoUserTokenRecord() =
        runBlocking {
            script(pin(userToken))
            found = ServerResult.Success(emptyList())

            val last = server().quickConnect(tv.address).toList().last()

            assertEquals(QuickConnectState.Failed(MediaServerError.NotAMediaServer()), last)
            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun aDiscoveryFailureIsTheFlowsFailureAndLeavesNoRecord() =
        runBlocking {
            script(pin(userToken))
            found = ServerResult.Failure(MediaServerError.SessionExpired())

            val last = server().quickConnect(tv.address).toList().last()

            assertEquals(QuickConnectState.Failed(MediaServerError.SessionExpired()), last)
            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun aStoreFaultOnSaveFailsTheFlowAndLeavesNoRecord() =
        runBlocking {
            script(pin(userToken))
            secrets.failing = true

            val last = server().quickConnect(tv.address).toList().last()

            assertEquals(QuickConnectState.Failed(MediaServerError.Unknown()), last)
        }

    @Test
    fun aFailedRelinkLeavesTheSignedInAccountsRecordAlone() =
        runBlocking {
            secrets.values[otherKey] = "the-signed-in-account"
            script(pin(userToken))
            found = ServerResult.Failure(MediaServerError.ConnectionRefused())

            server().quickConnect(tv.address).toList()

            assertEquals(mapOf(otherKey to "the-signed-in-account"), secrets.values)
        }

    @Test
    fun aRelinkThatFindsNoServerLeavesTheRecordAlone() =
        runBlocking {
            secrets.values[otherKey] = "the-signed-in-account"
            script(pin(userToken))
            found = ServerResult.Success(emptyList())

            server().quickConnect(tv.address).toList()

            assertEquals(mapOf(otherKey to "the-signed-in-account"), secrets.values)
        }

    @Test
    fun aRelinkAsTheSameAccountReplacesItsRecordAndLeavesNoneBehind() =
        runBlocking {
            script(pin(userToken))
            server().quickConnect(tv.address).toList()
            val second = fake("second-user-token")
            script(pin(second))
            // The re-link issues a new server token for the same server; the account is the same.
            val renewed = PlexChosenServer(chosen.info, chosenAddress, AccessToken(fake("second-server-token")), false)
            found = ServerResult.Success(listOf(renewed))

            server().quickConnect(tv.address).toList()

            assertEquals(mapOf(ownKey to second), secrets.values)
        }

    @Test
    fun aSecondAccountOnTheSameServerKeepsItsOwnRecordAndSignOutClearsOnlyOwn() =
        runBlocking {
            script(pin(userToken))
            val first = assertIs<QuickConnectState.SignedIn>(server().quickConnect(tv.address).toList().last()).session
            tv.reply = {
                val sent = tv.log.last()
                when {
                    sent.method == "POST" -> pin()
                    sent.url.encodedPath == "/api/v2/user" -> json("""{"id": 777}""")
                    else -> pin(fake("kids-user-token"))
                }
            }
            val second = assertIs<QuickConnectState.SignedIn>(server().quickConnect(tv.address).toList().last()).session

            assertEquals(setOf(ownKey, otherKey), secrets.values.keys)

            server().revoke(second)

            assertEquals(setOf(ownKey), secrets.values.keys)
            assertEquals(PlexIds.user("4242"), first.userId)
        }

    @Test
    fun twoSessionsOfTheSameAccountAndServerShareOneRecordAndRevokingEitherClearsIt() =
        runBlocking {
            script(pin(userToken))
            val first = assertIs<QuickConnectState.SignedIn>(server().quickConnect(tv.address).toList().last()).session
            server().quickConnect(tv.address).toList()

            assertEquals(setOf(ownKey), secrets.values.keys)

            server().revoke(first)

            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun aRelinkWhileSignedInKeepsTheFirstRecordAndRevokingOneSessionClearsOnlyItsOwn() =
        runBlocking {
            secrets.values[otherKey] = "the-signed-in-account"
            script(pin(userToken))
            val last = server().quickConnect(tv.address).toList().last()
            val relinked = assertIs<QuickConnectState.SignedIn>(last).session

            assertEquals(mapOf(otherKey to "the-signed-in-account", ownKey to userToken), secrets.values)

            server().revoke(relinked)

            assertEquals(mapOf(otherKey to "the-signed-in-account"), secrets.values)
        }

    @Test
    fun aFailedClearOnSignOutIsLoggedNotSilent() =
        runBlocking {
            val session = assertIs<QuickConnectState.SignedIn>(signedIn()).session
            secrets.failing = true

            server().revoke(session)

            assertTrue(logged.any { "not cleared" in it })
        }

    private suspend fun signedIn(): QuickConnectState {
        script(pin(userToken))
        return server().quickConnect(tv.address).toList().last()
    }

    @Test
    fun aSessionStoredWithPlexsOwnIdsIsASignInToRedoAndItsOldRecordIsRemoved() =
        runBlocking {
            // A build before #1602 stored the machine identifier and the account number as they are.
            val rawServer = ServerId("machine-1")
            val rawUser = UserId("4242")
            val legacyKey = PlexUserTokens.keyFor(rawServer, rawUser)
            secrets.values[legacyKey] = userToken
            val legacy = StoredSession(rawUser, AccessToken(serverRaw), rawServer, chosenAddress, null, ServerKind.Plex)

            assertEquals(ServerResult.Failure(MediaServerError.SessionExpired()), server().resume(legacy))

            assertEquals(emptyMap(), secrets.values)
            assertEquals(0, tv.log.size)
        }

    @Test
    fun resumeWithNoUserTokenOnRecordIsASignInToRedoAndSendsNothing() =
        runBlocking {
            assertEquals(ServerResult.Failure(MediaServerError.SessionExpired()), server().resume(stored()))
            assertEquals(0, tv.log.size)
        }

    @Test
    fun resumeWithAFaultyStoreDoesNotDiscardTheSession() =
        runBlocking {
            secrets.failing = true

            assertEquals(ServerResult.Failure(MediaServerError.Unknown()), server().resume(stored()))
            assertEquals(0, tv.log.size)
        }
}
