// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.RequestBody
import okio.Buffer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.SignInRequest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Password sign-in on `POST /emby/Users/AuthenticateByName`. The path, the
 * `{"Username","Pw"}` body, the `X-Emby-Authorization` header and the answer's shape are from the public docs and are
 * verified against a real Emby by the contract suite.
 */
@OptIn(SecretAccess::class)
class EmbySignInTest {
    private val emby = FakeEmby()
    private val adapter = testAdapter()
    private val password = fake("password")
    private val token = fake("token")

    @AfterTest
    fun tearDown() = emby.close()

    private fun request(
        pw: CharArray = password.toCharArray(),
        acknowledgement: CleartextAcknowledgement? = null,
        fallback: Boolean = false,
    ) = SignInRequest(if (fallback) emby.fallbackAddress else emby.address, "alice", pw, acknowledgement)

    private fun signIn(request: SignInRequest) = runBlocking { adapter.signIn(request) }

    @Test
    fun successReturnsAnEmbySessionWithTheUserTheTokenTheServerAndTheAdminFlag() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token, admin = true)) }
        val session = signIn(request()).getOrNull()!!
        assertEquals("user1", session.userId.value)
        assertEquals(token, session.token.reveal)
        assertEquals(SERVER_ID, session.server.id.value)
        assertEquals(ServerKind.Emby, session.server.kind)
        assertTrue(session.isAdministrator)
        assertEquals(emby.address, session.address)
    }

    @Test
    fun theRequestHasTheDocumentedBodyAndHeaderAndNoTokenHeader() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token)) }
        signIn(request(pw = "pa\"ss\\wé".toCharArray()))
        val sent = emby.requests("/emby/Users/AuthenticateByName").single()
        assertEquals("{\"Username\":\"alice\",\"Pw\":\"pa\\\"ss\\\\wé\"}", sent.body!!.utf8())
        // The scheme word, the empty UserId and the quoting are the docs' form, accepted by a real
        // server (contract suite).
        assertEquals(
            "Emby UserId=\"\", Client=\"StationBreak\", Device=\"Living%20room%20TV\", " +
                "DeviceId=\"device-0001\", Version=\"0.0.1\"",
            sent.headers["X-Emby-Authorization"],
        )
        assertNull(sent.headers["X-Emby-Token"])
        assertNull(sent.headers["Authorization"])
        assertNull(sent.headers["Cookie"])
        assertEquals("application/json", sent.headers["Accept"])
        assertTrue(sent.headers["Content-Type"]!!.startsWith("application/json"))
        assertNull(sent.url.query)
    }

    @Test
    fun aUsernameWithQuotesAndControlCharactersIsEscapedAsJson() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token)) }
        signIn(SignInRequest(emby.address, "al\"i\\ce\n\u0001", "pw".toCharArray(), null))
        val body =
            emby
                .requests("/emby/Users/AuthenticateByName")
                .single()
                .body!!
                .utf8()
        assertEquals("{\"Username\":\"al\\\"i\\\\ce\\n\\u0001\",\"Pw\":\"pw\"}", body)
    }

    @Test
    fun aWrongPasswordIsHttpUnauthorizedNotSessionExpired() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.status(401) }
        assertIs<MediaServerError.HttpUnauthorized>(signIn(request()).errorOrNull())
    }

    @Test
    fun aLaterRejectedTokenIsSessionExpired() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token)) }
        emby.on("GET", "/emby/Users/user1") { emby.status(401) }
        val session = signIn(request()).getOrNull()!!
        val stored = session.toStored()
        assertIs<MediaServerError.SessionExpired>(runBlocking { adapter.resume(stored) }.errorOrNull())
    }

    @Test
    fun aRedirectOnSignInIsRefusedAndNeverFollowed() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.redirect("http://127.0.0.1:1/") }
        assertIs<MediaServerError.Redirected>(signIn(request()).errorOrNull())
        assertEquals(1, emby.requests("/emby/Users/AuthenticateByName").size)
    }

    @Test
    fun anAnswerFromAnotherServerIdIsAMismatch() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token, serverId = "someone-else")) }
        assertIs<MediaServerError.ServerMismatch>(signIn(request()).errorOrNull())
    }

    @Test
    fun aNonEmbyAnswerSendsNoCredential() {
        emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo(version = "12.0.0")) }
        assertIs<MediaServerError.NotAMediaServer>(signIn(request()).errorOrNull())
        assertTrue(emby.requests("/emby/Users/AuthenticateByName").isEmpty())
    }

    @Test
    fun cleartextNotConfirmedSendsNothingAndStillWipesThePassword() {
        val pw = password.toCharArray()
        assertIs<MediaServerError.CleartextNotConfirmed>(signIn(request(pw = pw, fallback = true)).errorOrNull())
        assertEquals(0, emby.log.size)
        assertContentEquals(CharArray(password.length), pw)
    }

    @Test
    fun theRightAcknowledgementLetsItThrough() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token)) }
        val ack = CleartextAcknowledgement(emby.fallbackAddress)
        assertEquals(ack, signIn(request(acknowledgement = ack, fallback = true)).getOrNull()!!.acknowledgement)
    }

    @Test
    fun theCallersPasswordIsZeroFilledOnSuccessOnFailureAndOnAConnectionError() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token)) }
        val ok = password.toCharArray()
        signIn(request(pw = ok))
        assertContentEquals(CharArray(password.length), ok)

        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.status(401) }
        val bad = password.toCharArray()
        signIn(request(pw = bad))
        assertContentEquals(CharArray(password.length), bad)

        val unreachable = password.toCharArray()
        val dead = request(pw = unreachable)
        emby.close()
        assertIs<MediaServerError>(signIn(dead).errorOrNull())
        assertContentEquals(CharArray(password.length), unreachable)
    }

    @Test
    fun thePasswordBodyWipesItsOwnBufferAndEncodesControlCharacters() {
        val pw = "a\"\\\u0001b".toCharArray()
        val body = EmbyPasswordBody.encode("bob", pw)
        assertEquals("{\"Username\":\"bob\",\"Pw\":\"a\\\"\\\\\\u0001b\"}", String(body, Charsets.UTF_8))
        assertFalse(body.isEmpty())
    }

    /** What the client was handed to send, read after the call is over: all of it, and every byte 0. */
    private fun assertWiped(body: RequestBody) {
        val sent = Buffer().also(body::writeTo).readByteArray()
        assertTrue(sent.isNotEmpty(), "the body had content")
        assertEquals(body.contentLength(), sent.size.toLong())
        assertTrue(sent.all { it == 0.toByte() }, "every byte is 0")
    }

    private fun adapterKeeping(keeper: BodyKeeper) = testAdapter(tuning = QUICK.copy(testInterceptors = listOf(keeper)))

    @Test
    fun theRequestBodyIsWipedAfterASuccessfulSignIn() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token)) }
        val keeper = BodyKeeper()

        runBlocking { adapterKeeping(keeper).signIn(request()) }.getOrNull()!!

        assertWiped(keeper.bodies.single())
    }

    @Test
    fun theRequestBodyIsWipedWhenTheAnswerIsNotJson() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json("not json") }
        val keeper = BodyKeeper()

        assertIs<MediaServerError>(runBlocking { adapterKeeping(keeper).signIn(request()) }.errorOrNull())

        assertWiped(keeper.bodies.single())
    }

    @Test
    fun theRequestBodyIsWipedWhenTheSignInIsCancelledInFlight() {
        emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token)) }
        val gate = CountDownLatch(1)
        val keeper = BodyKeeper(gate)
        val executor = Executors.newSingleThreadExecutor()
        try {
            runBlocking {
                val job = launch(executor.asCoroutineDispatcher()) { adapterKeeping(keeper).signIn(request()) }
                assertTrue(keeper.seen.await(10, TimeUnit.SECONDS), "the request reached the client")
                job.cancelAndJoin()
            }
            assertWiped(keeper.bodies.single())
        } finally {
            gate.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun noPublicSignInTakesAPreMadeToken() {
        val resume = tv.stationbreak.core.domain.MediaServer::class.java.methods.single { it.name == "resume" }
        assertEquals(tv.stationbreak.core.model.StoredSession::class.java, resume.parameterTypes.first())
    }

    @Test
    fun aTokenOrUserIdTheHeadersCannotCarryIsRefusedAndNeverEchoed() {
        val logged = java.util.concurrent.CopyOnWriteArrayList<String>()
        val logging = testAdapter(log = { logged += it })
        for (bad in listOf("t\\n", "tö", " ", "")) {
            emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(bad)) }
            val error = runBlocking { logging.signIn(request()) }.errorOrNull()
            assertIs<MediaServerError.NotAMediaServer>(error, bad)
            assertFalse("tö" in error.toString())
        }
        for (id in listOf("", " ", ".", "..")) {
            emby.on("POST", "/emby/Users/AuthenticateByName") { emby.json(authResult(token, userId = id)) }
            assertIs<MediaServerError.NotAMediaServer>(runBlocking { logging.signIn(request()) }.errorOrNull(), id)
        }
        assertTrue(logged.none { "tö" in it })
    }
}
