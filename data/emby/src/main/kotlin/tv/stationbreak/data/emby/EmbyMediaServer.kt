// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Interceptor
import tv.stationbreak.core.domain.CleartextGate
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerCapabilities
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.logName
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.AddressParser
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.MediaClientSource
import tv.stationbreak.data.net.ProbeTimeouts
import tv.stationbreak.data.net.SchemeResolver
import tv.stationbreak.data.net.trust.PinRegistry
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The Emby adapter (#43). It has: the credential-free probe (`discover`, `connect`,
 * `trust`), password sign-in, `resume`, `revoke`, the library reads (views, items, series), playback (`playbackInfo`,
 * `stopEncoding`, the media client) and check-ins. Quick Connect, which Emby
 * does not have, fails with [MediaServerError.NotAMediaServer] and touches no network. Registered unless the
 * `stationbreak.emby` flag is turned off (on by default in debug, benchmark and release builds).
 *
 * It takes the app's base client as an [HttpClientSource] and derives its own variants, so one trust configuration
 * covers everything. The probe follows the redirects [RedirectPolicy] allows; every credentialed call is on a client
 * that follows none, sets the credential headers itself per call, keeps no cookies and puts no credential in a URL.
 * The shape and every security rule mirror `JellyfinMediaServer` in data:jellyfin; what was copied is noted on each
 * class so a later PR can move it into data:net. It is also the media client ([mediaCallFactory]): the player's
 * requests carry the session's token as a header, to the session's own server only.
 *
 * One instance per process: it remembers which tokens it issued or confirmed.
 */
