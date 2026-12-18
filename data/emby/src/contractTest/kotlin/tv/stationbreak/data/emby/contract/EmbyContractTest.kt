// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby.contract

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.LibraryItemsPage
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.data.emby.EmbyProbeChecks
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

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
class EmbyContractTest : EmbyContractBase() {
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

    /**
     * The lineup keeps an item only when its IDs are canonical and it has a runtime and a creation time (the checks of
     * `ScheduleInputs` in data:library). A real Emby numbers its items, so an adapter that handed the numbers on gave a
     * library with zero channels: some item must pass the same checks.
     */
    @Test
    fun someItemsOfTheLibrariesReachTheLineup() =
        withSession { server, session ->
            val libraries =
                (call { server.libraries(session) } as? ServerResult.Success)?.value ?: error("step 'libraries'")
            var ready = 0
            for (library in libraries) {
                assertTrue(isCanonical(library.id.value), "a library ID is canonical")
                val page = call { server.libraryItems(session, library, 0, PAGE, null) }
                assertIs<ServerResult.Success<LibraryItemsPage>>(page, "step 'libraryItems'")
                ready += page.value.items.count { lineupReady(it, library.id) }
            }
            assertTrue(ready > 0, "step 'lineup inputs': no item passes the lineup's checks")
        }

    private fun lineupReady(
        item: MediaItem,
        library: ItemId,
    ): Boolean =
        (item.kind == ItemKind.Movie || item.kind == ItemKind.Episode) &&
            isCanonical(item.id.value) &&
            isCanonical(library.value) &&
            (item.seriesId?.let { isCanonical(it.value) } ?: true) &&
            (item.runtime?.isPositive() == true) &&
            item.dateCreated != null

    private fun isCanonical(text: String): Boolean = CanonicalId.parseCanonicalOrNull(text) != null

    @Test
    fun nothingButOutcomesReachesTheAdapterLog() = withSession { _, _ -> assertLogIsOutcomesOnly() }

    private companion object {
        const val PAGE = 25
    }
}
