// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.CollectionPage
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.ItemPage
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.ResumePoint
import tv.stationbreak.core.model.SeriesInfo
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserItemState
import kotlin.time.Instant

/** A call that asks one adapter who a server is (`discover` or `trust`). */
private typealias Probe = suspend (MediaServer) -> ServerResult<ResolvedServer>

/**
 * The [MediaServer] the app uses: one adapter per [ServerKind], picked per call. A call that carries a [Session] or a
 * [StoredSession] goes to the adapter for that session's kind; the calls made before a session exists go to the
 * adapter for [selection]. A kind with no adapter fails with [MediaServerError.NotAMediaServer] and sends nothing to
 * any adapter, so a token never reaches the wrong type of server.
 */
@Suppress("TooManyFunctions") // The port's methods: one interface by decision (Granny's split is on hold).
class MediaServerRouter(
    private val adapters: Map<ServerKind, MediaServer>,
    private val selection: ServerKindSelection,
    /** Whether `discover` and `trust` find the server's adapter (see [detect]); off follows [selection]. */
    private val detectKind: Boolean = false,
) : MediaServer {
    private inline fun <T> via(
        kind: ServerKind,
        call: (MediaServer) -> ServerResult<T>,
    ): ServerResult<T> {
        val adapter = adapters[kind] ?: return ServerResult.Failure(MediaServerError.NotAMediaServer())
        return call(adapter)
    }

    /**
     * Detection (#1350): when asked for and more than one adapter is registered, the one that accepts the answer is the
     * server's kind, and the selection is set to it before this returns, so `connect`, `trust` and `signIn` follow.
     * Adapters are tried in [ServerKind] order (Jellyfin first); only `NotAMediaServer` moves on to the next, and any
     * other failure (no network, a bad certificate, an old version) is the answer. Off, or with one adapter,
     * nothing is detected: the call goes to the selected adapter alone.
     */
    private suspend fun detect(call: Probe): ServerResult<ResolvedServer> {
        if (!detectKind || adapters.size <= 1) return via(selection.kind) { call(it) }
        var answer: ServerResult<ResolvedServer> = ServerResult.Failure(MediaServerError.NotAMediaServer())
        for ((kind, adapter) in adapters.toSortedMap()) {
            answer = call(adapter)
            if (answer is ServerResult.Success) selection.kind = kind
            if (!(answer is ServerResult.Failure && answer.error is MediaServerError.NotAMediaServer)) break
        }
        return answer
    }

    override suspend fun discover(input: String) = detect { it.discover(input) }

    override suspend fun connect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ) = via(selection.kind) { it.connect(address, acknowledgement) }

    override suspend fun trust(
        input: String,
        pin: SpkiPin,
        kind: PinKind,
    ) = detect { it.trust(input, pin, kind) }

    override suspend fun signIn(request: SignInRequest): ServerResult<Session> {
        val result = via(selection.kind) { it.signIn(request) }
        // An adapter zero-fills the password itself; with none, the contract (wiped when the call ends) is kept here.
        if (adapters[selection.kind] == null) request.password.fill('\u0000')
        return result
    }

    override suspend fun resume(stored: StoredSession) = via(stored.kind) { it.resume(stored) }

    override val capabilities: ServerCapabilities
        get() = adapters[selection.kind]?.capabilities ?: ServerCapabilities(quickConnect = false)

    override fun quickConnect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): Flow<QuickConnectState> =
        adapters[selection.kind]?.quickConnect(address, acknowledgement)
            ?: flowOf(QuickConnectState.Failed(MediaServerError.NotAMediaServer()))

    override fun chooseServer(id: ServerId) {
        adapters[selection.kind]?.chooseServer(id)
    }

    override suspend fun revoke(session: Session) = via(session.kind) { it.revoke(session) }

    override suspend fun libraries(session: Session) = via(session.kind) { it.libraries(session) }

    override suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ) = via(session.kind) { it.existingLibraryIds(session, candidates) }

    override suspend fun items(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemPage> = via(session.kind) { it.items(session, library, startIndex, limit) }

    override suspend fun libraryItems(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = via(session.kind) { it.libraryItems(session, library, startIndex, limit, changedSince) }

    override suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = via(session.kind) { it.libraryItemIds(session, library, startIndex, limit) }

    override suspend fun playedItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = via(session.kind) { it.playedItemIds(session, library, startIndex, limit) }

    override suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ) = via(session.kind) { it.librarySeries(session, library, startIndex, limit, changedSince) }

    override suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = via(session.kind) { it.librarySeriesIds(session, library, startIndex, limit) }

    override suspend fun seriesById(
        session: Session,
        id: ItemId,
    ): ServerResult<SeriesInfo?> = via(session.kind) { it.seriesById(session, id) }

    override suspend fun collections(
        session: Session,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<CollectionPage> = via(session.kind) { it.collections(session, startIndex, limit, changedSince) }

    override suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = via(session.kind) { it.collectionIds(session, startIndex, limit) }

    override suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ) = via(session.kind) { it.seasonIds(session, startIndex, limit) }

    override suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ) = via(session.kind) { it.collectionMembers(session, collection, startIndex, limit) }

    override suspend fun playbackInfo(
        session: Session,
        item: ItemId,
        request: PlaybackRequest,
    ): ServerResult<PlaybackInfo> = via(session.kind) { it.playbackInfo(session, item, request) }

    override suspend fun stopEncoding(
        session: Session,
        playSession: PlaySessionId,
    ) = via(session.kind) { it.stopEncoding(session, playSession) }

    override suspend fun reportStart(
        session: Session,
        report: PlaybackReport,
    ) = via(session.kind) { it.reportStart(session, report) }

    override suspend fun reportProgress(
        session: Session,
        report: PlaybackReport,
    ) = via(session.kind) { it.reportProgress(session, report) }

    override suspend fun reportStopped(
        session: Session,
        report: PlaybackReport,
        failed: Boolean,
    ) = via(session.kind) { it.reportStopped(session, report, failed) }

    override suspend fun userData(
        session: Session,
        itemId: ItemId,
    ): ServerResult<UserItemState> = via(session.kind) { it.userData(session, itemId) }

    override suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ): ServerResult<ItemDetails> = via(session.kind) { it.itemDetails(session, itemId) }

    override suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ): ServerResult<ByteArray> = via(session.kind) { it.logo(session, logo, maxHeight) }

    override suspend fun poster(
        session: Session,
        itemId: ItemId,
        maxHeight: Int,
    ): ServerResult<ByteArray> = via(session.kind) { it.poster(session, itemId, maxHeight) }

    override suspend fun resumePoints(
        session: Session,
        limit: Int,
    ): ServerResult<List<ResumePoint>> = via(session.kind) { it.resumePoints(session, limit) }

    override suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ) = via(session.kind) { it.markPlayed(session, itemId) }
}

private val Session.kind: ServerKind get() = server.kind
