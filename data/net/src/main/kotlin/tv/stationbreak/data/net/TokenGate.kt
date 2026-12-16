// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import tv.stationbreak.core.domain.CleartextGate
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.Session
import java.util.concurrent.ConcurrentHashMap

/**
 * The one choke point every token-bearing call of both adapters goes through (R1, R7). Before a token is sent:
 * 1. the cleartext gate, for the session's own address and acknowledgement;
 * 2. that the server answering at that address is the one that issued the token (a credential-free probe, once per
 *    session per run; sessions an adapter issued or resumed are already known).
 *
 * A mismatch is `ServerMismatch` and nothing carrying the token has been sent.
 */
class TokenGate(
    private val probe: AddressProbe,
    private val log: AdapterLog,
) {
    private data class Binding(
        val token: AccessToken,
        val address: ServerAddress,
        val serverId: ServerId,
    )

    private val bound = ConcurrentHashMap.newKeySet<Binding>()

    /** Records that [session] was just issued by, or confirmed against, the server at its address. */
    fun remember(session: Session) {
        bound += Binding(session.token, session.address, session.server.id)
    }

    /**
     * Whether [session] may carry its token right now, decided without sending anything: its cleartext gate passes and
     * the token is already bound to the server at its address. The same two tests [guarded] applies, minus the probe a
     * first use would make; a session not yet bound is simply not cleared. For the media client, whose calls can't wait
     * on a probe.
     */
    fun isCleared(session: Session): Boolean =
        CleartextGate.check(session.address, session.acknowledgement) == null &&
            Binding(session.token, session.address, session.server.id) in bound

    /** Drops every binding of [session]'s token, so a revoked or refused token is no longer [isCleared]. */
    fun forget(session: Session) {
        bound.removeAll { it.token == session.token }
    }

    /** Runs [call] only when the gate and the binding allow the token to go; a `SessionExpired` answer forgets it. */
    suspend fun <T> guarded(
        session: Session,
        call: suspend () -> ServerResult<T>,
    ): ServerResult<T> {
        val blocked = CleartextGate.check(session.address, session.acknowledgement) ?: ensureBound(session)
        return if (blocked != null) {
            ServerResult.Failure(blocked)
        } else {
            call().also {
                if (it is ServerResult.Failure && it.error is MediaServerError.SessionExpired) forget(session)
            }
        }
    }

    private suspend fun ensureBound(session: Session): MediaServerError? {
        val binding = Binding(session.token, session.address, session.server.id)
        return when {
            binding in bound -> null

            // A token is bound to the one server that issued it; it is never re-bound to another address.
            bound.any { it.token == session.token } -> MediaServerError.ServerMismatch()

            else -> verify(session, binding)
        }
    }

    private suspend fun verify(
        session: Session,
        binding: Binding,
    ): MediaServerError? =
        when (val answer = probe.probe(session.address)) {
            is ServerResult.Failure -> {
                answer.error
            }

            is ServerResult.Success -> {
                val resolved = answer.value
                when {
                    resolved.server.id != session.server.id -> {
                        log.log("token binding: server mismatch")
                        MediaServerError.ServerMismatch()
                    }

                    // The server moved to another address: the session must be resumed to follow it.
                    resolved.address != session.address -> {
                        MediaServerError.Redirected()
                    }

                    else -> {
                        bound += binding
                        null
                    }
                }
            }
        }
}
