// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** A [MediaServer] that records the name of each call and answers each with a failure. */
private class RecordingServer(
    override val capabilities: ServerCapabilities,
) : MediaServer {
    val calls = mutableListOf<String>()

    /** What `discover` and `trust` answer; the default is a failure that says nothing about the server's type. */
    var identity: ServerResult<ResolvedServer>? = null
    private val unknown = ServerResult.Failure(MediaServerError.Unknown())

    private fun record(name: String) = unknown.also { calls += name }

    override suspend fun discover(input: String): ServerResult<ResolvedServer> {
        record("discover")
        return identity ?: unknown
    }

    override suspend fun connect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ) = record("connect")

    override suspend fun trust(
        input: String,
        pin: SpkiPin,
        kind: PinKind,
    ): ServerResult<ResolvedServer> {
        record("trust")
        return identity ?: unknown
    }

    override suspend fun signIn(request: SignInRequest) = record("signIn")

    override suspend fun resume(stored: StoredSession) = record("resume")

    override fun quickConnect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): Flow<QuickConnectState> {
        calls += "quickConnect"
        return flowOf(QuickConnectState.Denied)
    }

    override fun chooseServer(id: ServerId) {
        calls += "chooseServer"
    }

    override suspend fun revoke(session: Session) = record("revoke")

    override suspend fun libraries(session: Session) = record("libraries")

    override suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ) = record("existingLibraryIds")

    override suspend fun items(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = record("items")

    override suspend fun libraryItems(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: kotlin.time.Instant?,
    ) = record("libraryItems")

    override suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = record("libraryItemIds")

    override suspend fun playedItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = record("playedItemIds")

    override suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: kotlin.time.Instant?,
    ) = record("librarySeries")

    override suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = record("librarySeriesIds")

    override suspend fun seriesById(
        session: Session,
        id: ItemId,
    ) = record("seriesById")

    override suspend fun collections(
        session: Session,
        startIndex: Int,
        limit: Int,
        changedSince: kotlin.time.Instant?,
    ) = record("collections")

    override suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = record("collectionIds")

    override suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = record("seasonIds")

    override suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ) = record("collectionMembers")

    override suspend fun playbackInfo(
        session: Session,
        item: ItemId,
        request: PlaybackRequest,
    ) = record("playbackInfo")

    override suspend fun stopEncoding(
        session: Session,
        playSession: PlaySessionId,
    ) = record("stopEncoding")

    override suspend fun reportStart(
        session: Session,
        report: PlaybackReport,
    ) = record("reportStart")

    override suspend fun reportProgress(
        session: Session,
        report: PlaybackReport,
    ) = record("reportProgress")

    override suspend fun reportStopped(
        session: Session,
        report: PlaybackReport,
        failed: Boolean,
    ) = record("reportStopped")

    override suspend fun userData(
        session: Session,
        itemId: ItemId,
    ) = record("userData")

    override suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ) = record("itemDetails")

    override suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ) = record("logo")

    override suspend fun poster(
        session: Session,
        itemId: ItemId,
        maxHeight: Int,
    ) = record("poster")

    override suspend fun resumePoints(
        session: Session,
        limit: Int,
    ) = record("resumePoints")

    override suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ) = record("markPlayed")
}

class MediaServerRouterTest {
    private val address = ServerAddress(Scheme.Https, "media.example.com", 443)
    private val jellyfin = RecordingServer(ServerCapabilities(quickConnect = true))
    private val emby = RecordingServer(ServerCapabilities(quickConnect = false))
    private val selection = ServerKindSelection()
    private val router = MediaServerRouter(mapOf(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby), selection)

    private fun sessionOf(kind: ServerKind) =
        Session(
            UserId("u1"),
            AccessToken("tok"),
            ServerInfo("Home", ServerId("abc"), ServerVersion(12, 2, 0), kind),
            address,
            null,
            false,
        )

    private val library = Library(ItemId("lib"), "Films", LibraryKind.Movies)
    private val item = ItemId("i1")
    private val report = PlaybackReport(item, MediaSourceId("s1"), null, 3.seconds)
    private val request =
        PlaybackRequest(
            DeviceCapabilities(setOf("mp4"), emptyList(), setOf("aac"), emptySet(), 2),
            90.seconds,
            audioIndex = null,
            subtitleIndex = null,
            forceTranscode = false,
        )

