// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby.contract

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.data.emby.EmbyMediaServer
import tv.stationbreak.data.emby.EmbyProbeChecks
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.trust.PinRegistry
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration

/**
 * The contract suite: the Emby adapter against a real, running Emby (the hosted test server, `EMBY_CONTRACT_URL`),
 * with the demo account from `EMBY_CONTRACT_USER` and `EMBY_CONTRACT_PASSWORD`. It runs on demand
 * (`./gradlew :data:emby:contractTest`); `check` compiles it and never runs it. Without the three variables every case
 * is skipped, and the task fails on a skip. Messages carry a step name only: never a request, body, password or token
 * (ADR-0009), and no case prints the login.
 *
 * It covers what the adapter implements today (probe, sign-in, resume, libraries and item paging, playback info and
 * the header-only stream read, revoke). Each case
 * uses a fresh adapter and device id. Every case that signs in revokes its token at the end.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmbyContractTest {
    private val url = System.getenv("EMBY_CONTRACT_URL").orEmpty()
    private val user = System.getenv("EMBY_CONTRACT_USER").orEmpty()
    private val password = System.getenv("EMBY_CONTRACT_PASSWORD").orEmpty()
    private val identity = ClientIdentity("StationBreak", "Contract test", "0.0.0")
    private val logged = CopyOnWriteArrayList<String>()

    @BeforeAll
    fun configured() {
        val set = url.isNotBlank() && user.isNotBlank() && password.isNotBlank()
        assumeTrue(set, "EMBY_CONTRACT_* is not set")
    }

    private fun adapter() =
        EmbyMediaServer(
            HttpClientSource { OkHttpClient() },
            PinRegistry.NONE,
            identity,
            DeviceIdProvider { UUID.randomUUID().toString() },
            AdapterLog { logged += it },
        )

    private fun <T> call(block: suspend () -> T): T = runBlocking { block() }

    private fun resolve(server: EmbyMediaServer): ResolvedServer =
        (call { server.discover(url) } as? ServerResult.Success)?.value ?: error("step 'discover' failed")

    private fun signIn(
        server: EmbyMediaServer,
        resolved: ResolvedServer,
        word: String = password,
    ): ServerResult<Session> = call { server.signIn(SignInRequest(resolved.address, user, word.toCharArray(), null)) }

    private fun <T> withSession(block: (EmbyMediaServer, Session) -> T): T {
        val server = adapter()
        val session = (signIn(server, resolve(server)) as? ServerResult.Success)?.value ?: error("step 'signIn' failed")
        try {
            return block(server, session)
        } finally {
            call { server.revoke(session) }
        }
    }

    @Test
    fun theServerIsAnEmbyAtOrAboveTheMinimumVersion() {
        val server = resolve(adapter()).server
        assertEquals(ServerKind.Emby, server.kind)
        assertTrue(server.id.value.isNotBlank(), "server id")
        assertTrue(server.version >= EmbyProbeChecks.MIN_VERSION, "version floor")
    }

    @Test
    fun aWrongPasswordIsRefusedWithoutASession() {
        val server = adapter()
        val result = signIn(server, resolve(server), word = "not-the-password-${UUID.randomUUID()}")
        assertIs<ServerResult.Failure>(result, "step 'signIn with a wrong password'")
        assertTrue(result.error is MediaServerError.HttpUnauthorized, "a wrong password is not refused as unauthorized")
    }

    @Test
    fun signInResumeAndRevokeEndToEnd() {
        val server = adapter()
        val resolved = resolve(server)
        val session = (signIn(server, resolved) as? ServerResult.Success)?.value ?: error("step 'signIn' failed")
        assertEquals(ServerKind.Emby, session.server.kind)
        val stored =
            StoredSession(session.userId, session.token, session.server.id, session.address, null, ServerKind.Emby)
        val resumed = call { server.resume(stored) }
        assertIs<ServerResult.Success<Session>>(resumed, "step 'resume'")
        assertEquals(session.userId, resumed.value.userId)
        assertIs<ServerResult.Success<Unit>>(call { server.revoke(session) }, "step 'revoke'")
        // A revoked token is dead: a fresh adapter (it has never seen the token) is told so.
        assertIs<MediaServerError.SessionExpired>(
            (call { adapter().resume(stored) } as? ServerResult.Failure)?.error,
            "step 'resume after revoke'",
        )
    }

    @Test
    fun librariesAndTheirItemsPage() =
        withSession { server, session ->
            val libraries =
                (call { server.libraries(session) } as? ServerResult.Success)?.value ?: error("step 'libraries'")
            assertTrue(libraries.isNotEmpty(), "the demo has libraries")
            val ids = call { server.existingLibraryIds(session, libraries.map { it.id }.toSet()) }
            val wanted = libraries.map { it.id }.toSet()
            assertEquals(wanted, (ids as ServerResult.Success).value, "step 'existingLibraryIds'")
            val library = libraries.first()
            val page = (call { server.libraryItems(session, library, 0, PAGE, null) } as? ServerResult.Success)?.value
            assertTrue(page != null && page.items.isNotEmpty() && page.items.size <= PAGE, "step 'libraryItems'")
            val idPage = (call { server.libraryItemIds(session, library, 0, PAGE) } as? ServerResult.Success)?.value
            assertTrue(idPage != null && idPage.ids.isNotEmpty() && idPage.ids.size <= PAGE, "step 'libraryItemIds'")
        }

    @Test
    fun aMovieAndAnEpisodeGivePlaybackInfoAndTheHeaderAloneReadsTheirStream() =
        withSession { server, session ->
            val libraries = (call { server.libraries(session) } as ServerResult.Success).value
            val items =
                libraries.flatMap { library ->
                    (call { server.libraryItems(session, library, 0, PAGE, null) } as? ServerResult.Success)
                        ?.value
                        ?.items
                        .orEmpty()
                }
            val playable = listOf(ItemKind.Movie, ItemKind.Episode).mapNotNull { kind -> items.firstOrNull { it.kind == kind } }
            assertTrue(playable.isNotEmpty(), "the demo has a movie or an episode")
            val request = PlaybackRequest(CAPABILITIES, Duration.ZERO, null, null, forceTranscode = false)
            val media = server.mediaCallFactory { session }
            playable.forEach { item ->
                val info =
                    (call { server.playbackInfo(session, item.id, request) } as? ServerResult.Success)?.value
                        ?: error("step 'playbackInfo ${item.kind}'")
                assertTrue(info.sources.isNotEmpty() && info.playSessionId != null, "sources and a play session")
                val source = info.sources.first()
                val master = info.streams.hls(source, null, null, CAPABILITIES, forceTranscode = false)
                media.newCall(Request.Builder().url(master).build()).execute().use {
                    assertEquals(200, it.code, "step 'master playlist ${item.kind}'")
                    assertTrue(it.body.string().startsWith("#EXTM3U"), "a playlist")
                }
                assertIs<ServerResult.Success<Unit>>(
                    call { server.stopEncoding(session, info.playSessionId!!) },
                    "step 'stopEncoding'",
                )
            }
        }

    @Test
    fun nothingButOutcomesReachesTheAdapterLog() =
        withSession { _, _ ->
            val text = logged.joinToString("\n")
            assertFalse(password in text, "password in the log")
            assertTrue(logged.all { OUTCOME.matches(it) }, "a log line that is not an outcome")
        }

    private companion object {
        const val PAGE = 25
        val CAPABILITIES = DeviceCapabilities(setOf("mp4"), emptyList(), setOf("aac"), emptySet(), 2)
        val OUTCOME = Regex("^[A-Za-z ]+ (ok|failed: \\w+)( \\(.*\\))?$")
    }
}
