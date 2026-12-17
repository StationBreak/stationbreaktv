// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import tv.stationbreak.core.domain.CleartextGate
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.domain.logName
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.StoredSession

/** What differs per adapter in a sign-in: the password body, credential post, answer reader and profile call. */
interface SignInSteps {
    /** The wipeable body of the password sign-in; the authenticator zeroes it after the call. */
    fun passwordBody(request: SignInRequest): ByteArray

    /** Posts [body] to the sign-in endpoint at [address] with no token, and returns the answer text. */
    suspend fun postCredentials(
        address: ServerAddress,
        body: ByteArray,
    ): ServerResult<String>

    /** Reads the sign-in answer into a session for [resolved], or refuses it. Never binds the token. */
    fun readSession(
        text: String,
        resolved: ResolvedServer,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<Session>

    /** True when a stored token can be carried by this adapter's headers; one that cannot is treated as expired. */
    fun canCarry(token: AccessToken): Boolean = true

    /** The authenticated profile call that validates [session] for [stored], with the adapter's own identity checks. */
    suspend fun profile(
        session: Session,
        stored: StoredSession,
    ): ServerResult<Session>
}

/**
 * Password sign-in and resuming a stored session, once for both adapters. Credentials go only to the address a
 * credential-free probe ended at, after the cleartext gate, on the no-redirect client; a session is bound to its server
 * ([TokenGate]) only once it is issued or confirmed.
 */
class SessionAuthenticator(
    private val probe: AddressProbe,
    private val gate: TokenGate,
    private val log: AdapterLog,
    private val steps: SignInSteps,
) {
    /** Gate, then probe. Nothing is sent to an address that needs confirmation and has none. */
    suspend fun reach(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<ResolvedServer> =
        CleartextGate.check(address, acknowledgement)?.let { ServerResult.Failure(it) } ?: probe.probe(address)

    suspend fun signIn(request: SignInRequest): ServerResult<Session> {
        val body = steps.passwordBody(request)
        return try {
            reach(request.address, request.acknowledgement)
                .flatMap { resolved ->
                    // Again on the address the probe settled on, before the password goes: the probe follows no
                    // redirect today, and this keeps a later change to that from sending it in cleartext (#209).
                    CleartextGate.check(resolved.address, request.acknowledgement)?.let { ServerResult.Failure(it) }
                        ?: steps
                            .postCredentials(resolved.address, body)
                            .flatMap { sessionFrom(it, resolved, request.acknowledgement) }
                }.also { logOutcome("signIn", it) }
        } finally {
            body.fill(0)
        }
    }

    suspend fun resume(stored: StoredSession): ServerResult<Session> =
        reach(stored.address, stored.acknowledgement)
            .flatMap { resolved ->
                if (resolved.server.id != stored.serverId || !resolved.address.bindsTo(stored.address)) {
                    ServerResult.Failure(MediaServerError.ServerMismatch())
                } else {
                    confirm(stored, resolved)
                }
            }.also { logOutcome("resume", it) }

    /** Reads a sign-in answer into a [Session] for the server at [resolved], and remembers it as bound. */
    fun sessionFrom(
        text: String,
        resolved: ResolvedServer,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<Session> =
        steps.readSession(text, resolved, acknowledgement).also {
            if (it is ServerResult.Success) gate.remember(it.value)
        }

    private suspend fun confirm(
        stored: StoredSession,
        resolved: ResolvedServer,
    ): ServerResult<Session> {
        // A stored token the headers can't carry is as good as an expired one; it is never sent or echoed.
        if (!steps.canCarry(stored.token)) return ServerResult.Failure(MediaServerError.SessionExpired())
        val ack = stored.acknowledgement?.takeIf { it.matches(resolved.address) }
        val session =
            Session(stored.userId, stored.token, resolved.server, resolved.address, ack, isAdministrator = false)
        gate.remember(session)
        val result = steps.profile(session, stored)
        // A token that did not confirm must not stay bound: its next call is verified against the server again.
        if (result is ServerResult.Failure) gate.forget(session)
        return result
    }

    private fun logOutcome(
        what: String,
        result: ServerResult<*>,
    ) = log.log(
        when (result) {
            is ServerResult.Success -> "$what ok"
            is ServerResult.Failure -> "$what failed: ${result.error.javaClass.logName()}"
        },
    )
}
