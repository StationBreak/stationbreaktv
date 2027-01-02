// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.CollectionMemberPage
import tv.stationbreak.core.model.CollectionPage
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.ItemPage
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryItemsPage
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.ResumePoint
import tv.stationbreak.core.model.SeriesInfo
import tv.stationbreak.core.model.SeriesPage
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserItemState
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A server found at [address], and what it said about itself. [resolvedByFallback] is true when the address was
 * chosen by falling back from `https` to `http` rather than typed that way, so the UI can show it differently. It is
 * the address's own flag, so it travels with the address wherever that is stored.
 */
data class ResolvedServer(
    val address: ServerAddress,
    val server: ServerInfo,
) {
    val resolvedByFallback: Boolean get() = address.viaFallback
}

/**
 * The port to a media server (ADR-0005). Only domain types cross it: no SDK or OkHttp type, no `Throwable` and no
 * URL in an error. Methods return a [ServerResult] and don't throw for server problems; cancellation is the one
 * exception and propagates as usual.
 *
 * Constraint for requests that are not API calls (images, streams; who supplies their `Authorization` is open until
 * F0.5/F1.x): the header goes on the shared client, never into a URL or query string, because URLs leak through proxy
 * logs, history and diagnostics.
 */
@Suppress("TooManyFunctions") // One port by decision (Granny's split of it is on hold).
interface MediaServer {
    /**
     * How far the server's clock is ahead of this device's (the server's `Date` header minus the device's own time
     * when the answer arrived), as of the latest answer. Null when that answer had no usable `Date` header, or none
     * has come: never a reason to fail anything. A sync reads it to tell a device clock that is wrong from one that is
     * right; the history purge uses it (#269).
     */
    val serverClockOffset: Duration? get() = null

    /**
     * Turns whatever the user typed into a verified Jellyfin 12 server, or says why not. With no scheme in [input] it
     * tries `https` first and falls back to `http` only when the server refused, was unreachable, or answered a TLS
     * hello in plain text; an explicit scheme is honoured exactly. Setup only: afterwards use [connect]. The probe
     * carries no credentials of any kind.
     */
    suspend fun discover(input: String): ServerResult<ResolvedServer>

