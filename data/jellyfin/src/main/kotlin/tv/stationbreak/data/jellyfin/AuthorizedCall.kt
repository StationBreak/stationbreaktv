// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.TokenGate

/**
 * Jellyfin's token-bearing calls (R1, R7): the shared [TokenGate] decides whether the token may go (cleartext gate,
 * then the server that answers is the one that issued it), and [Transport] sends. 3.0's calls reuse this.
 */
internal class AuthorizedCall(
    private val transport: Transport,
    probe: ServerProbe,
    log: AdapterLog,
) {
    internal val gate = TokenGate(probe, log)

    /** Records that [session] was just issued by, or confirmed against, the server at its address. */
    fun remember(session: Session) = gate.remember(session)

    /** Whether [session] may carry its token right now, decided without sending (see [TokenGate.isCleared]). */
    fun isCleared(session: Session): Boolean = gate.isCleared(session)

    /**
     * Drops every binding of [session]'s token, so a revoked or refused token is no longer [isCleared] and the media
     * client stops attaching it, whatever the caller still hands out. Called on sign-out and when a call comes back
     * `SessionExpired` (PR #321/#332, issue 322).
     */
    fun forget(session: Session) = gate.forget(session)

    suspend fun send(
        session: Session,
        endpoint: Endpoint,
    ): ServerResult<String> = gate.guarded(session) { transport.send(session.address, endpoint, session.token) }

    /** [send] for an image: the same checks before the token goes, and the bytes of the answer (size-capped). */
    suspend fun sendImage(
        session: Session,
        endpoint: Endpoint,
    ): ServerResult<ByteArray> = gate.guarded(session) { transport.sendImage(session.address, endpoint, session.token) }
}
