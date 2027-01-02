// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import okhttp3.Call
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.domain.ServerCapabilities
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.AddressParser
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.MediaClientSource
import tv.stationbreak.data.net.ProbeTimeouts
import tv.stationbreak.data.net.SchemeResolver
import kotlin.time.Instant

/**
 * The Plex adapter. The plex.tv PIN link is `quickConnect` (it ends in the chosen server), `signIn` is not supported,
 * `revoke` reports not revoked (no server call), and the reads, `playbackInfo` and `stopEncoding` go to the chosen
 * server. `discover` (the Connect screen's Test) asks `/identity` with no credentials; `connect` and `trust` fail with
 * [MediaServerError.NotAMediaServer] and touch no network. It is
 * registered unless the `stationbreak.plex` flag is turned off (on by default in debug, benchmark and release builds).
 */
@Suppress("TooManyFunctions") // The port's methods: one interface by decision (as MediaServerRouter).
class PlexMediaServer internal constructor(
    private val signInFlow: PlexSignIn,
    private val calls: PlexAuthorizedCall,
    private val mediaCalls: ((() -> Session?) -> Call.Factory)? = null,
    identity: AddressProbe? = null,
) : MediaServer,
    MediaClientSource {
    private constructor(wiring: PlexWiring) : this(wiring.signIn, wiring.calls, wiring.mediaCalls, wiring.identity)

    // The address check behind the Connect screen's Test (#1604); with none wired, Test finds no Plex server.
    private val schemes = identity?.let(::SchemeResolver)

    constructor(
        source: HttpClientSource,
        identity: ClientIdentity,
        deviceIds: DeviceIdProvider,
        log: AdapterLog,
        secrets: SecretStore,
    ) : this(wire(source, PlexAuthInterceptor(identity), deviceIds, log, secrets))

    /** The player's media client: its requests carry the session's server token to its own server only. */
    override fun mediaCallFactory(currentSession: () -> Session?): Call.Factory =
        checkNotNull(mediaCalls) { "no media client wired" }(currentSession)

    private val notYet = ServerResult.Failure(MediaServerError.NotAMediaServer())

    // Every read goes through the authorized call layer: the session's own address, its server token, one refresh.
    private fun senderFor(session: Session) = PlexSessionSender(calls, session)

    private fun libraryClient(session: Session) = PlexLibraryClient(senderFor(session))

    private fun itemsClient(session: Session) = PlexItemsClient(senderFor(session))

    private fun seasonClient(session: Session): PlexSeasonIds {
        val sender = senderFor(session)
        return PlexSeasonIds(PlexLibraryClient(sender), PlexListing(sender))
    }

    // Only a Plex session may use the Plex reads: anything else is not a Plex server's, and nothing is sent.
    private suspend fun <T> onPlex(
        session: Session,
        read: suspend () -> ServerResult<T>,
    ): ServerResult<T> {
        if (session.server.kind != ServerKind.Plex) return ServerResult.Failure(MediaServerError.NotAMediaServer())
        return read()
    }

    override val capabilities = ServerCapabilities(quickConnect = true)

    // Test on an address: a real Plex `/identity` answer is a Plex server (no credentials sent), and the screen then
    // points to Sign in with Plex. Anything else is not one. Nothing is signed in or saved here.
    override suspend fun discover(input: String): ServerResult<ResolvedServer> =
        when (val parsed = AddressParser.parse(input)) {
            is ServerResult.Success -> schemes?.discover(parsed.value) ?: notYet
            is ServerResult.Failure -> parsed
        }

    override suspend fun connect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ) = notYet

    override suspend fun trust(
        input: String,
        pin: SpkiPin,
        kind: PinKind,
    ) = notYet

    // No password sign-in on Plex (ADR-0036 section 2); the buffer is wiped as the port says.
    override suspend fun signIn(request: SignInRequest): ServerResult<Session> {
        request.password.fill('\u0000')
        return ServerResult.Failure(MediaServerError.NotSupported())
    }

    override suspend fun resume(stored: StoredSession) = signInFlow.resume(stored)

    override fun quickConnect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): Flow<QuickConnectState> =
        // plex.tv is fixed: the address and acknowledgement are unused. The sign-in flow has checked the server the
        // viewer chose (identity, at its address), so the new session is bound without another probe.
        signInFlow.run().onEach { if (it is QuickConnectState.SignedIn) calls.remember(it.session) }

    override fun chooseServer(id: ServerId) = signInFlow.choose(id)

    // No server-side revoke yet: plex.tv's device sign-out call is "to verify" (ADR-0036 s2, tracked in #1520), so
    // none is sent and the user token stays valid at plex.tv until the user removes the device there. Failure (not
    // Success) is the honest answer: SessionRepository.signOut still clears the token on this TV, and the sign-out
    // screen then says the server could not be told, instead of claiming a revoke that did not happen.
    // The user token record on this TV goes either way (it is local).
    override suspend fun revoke(session: Session): ServerResult<Unit> {
        calls.forget(session)
        signInFlow.forget(session)
        return ServerResult.Failure(MediaServerError.NotSupported())
    }

    override suspend fun libraries(session: Session): ServerResult<List<Library>> =
        onPlex(session) {
            libraryClient(session).libraries(session.token)
        }

    override suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ) = onPlex(session) { libraryClient(session).existingLibraryIds(session.token, candidates) }

    override suspend fun items(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = onPlex(session) { itemsClient(session).items(session.token, library, startIndex, limit) }

    override suspend fun libraryItems(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = onPlex(session) {
        itemsClient(session).libraryItems(session.token, library, startIndex, limit, changedSince)
    }

    override suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = onPlex(session) { itemsClient(session).libraryItemIds(session.token, library, startIndex, limit) }

    override suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = onPlex(session) {
        itemsClient(session).librarySeries(session.token, library, startIndex, limit, changedSince)
    }

    override suspend fun playedItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = onPlex(session) { itemsClient(session).playedItemIds(session.token, library, startIndex, limit) }

    override suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = onPlex(session) { itemsClient(session).librarySeriesIds(session.token, library, startIndex, limit) }

    override suspend fun seriesById(
        session: Session,
        id: ItemId,
    ) = onPlex(session) { itemsClient(session).seriesById(session.token, id) }

    private fun collectionsFor(session: Session): PlexCollections {
        val sender = senderFor(session)
        return PlexCollections(PlexListing(sender), PlexLibraryClient(sender))
    }

    override suspend fun collections(
        session: Session,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = onPlex(session) { collectionsFor(session).collections(session.token, startIndex, limit, changedSince) }

    override suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = onPlex(session) { collectionsFor(session).collectionIds(session.token, startIndex, limit) }

    override suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = onPlex(session) { seasonClient(session).seasonIds(session.token, startIndex, limit) }

    override suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ) = onPlex(session) { collectionsFor(session).members(session.token, collection, startIndex, limit) }

    override suspend fun playbackInfo(
        session: Session,
        item: ItemId,
        request: PlaybackRequest,
    ) = onPlex(session) {
        PlexPlayback(senderFor(session), session.address).playbackInfo(session.token, item, request)
    }

    override suspend fun stopEncoding(
        session: Session,
        playSession: PlaySessionId,
    ) = onPlex(session) { PlexPlayback(senderFor(session), session.address).stopEncoding(session.token, playSession) }

    // The duration of the one item being played (deliberately single-item), kept between calls; the client itself is
    // built per call, for its session.
    private val durations = PlexDurationMemo()

    private fun reportsFor(session: Session) = PlexReports(senderFor(session), session.address, durations)

    override suspend fun reportStart(
        session: Session,
        report: PlaybackReport,
    ) = onPlex(session) { reportsFor(session).start(session.token, report) }

    override suspend fun reportProgress(
        session: Session,
        report: PlaybackReport,
    ) = onPlex(session) { reportsFor(session).progress(session.token, report) }

    override suspend fun reportStopped(
        session: Session,
        report: PlaybackReport,
        failed: Boolean,
    ) = onPlex(session) { reportsFor(session).stopped(session.token, report) }

    override suspend fun userData(
        session: Session,
        itemId: ItemId,
    ) = onPlex(session) { reportsFor(session).userData(session.token, itemId) }

    override suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ) = onPlex(session) { PlexDetails(senderFor(session)).itemDetails(session.token, itemId) }

    // The server's own image: Plex's scaling (the photo transcoder) is not verified, so maxHeight is not used.
    override suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ) = onPlex(session) { PlexDetails(senderFor(session)).logo(session.token, logo) }

    override suspend fun poster(
        session: Session,
        itemId: ItemId,
        maxHeight: Int,
    ) = onPlex(session) { PlexDetails(senderFor(session)).poster(session.token, itemId) }

    override suspend fun resumePoints(
        session: Session,
        limit: Int,
    ) = onPlex(session) { reportsFor(session).resumePoints(session.token, limit) }

    override suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ) = onPlex(session) { reportsFor(session).markPlayed(session.token, itemId) }
}