    /**
     * Probes [address] on its own scheme and never downgrades it. The result's address differs from [address] only
     * when the server redirected `http` to `https` on the same host, port and subpath. Cleartext to an address that
     * needs confirmation ([ServerAddress.cleartextNeedsConfirmation]) needs [acknowledgement] built from exactly
     * that address, otherwise this returns [MediaServerError.CleartextNotConfirmed] without sending anything.
     */
    suspend fun connect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement? = null,
    ): ServerResult<ResolvedServer>

    /**
     * Trusts exactly [pin] for the `https` address [input] names (`https` unless the input says otherwise, and the
     * typed or default port), then probes that address afresh, credential-free, on the client that now trusts it.
     * [pin] is the SPKI a failed handshake carried (`CertificateEvidence.spki`), never one fetched again. On success
     * the pin stays in force for every later request to that exact scheme, host and port, and the result's address is
     * the one to store with it. On any failure, including a different certificate than [pin]
     * (`TlsCertificateChanged`), or when the caller is cancelled, the pin is removed again. An `http` [input] or one
     * that isn't an address is `InvalidAddress`: a pin is never made over cleartext. [kind] says whether [pin] is the
     * leaf's (a self-signed certificate) or a private CA's (`CertificateEvidence.authority`, #223).
     */
    suspend fun trust(
        input: String,
        pin: SpkiPin,
        kind: PinKind = PinKind.Leaf,
    ): ServerResult<ResolvedServer>

    /**
     * Signs in with a password (R19, R20). The server is probed first (credential-free), and the credentials go only to
     * the address that probe ended at, so a session's address may differ from the request's by an adopted
     * `http` to `https` redirect. Cleartext that needs confirmation and has none returns `CleartextNotConfirmed`
     * with nothing sent. A bad password is `HttpUnauthorized`, a locked user `HttpForbidden`, a redirect on the
     * credentialed call `Redirected`. The password is zero-filled when the call ends, whatever the outcome.
     */
    suspend fun signIn(request: SignInRequest): ServerResult<Session>

    /**
     * Turns a [stored] session back into a [Session] if the server it came from still accepts it: probes the stored
     * address first, and a different server ID returns `ServerMismatch` before the token is sent anywhere (R1). A
     * revoked token is `SessionExpired`. This is the only way to use a token the adapter didn't issue in this run.
     */
    suspend fun resume(stored: StoredSession): ServerResult<Session>

    /** What this server can do beyond the common core, so a caller can offer or hide a feature before trying it. */
    val capabilities: ServerCapabilities

    /**
     * A Quick Connect sign-in as a flow of [QuickConnectState]. Collecting starts it; cancelling the collector stops
     * it and sends nothing more. Ends in `SignedIn`, `Expired`, `Denied` or `Failed` (`QuickConnectDisabled` means
     * offer a password instead). A server without [ServerCapabilities.quickConnect] keeps this default, which fails
     * at once with `QuickConnectDisabled`.
     */
    fun quickConnect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement? = null,
    ): Flow<QuickConnectState> = flowOf(QuickConnectState.Failed(MediaServerError.QuickConnectDisabled()))

    /**
     * Answers a [QuickConnectState.ChooseServer] with one of the offered servers. With no sign-in waiting for it, or
     * for an id that was not offered, nothing happens. Only an adapter that emits `ChooseServer` implements it.
     */
    fun chooseServer(id: ServerId) {}

    /**
     * Asks the server to forget [session]'s token (`POST /Sessions/Logout`) with a short timeout. A failure here means
     * the token is orphaned on the server until this device signs in again; it never means the TV still holds it.
     * Callers clear the stored session first ([SessionRepository.signOut]).
     */
    suspend fun revoke(session: Session): ServerResult<Unit>

    /**
     * The video-capable libraries the user can see (`GET /UserViews`): movies, TV shows, mixed content, home videos and
     * music videos. Playlists, collections, music and anything else are left out. A library the user hid from the
     * server's home screen is listed too (`includeHidden`, spec 26): hiding it there is a display setting, not a reason
     * to drop it from the channels, and a listing that left it out would read as the library going missing.
     */
    suspend fun libraries(session: Session): ServerResult<List<Library>>

    /**
     * Which of the library IDs in [candidates] still exist and are reachable for the signed-in user, whatever their
     * kind or the user's display settings (hidden or grouped views). It asks about the IDs themselves, not the user's
     * list of views, so it answers one question only: whether a chosen library is gone. It is not a list to pick
     * libraries from. Jellyfin still answers for a library folder the user has lost access to, so that case reads as
     * existing (the contract suite pins it).
     */
    suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ): ServerResult<Set<ItemId>>

    /**
     * One page of [library]'s direct children, from [startIndex] (at least 0) with at most [limit] items (1 to
     * [MAX_PAGE_SIZE]). The total count is the whole library's, so a caller can page. Throws
     * [IllegalArgumentException] for a bad [startIndex] or [limit]: that is a bug in the caller, not a server problem.
     */
    suspend fun items(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemPage>

    /**
     * One page of every video item under [library], at any depth (movies, episodes, videos and music videos; not
     * series, seasons or folders), for the library cache. The items carry the fields the cache needs and come in a
     * stable, total order (by name, ties broken by the server on ID). For a library that doesn't change, paging by
     * [startIndex] therefore neither skips nor repeats an item. A library that changes mid-walk can shift offsets: that
     * is the sync's job, not this call's (a changed-since pass from the walk's start minus a margin, ID
     * reconciliation, and upserts that are idempotent). [limit] is 1 to [MAX_PAGE_SIZE]. The total count is asked for,
     * and returned, on the first page ([startIndex] 0) only; a first page the server answers without one fails as a
     * [MediaServerError.ServerError].
     *
     * With [changedSince] the call returns only items the server saved at or after that UTC moment
     * (`MinDateLastSaved`). Throws [IllegalArgumentException] for a bad [startIndex] or [limit]: that is a bug in the
     * caller, not a server problem.
     */
    suspend fun libraryItems(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant? = null,
    ): ServerResult<LibraryItemsPage>

    /**
     * One page of the IDs of the same items [libraryItems] returns, with nothing else, for finding what the server no
     * longer has. Paging and the total count work as for [libraryItems], and the argument rules are the same.
     */
    suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage>

    /**
     * One page of the IDs of the items [libraryItemIds] lists that the signed-in user has played, with nothing else
     * (#95: the watched policy). Paging, the stable order, the total count on the first page only and the argument
     * rules are those of [libraryItemIds]. A server answers this for the signed-in user alone, so the result differs
     * between accounts; it is never read from a cached item.
     */
    suspend fun playedItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage>

    /**
     * One page of the series under [library], at any depth, for the library cache (spec 10): each with its name, its
     * official rating (exactly as the server sends it, or null), and its genres and tags. Paging, the stable order, the
     * total count on the first page only, [changedSince] (`MinDateLastSaved`) and the argument rules are those of
     * [libraryItems], which still leaves series out. Throws [IllegalArgumentException] for a bad [startIndex] or
     * [limit].
     */
    suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant? = null,
    ): ServerResult<SeriesPage>

    /**
     * One page of the IDs of the series [librarySeries] returns, with nothing else, for finding the series the server
     * no longer has. Paging and the total count work as for [libraryItemIds], and the argument rules are the same.
     */
    suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage>

    /**
     * One series read directly by its [id], or null when the server has no such series (a missing item, or one that is
     * not a series). The server's series lists can leave a series out when it holds the same show twice (two series
     * items with one provider id), yet still answers for it by id, so this finds a series that episodes reference and
     * [librarySeries] never returns. Only a failure to ask or to read the answer is an error.
     */
    suspend fun seriesById(
        session: Session,
        id: ItemId,
    ): ServerResult<SeriesInfo?>

    /**
     * One page of the collections (BoxSets) the signed-in account can see, with no library (`Recursive=true` and
     * `IncludeItemTypes=BoxSet`), for the library cache (spec 10). Paging, the stable order, the total count on the
     * first page only, [changedSince] (`MinDateLastSaved`: a BoxSet whose members changed is returned, because that
     * bumps the BoxSet) and the argument rules are those of [libraryItems]. Throws [IllegalArgumentException] for a bad
     * [startIndex] or [limit].
     */
    suspend fun collections(
        session: Session,
        startIndex: Int,
        limit: Int,
        changedSince: Instant? = null,
    ): ServerResult<CollectionPage>

    /**
     * One page of the IDs of the collections [collections] returns, with nothing else, for finding the collections the
     * server no longer has. Paging and the total count work as for [libraryItemIds], and the argument rules are the
     * same.
     */
    suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage>

    /**
     * One page of the IDs of every season the account can see, in any library, with nothing else, for finding the
     * seasons the server no longer has (a deleted season is never tombstoned, so a collection member that is one can
     * only be found gone this way). Paging and the total count work as for [libraryItemIds], and the argument rules
     * are the same.
     */
    suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage>

    /**
     * One page of the direct members of [collection] (`ParentId`, never recursive: a recursive call would flatten
     * nested collections), each as its ID and kind. Images and user data are not asked for. Paging, the stable order,
     * the total count on the first page only and the argument rules are those of [libraryItems]. Throws
     * [IllegalArgumentException] for a bad [startIndex] or [limit].
     */
    suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ): ServerResult<CollectionMemberPage>

    /**
     * Asks how [item] can be played on a device with [request]'s capabilities, starting at [PlaybackRequest.start]. A
     * null [PlaybackRequest.audioIndex] or [PlaybackRequest.subtitleIndex] means the server applies the user's
     * preferences. The result has the media sources with their streams, the play session to report under, and a URL
     * builder. No URL, path or key the server supplied is passed on (R2).
     */
    suspend fun playbackInfo(
        session: Session,
        item: ItemId,
        request: PlaybackRequest,
    ): ServerResult<PlaybackInfo>

    /** Tells the server to stop the transcode it runs for [playSession] and free its files. */
    suspend fun stopEncoding(
        session: Session,
        playSession: PlaySessionId,
    ): ServerResult<Unit>

    /** Tells the server playback of [report]'s item began (`POST /Sessions/Playing`). */
    suspend fun reportStart(
        session: Session,
        report: PlaybackReport,
    ): ServerResult<Unit>

    /** Tells the server how far playback has got (`POST /Sessions/Playing/Progress`). */
    suspend fun reportProgress(
        session: Session,
        report: PlaybackReport,
    ): ServerResult<Unit>

    /**
     * Tells the server playback ended at [report]'s position (`POST /Sessions/Playing/Stopped`), which is what stores a
     * resume point. [failed] marks an end caused by an error; it is sent on this call only.
     */
    suspend fun reportStopped(
        session: Session,
        report: PlaybackReport,
        failed: Boolean = false,
    ): ServerResult<Unit>

    /** The signed-in user's resume position and played flag for [itemId] (`GET /UserItems/{itemId}/UserData`). */
    suspend fun userData(
        session: Session,
        itemId: ItemId,
    ): ServerResult<UserItemState>

    /**
     * The overview, year, genres, runtime, parental rating, scores, logo and media summary of [itemId] for the
     * signed-in user (`GET /Items/{itemId}`), fetched when a screen asks, in one call. The text is untrusted server
     * input: the adapter strips markup, control and direction characters and caps the lengths before it crosses the
     * port, and drops a number outside its range or an image tag that is not a short run of safe characters.
     */
    suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ): ServerResult<ItemDetails>

    /**
     * The image of [logo] as the signed-in user, scaled by the server to at most [maxHeight] pixels tall
     * (`GET /Items/{owner}/Images/Logo?tag=&maxHeight=`). The bytes are untrusted: the adapter answers at most
     * [MAX_LOGO_BYTES] of them and never an answer that is not an image, and the caller decodes them with bounds of its
     * own. The request carries the session's token like every other call; the bytes, the URL and the tag are never
     * logged.
     */
    suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ): ServerResult<ByteArray>

    /**
     * The poster of [itemId] as the signed-in user, at most [maxHeight] pixels tall where the server can scale: its
     * primary image, else its thumb, else its backdrop, the first the server has (Jellyfin and Emby `GET
     * /Items/{itemId}/Images/{Primary,Thumb,Backdrop}`; Plex `thumb`, then `art`). No image at all is [MediaServerError.NotFound].
     * The bytes are untrusted, as for [logo], and nothing of the request is logged.
     */
    suspend fun poster(
        session: Session,
        itemId: ItemId,
        maxHeight: Int,
    ): ServerResult<ByteArray>

    /**
     * The titles the signed-in user has started and not finished, most recently watched first, at most [limit]
     * (Jellyfin `GET /UserItems/Resume`, Emby `GET /Users/{id}/Items/Resume`, Plex `GET /library/onDeck` with a view
     * offset). An episode is reported as its series. The list differs between accounts and is never cached.
     */
    suspend fun resumePoints(
        session: Session,
        limit: Int,
    ): ServerResult<List<ResumePoint>>

    /** Marks [itemId] played for the signed-in user (`POST /UserPlayedItems/{itemId}`). */
    suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ): ServerResult<Unit>

    companion object {
        /** The most items one [items] call may ask for, so an answer stays well inside the adapter's size limit. */
        const val MAX_PAGE_SIZE = 200

        /** The most bytes of a [logo] the adapter will hand back: a logo scaled to a panel is a few kilobytes. */
        const val MAX_LOGO_BYTES = 1 shl 20
    }
}