    /** Every call that carries a session, by the name the recording fake gives it. */
    private val sessionCalls: List<Pair<String, suspend (Session) -> ServerResult<*>>> =
        listOf(
            "revoke" to { s -> router.revoke(s) },
            "libraries" to { s -> router.libraries(s) },
            "existingLibraryIds" to { s -> router.existingLibraryIds(s, setOf(item)) },
            "items" to { s -> router.items(s, library, 0, 1) },
            "libraryItems" to { s -> router.libraryItems(s, library, 0, 1, null) },
            "libraryItemIds" to { s -> router.libraryItemIds(s, library, 0, 1) },
            "playedItemIds" to { s -> router.playedItemIds(s, library, 0, 1) },
            "librarySeries" to { s -> router.librarySeries(s, library, 0, 1, null) },
            "librarySeriesIds" to { s -> router.librarySeriesIds(s, library, 0, 1) },
            "seriesById" to { s -> router.seriesById(s, item) },
            "collections" to { s -> router.collections(s, 0, 1, null) },
            "collectionIds" to { s -> router.collectionIds(s, 0, 1) },
            "seasonIds" to { s -> router.seasonIds(s, 0, 1) },
            "collectionMembers" to { s -> router.collectionMembers(s, item, 0, 1) },
            "playbackInfo" to { s -> router.playbackInfo(s, item, request) },
            "stopEncoding" to { s -> router.stopEncoding(s, PlaySessionId("p1")) },
            "reportStart" to { s -> router.reportStart(s, report) },
            "reportProgress" to { s -> router.reportProgress(s, report) },
            "reportStopped" to { s -> router.reportStopped(s, report, false) },
            "userData" to { s -> router.userData(s, item) },
            "itemDetails" to { s -> router.itemDetails(s, item) },
            "logo" to { s -> router.logo(s, ItemLogo(item, "t"), 100) },
            "poster" to { s -> router.poster(s, item, 100) },
            "resumePoints" to { s -> router.resumePoints(s, 10) },
            "markPlayed" to { s -> router.markPlayed(s, item) },
        )

    /** Every call made before a session exists: they follow the selection. */
    private val selectionCalls: List<Pair<String, suspend () -> ServerResult<*>>> =
        listOf(
            "discover" to { router.discover("media.example.com") },
            "connect" to { router.connect(address, null) },
            "trust" to { router.trust("media.example.com", SpkiPin(ByteArray(32)), PinKind.Leaf) },
            "signIn" to { router.signIn(SignInRequest(address, "u", "pw".toCharArray(), null)) },
        )

    private fun assertOnly(
        adapter: RecordingServer,
        name: String,
    ) {
        assertEquals(listOf(name), adapter.calls)
        assertEquals(emptyList<String>(), (listOf(jellyfin, emby) - adapter).flatMap { it.calls })
    }

    @Test
    fun everySessionCallGoesToTheAdapterOfTheSessionsKind() {
        for ((name, call) in sessionCalls) {
            for ((kind, adapter) in listOf(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby)) {
                jellyfin.calls.clear()
                emby.calls.clear()
                runBlocking { call(sessionOf(kind)) }
                assertOnly(adapter, name)
            }
        }
    }

    @Test
    fun aSessionCallIgnoresTheSelection() {
        selection.kind = ServerKind.Emby
        runBlocking { router.libraries(sessionOf(ServerKind.Jellyfin)) }
        assertOnly(jellyfin, "libraries")
    }

    @Test
    fun resumeGoesByTheStoredSessionsKind() {
        for ((kind, adapter) in listOf(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby)) {
            jellyfin.calls.clear()
            emby.calls.clear()
            val stored = StoredSession(UserId("u1"), AccessToken("tok"), ServerId("abc"), address, null, kind)
            runBlocking { router.resume(stored) }
            assertOnly(adapter, "resume")
        }
    }

    @Test
    fun callsBeforeASessionFollowTheSelection() {
        for ((name, call) in selectionCalls) {
            for ((kind, adapter) in listOf(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby)) {
                jellyfin.calls.clear()
                emby.calls.clear()
                selection.kind = kind
                runBlocking { call() }
                assertOnly(adapter, name)
            }
        }
    }

    @Test
    fun quickConnectFollowsTheSelection() {
        for ((kind, adapter) in listOf(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby)) {
            jellyfin.calls.clear()
            emby.calls.clear()
            selection.kind = kind
            assertEquals(listOf(QuickConnectState.Denied), runBlocking { router.quickConnect(address).toList() })
            assertOnly(adapter, "quickConnect")
        }
    }

    @Test
    fun theSelectionStartsAsJellyfin() {
        assertEquals(ServerKind.Jellyfin, ServerKindSelection().kind)
        runBlocking { router.discover("x") }
        assertOnly(jellyfin, "discover")
    }

    @Test
    fun capabilitiesFollowTheSelectedKind() {
        assertEquals(jellyfin.capabilities, router.capabilities)
        selection.kind = ServerKind.Emby
        assertEquals(emby.capabilities, router.capabilities)
    }

