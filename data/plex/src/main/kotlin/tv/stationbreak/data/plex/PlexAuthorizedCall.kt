// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.TokenGate
import java.util.concurrent.ConcurrentHashMap

/**
 * Gets a fresh server session when a server refuses its token (ADR-0036 s3): re-reads the account's `resources` with
 * the user token and returns the same server's session with its new server token, or null when it can't.
 */
internal fun interface PlexSessionRefresher {
    suspend fun refresh(session: Session): Session?
}

/**
 * Plex's token-bearing calls to a chosen server (ADR-0036 s3). [TokenGate] decides whether the server token
 * may go (cleartext gate, then the server answering at the session's address is the one that issued it), and
 * the token goes to that one address only, in `X-Plex-Token` alone (a [PlexTransport] bound to the session's
 * address, with no redirects). When the server answers 401 the session is refreshed once through [refresher]
 * and the call tried again once; a second refusal, or no fresh session, is `SessionExpired`. A refreshed
 * session must be the same server at the same address, so a refresh can never move the token to another host.
 */
internal class PlexAuthorizedCall(
    private val transportFor: (ServerAddress) -> PlexTransport,
    probe: AddressProbe,
    log: AdapterLog,
    private val refresher: PlexSessionRefresher,
) {
    private val gate = TokenGate(probe, log)

    // The session a refresh gave, by the token it replaced: callers keep passing the session they have. Two calls
    // that are refused at once may both refresh; the last write wins and both end on a valid session.
    private val refreshed = ConcurrentHashMap<AccessToken, Session>()

    /** Records that [session] was just issued by, or confirmed against, the server at its address. */
    fun remember(session: Session) = gate.remember(session)

    /** Whether [session] may carry its token right now, decided without sending (see [TokenGate.isCleared]). */
    fun isCleared(session: Session): Boolean = gate.isCleared(refreshed[session.token] ?: session)

    /** Drops every binding of [session]'s token and any refresh of it, so a signed-out session starts clean. */
    fun forget(session: Session) {
        gate.forget(session)
        refreshed.remove(session.token)?.let(gate::forget)
    }

    suspend fun send(
        session: Session,
        endpoint: PlexEndpoint,
    ): ServerResult<String> =
        withRefresh(session) { current ->
            gate.guarded(current) { transportFor(current.address).send(endpoint, current.token) }
        }

    /** [send] for an image: the same checks before the token goes, and the bytes of the answer (size-capped). */
    suspend fun sendImage(
        session: Session,
        endpoint: PlexEndpoint,
    ): ServerResult<ByteArray> =
        withRefresh(session) { current ->
            gate.guarded(current) { transportFor(current.address).sendImage(endpoint, current.token) }
        }

    private suspend fun <T> withRefresh(
        session: Session,
        call: suspend (Session) -> ServerResult<T>,
    ): ServerResult<T> {
        val current = refreshed[session.token] ?: session
        val first = call(current)
        // The refresher gets the caller's session: its token names the user-token record, a refreshed one does not.
        val fresh = if (first.isExpired()) refresher.refresh(session)?.takeIf { it.isSameServerAs(current) } else null
        if (fresh == null) return first
        refreshed[session.token] = fresh
        return call(fresh).also { if (it.isExpired()) refreshed.remove(session.token) }
    }

    // Same server at the same address: a refresh swaps the token and can never move it to another host.
    private fun Session.isSameServerAs(other: Session) = server.id == other.server.id && address == other.address

    private fun ServerResult<*>.isExpired() = this is ServerResult.Failure && error is MediaServerError.SessionExpired
}

/**
 * A [PlexSender] for one session's reads: every request goes through [calls] with the session's own token. A client
 * handed some other token gets a failure and nothing is sent, so a read can't carry a token the session doesn't own.
 */
internal class PlexSessionSender(
    private val calls: PlexAuthorizedCall,
    private val session: Session,
) : PlexSender {
    override suspend fun send(
        endpoint: PlexEndpoint,
        token: AccessToken?,
    ): ServerResult<String> =
        if (token == session.token) calls.send(session, endpoint) else ServerResult.Failure(MediaServerError.Unknown())

    override suspend fun sendImage(
        endpoint: PlexEndpoint,
        token: AccessToken?,
    ): ServerResult<ByteArray> =
        if (token == session.token) {
            calls.sendImage(session, endpoint)
        } else {
            ServerResult.Failure(MediaServerError.Unknown())
        }
}