@Suppress("TooManyFunctions") // The port's methods: one interface by decision (as MediaServerRouter).
class EmbyMediaServer internal constructor(
    source: HttpClientSource,
    private val pins: PinRegistry,
    identity: ClientIdentity,
    private val deviceIds: DeviceIdProvider,
    private val log: AdapterLog,
    tuning: EmbyTuning,
) : MediaServer,
    MediaClientSource {
    constructor(
        source: HttpClientSource,
        pins: PinRegistry,
        identity: ClientIdentity,
        deviceIds: DeviceIdProvider,
        log: AdapterLog,
    ) : this(source, pins, identity, deviceIds, log, EmbyTuning())

    private val notYet = ServerResult.Failure(MediaServerError.NotAMediaServer())

    private val probe = EmbyProbe(source, tuning.timeouts, tuning.testInterceptors)
    private val schemes = SchemeResolver(probe)
    private val clients =
        ClientFactory(source, EmbyAuthInterceptor(EmbyAuthHeaders(identity)), tuning.timeouts, tuning.testInterceptors)
    private val transport = EmbyTransport(clients, deviceIds)
    private val calls = EmbyAuthorizedCall(transport, probe, log)
    private val catalog = EmbyLibrary(calls)
    private val reports = EmbyReports(calls)
    private val details = EmbyDetails(calls)
    private val playback = EmbyPlayback(calls, deviceIds)
    private val authenticator = EmbyAuthenticator(probe, transport, calls, log)
    private val revokeTimeout = tuning.revokeTimeout

    override val capabilities = ServerCapabilities(quickConnect = false)

    override fun mediaCallFactory(currentSession: () -> Session?): Call.Factory =
        EmbyMediaCallFactory(clients, calls, deviceIds, currentSession)

    override suspend fun discover(input: String): ServerResult<ResolvedServer> =
        when (val parsed = AddressParser.parse(input)) {
            is ServerResult.Success -> schemes.discover(parsed.value)
            is ServerResult.Failure -> parsed
        }

    override suspend fun connect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<ResolvedServer> =
        CleartextGate.check(address, acknowledgement)?.let { ServerResult.Failure(it) } ?: probe.probe(address)

    override suspend fun trust(
        input: String,
        pin: SpkiPin,
        kind: PinKind,
    ): ServerResult<ResolvedServer> =
        when (val parsed = AddressParser.parse(input)) {
            is ServerResult.Success -> trustAt(parsed.value.explicit ?: parsed.value.at(Scheme.Https), pin, kind)
            is ServerResult.Failure -> parsed
        }

    // Mirrors JellyfinMediaServer.trustAt: a pin is never made over cleartext, and a failure puts things back.
    private suspend fun trustAt(
        address: ServerAddress,
        pin: SpkiPin,
        kind: PinKind,
    ): ServerResult<ResolvedServer> {
        if (address.scheme != Scheme.Https) return ServerResult.Failure(MediaServerError.InvalidAddress())
        val previous = pins.pinnedTo(address)
        pins.pin(address, pin, kind)
        var kept = false
        try {
            val result = probe.probe(address)
            kept = result is ServerResult.Success
            return result
        } finally {
            if (!kept) previous?.let { (spki, was) -> pins.pin(address, spki, was) } ?: pins.unpin(address)
        }
    }

    override suspend fun signIn(request: SignInRequest): ServerResult<Session> =
        try {
            authenticator.signIn(request)
        } finally {
            request.password.fill('\u0000')
        }

    override suspend fun resume(stored: StoredSession): ServerResult<Session> = authenticator.resume(stored)

    override fun quickConnect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): Flow<QuickConnectState> = flowOf(QuickConnectState.Failed(notYet.error))

    /** `POST /emby/Sessions/Logout` within a short limit. A failure is returned, never thrown; the token is dropped. */
    override suspend fun revoke(session: Session): ServerResult<Unit> {
        val answer =
            withTimeoutOrNull(revokeTimeout) {
                calls.send(session, EmbyEndpoint.post("Sessions", "Logout")).map { }
            } ?: ServerResult.Failure(MediaServerError.Timeout())
        // A 401 means the server no longer knows the token: it is as dead as a revoke would make it.
        val expired = answer is ServerResult.Failure && answer.error is MediaServerError.SessionExpired
        val result = if (expired) ServerResult.Success(Unit) else answer
        // Whatever the server said, the user signed out: the token is not to be attached again.
        calls.forget(session)
        log.log(
            when (result) {
                is ServerResult.Success -> if (expired) "revoke ok (already rejected)" else "revoke ok"
                is ServerResult.Failure -> "revoke failed: ${result.error.javaClass.logName()}"
            },
        )
        return result
    }

    override suspend fun libraries(session: Session) = catalog.libraries(session)

    override suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ) = catalog.existingLibraryIds(session, candidates)

    override suspend fun items(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = catalog.items(session, library, startIndex, limit)

    override suspend fun libraryItems(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = catalog.libraryItems(session, library, startIndex, limit, changedSince)

    override suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = catalog.libraryItemIds(session, library, startIndex, limit)

    override suspend fun playedItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = catalog.playedItemIds(session, library, startIndex, limit)

    override suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = catalog.librarySeries(session, library, startIndex, limit, changedSince)

    override suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ) = catalog.librarySeriesIds(session, library, startIndex, limit)

    override suspend fun seriesById(
        session: Session,
        id: ItemId,
    ) = catalog.seriesById(session, id)

    override suspend fun collections(
        session: Session,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = catalog.collections(session, startIndex, limit, changedSince)

    override suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = catalog.collectionIds(session, startIndex, limit)

    override suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = catalog.seasonIds(session, startIndex, limit)

    override suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ) = catalog.collectionMembers(session, collection, startIndex, limit)

    override suspend fun playbackInfo(
        session: Session,
        item: ItemId,
        request: PlaybackRequest,
    ) = playback.playbackInfo(session, item, request)

    override suspend fun stopEncoding(
        session: Session,
        playSession: PlaySessionId,
    ) = playback.stopEncoding(session, playSession)

    override suspend fun reportStart(
        session: Session,
        report: PlaybackReport,
    ) = reports.start(session, report)

    override suspend fun reportProgress(
        session: Session,
        report: PlaybackReport,
    ) = reports.progress(session, report)

    override suspend fun reportStopped(
        session: Session,
        report: PlaybackReport,
        failed: Boolean,
    ) = reports.stopped(session, report, failed)

    override suspend fun userData(
        session: Session,
        itemId: ItemId,
    ) = details.userData(session, itemId)

    override suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ) = details.itemDetails(session, itemId)

    override suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ) = details.logo(session, logo, maxHeight)

    override suspend fun poster(
        session: Session,
        itemId: ItemId,
        maxHeight: Int,
    ) = details.poster(session, itemId, maxHeight)

    override suspend fun resumePoints(
        session: Session,
        limit: Int,
    ) = details.resumePoints(session, limit)

    override suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ) = details.markPlayed(session, itemId)
}

/** Test seams and limits: the call timeouts, interceptors to observe or fail calls, and the short logout limit. */
internal data class EmbyTuning(
    val timeouts: ProbeTimeouts = ProbeTimeouts(),
    val testInterceptors: List<Interceptor> = emptyList(),
    val revokeTimeout: Duration = 5.seconds,
)