    @Test
    fun aKindWithNoAdapterFailsEverySessionCallAndSendsNothingAnywhere() {
        val plex = sessionOf(ServerKind.Plex)
        for ((name, call) in sessionCalls) {
            val result = runBlocking { call(plex) }
            assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), result, name)
        }
        val stored = StoredSession(UserId("u1"), AccessToken("tok"), ServerId("abc"), address, null, ServerKind.Plex)
        assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), runBlocking { router.resume(stored) })
        assertEquals(emptyList<String>(), jellyfin.calls + emby.calls)
    }

    @Test
    fun aSelectedKindWithNoAdapterFailsEveryPreSessionCallAndSendsNothingAnywhere() {
        selection.kind = ServerKind.Plex
        for ((name, call) in selectionCalls) {
            assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), runBlocking { call() }, name)
        }
        val states = runBlocking { router.quickConnect(address).toList() }
        assertEquals(listOf<QuickConnectState>(QuickConnectState.Failed(MediaServerError.NotAMediaServer())), states)
        assertEquals(ServerCapabilities(quickConnect = false), router.capabilities)
        assertEquals(emptyList<String>(), jellyfin.calls + emby.calls)
    }

    @Test
    fun aPasswordIsWipedWhenNoAdapterTakesIt() {
        selection.kind = ServerKind.Plex
        val password = "pw".toCharArray()
        runBlocking { router.signIn(SignInRequest(address, "u", password, null)) }
        assertTrue(password.all { it == '\u0000' })
    }

    // Detection (#1350): off unless asked for; Jellyfin is asked first, and only "not a media server" moves on.
    private val embyInfo = ServerInfo("Home", ServerId("abc"), ServerVersion(4, 8, 0), ServerKind.Emby)
    private val resolved = ServerResult.Success(ResolvedServer(address, embyInfo))
    private val notOne = ServerResult.Failure(MediaServerError.NotAMediaServer())
    private val detecting =
        MediaServerRouter(mapOf(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby), selection, detectKind = true)

    @Test
    fun anEmbyAnswerSelectsEmbyAndTheCallsAfterItFollow() {
        jellyfin.identity = notOne
        emby.identity = resolved
        assertEquals(resolved, runBlocking { detecting.discover("media.example.com") })
        assertEquals(ServerKind.Emby, selection.kind)
        jellyfin.calls.clear()
        emby.calls.clear()
        runBlocking { detecting.connect(address, null) }
        runBlocking { detecting.signIn(SignInRequest(address, "u", "pw".toCharArray(), null)) }
        assertEquals(listOf("connect", "signIn"), emby.calls)
        assertEquals(emptyList<String>(), jellyfin.calls)
    }

    @Test
    fun aJellyfinAnswerSelectsJellyfinAndEmbyIsNeverAsked() {
        selection.kind = ServerKind.Emby
        jellyfin.identity = resolved
        runBlocking { detecting.discover("media.example.com") }
        assertEquals(ServerKind.Jellyfin, selection.kind)
        assertEquals(emptyList<String>(), emby.calls)
    }

    @Test
    fun whenNeitherAcceptsItIsNotAMediaServerAndTheSelectionStays() {
        jellyfin.identity = notOne
        emby.identity = notOne
        assertEquals(notOne, runBlocking { detecting.discover("media.example.com") })
        assertEquals(ServerKind.Jellyfin, selection.kind)
        assertEquals(listOf("discover"), jellyfin.calls)
        assertEquals(listOf("discover"), emby.calls)
    }

    @Test
    fun anyOtherFailureEndsDetectionWithoutAskingTheNextAdapter() {
        val timeout = ServerResult.Failure(MediaServerError.Timeout())
        jellyfin.identity = timeout
        assertEquals(timeout, runBlocking { detecting.discover("media.example.com") })
        assertEquals(emptyList<String>(), emby.calls)
    }

    @Test
    fun trustDetectsTheSameWay() {
        jellyfin.identity = notOne
        emby.identity = resolved
        runBlocking { detecting.trust("media.example.com", SpkiPin(ByteArray(32)), PinKind.Leaf) }
        assertEquals(ServerKind.Emby, selection.kind)
    }

    @Test
    fun withDetectionOffDiscoverAsksOnlyTheSelectedAdapter() {
        emby.identity = resolved
        runBlocking { router.discover("media.example.com") }
        assertOnly(jellyfin, "discover")
        assertEquals(ServerKind.Jellyfin, selection.kind)
    }

    @Test
    fun withOnlyJellyfinRegisteredDetectionNeverAsksAnythingElse() {
        val only = MediaServerRouter(mapOf(ServerKind.Jellyfin to jellyfin), selection, detectKind = true)
        runBlocking { only.discover("media.example.com") }
        assertOnly(jellyfin, "discover")
    }

    @Test
    fun theUsersServerChoiceGoesToTheSelectedAdapterOnly() {
        selection.kind = ServerKind.Emby

        router.chooseServer(ServerId("abc"))

        assertEquals(listOf("chooseServer"), emby.calls)
        assertEquals(emptyList(), jellyfin.calls)
    }
}