/** What the production adapter is built from: the PIN link and the token-bearing server calls. */
internal class PlexWiring(
    val signIn: PlexSignIn,
    val calls: PlexAuthorizedCall,
    val mediaCalls: (() -> Session?) -> Call.Factory,
    val identity: AddressProbe,
)

// The production wiring: plex.tv (PIN, user check) and clients.plex.tv (resources) over one client factory; each
// connection of a server is probed credential-free, and the chosen server's calls go to its address only.
private fun wire(
    source: HttpClientSource,
    auth: PlexAuthInterceptor,
    deviceIds: DeviceIdProvider,
    log: AdapterLog,
    secrets: SecretStore,
): PlexWiring {
    val clients = ClientFactory(source, auth, ProbeTimeouts())
    val discovery = PlexDiscovery(PlexResourcesClient.https(clients, deviceIds), PlexIdentityProbe(source))
    val discover: suspend (AccessToken) -> ServerResult<List<PlexChosenServer>> = { discovery.discover(it) }
    val tokens = PlexUserTokens(secrets)
    val tv = PlexTvClient(PlexTransport.https(clients, deviceIds))
    val calls =
        PlexAuthorizedCall(
            { address -> PlexTransport(clients, deviceIds, address) },
            PlexIdentityProbe(source),
            log,
            PlexServerRefresher(tokens, discover),
        )
    val media = { session: () -> Session? -> PlexMediaCallFactory(clients, calls, deviceIds, session) }
    return PlexWiring(PlexSignIn(tv, PlexPinLimits(), log, tokens, discover), calls, media, PlexIdentityProbe(source))
}
