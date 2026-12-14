// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import tv.stationbreak.core.domain.CleartextGate
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.domain.logName
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog

/**
 * Password sign-in and resuming a stored session. Mirrors data:jellyfin's `Authenticator` (#43, to dedupe later):
 * credentials go only to the address a credential-free probe ended at, after the cleartext gate, on the no-redirect
 * client.
 */
internal class EmbyAuthenticator(
    private val probe: EmbyProbe,
    private val transport: EmbyTransport,
    private val calls: EmbyAuthorizedCall,
    private val log: AdapterLog,
) {
    /** Gate, then probe. Nothing is sent to an address that needs confirmation and has none. */
    suspend fun reach(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<ResolvedServer> =
        CleartextGate.check(address, acknowledgement)?.let { ServerResult.Failure(it) } ?: probe.probe(address)

    suspend fun signIn(request: SignInRequest): ServerResult<Session> {
        val body = EmbyPasswordBody.encode(request.username, request.password)
        return try {
            reach(request.address, request.acknowledgement)
                .flatMap { resolved ->
                    // Again on the address the probe settled on, before the password goes (#209 in data:jellyfin).
                    CleartextGate.check(resolved.address, request.acknowledgement)?.let { ServerResult.Failure(it) }
                        ?: transport
                            .send(resolved.address, EmbyEndpoint.post("Users", "AuthenticateByName", body = body))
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

    /**
     * Validates the stored token with an authenticated `GET /emby/Users/{id}` (UNVERIFIED: Emby has no `Users/Me`
     * in the docs, and this path answers for the signed-in user's own id).
     */
    private suspend fun confirm(
        stored: StoredSession,
        resolved: ResolvedServer,
    ): ServerResult<Session> {
        // A stored token the headers can't carry is as good as an expired one; it is never sent or echoed.
        if (!EmbyTokens.isHeaderSafe(stored.token)) return ServerResult.Failure(MediaServerError.SessionExpired())
        val ack = stored.acknowledgement?.takeIf { it.matches(resolved.address) }
        val session =
            Session(stored.userId, stored.token, resolved.server, resolved.address, ack, isAdministrator = false)
        calls.remember(session)
        val result =
            calls.send(session, EmbyEndpoint.get("Users", stored.userId.value)).flatMap { text ->
                EmbyWire.parse(text, EmbyUserDto.serializer()).flatMap {
                    // The profile must be the stored user's own: the token is not a licence to become someone else.
                    if (it.id == stored.userId.value) {
                        ServerResult.Success(session.copy(isAdministrator = it.policy?.isAdministrator == true))
                    } else {
                        ServerResult.Failure(MediaServerError.ServerMismatch())
                    }
                }
            }
        // A token that did not confirm must not stay bound: its next call is verified against the server again.
        if (result is ServerResult.Failure) calls.forget(session)
        return result
    }

    private fun sessionFrom(
        text: String,
        resolved: ResolvedServer,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<Session> =
        EmbyWire.parse(text, EmbyAuthResultDto.serializer()).flatMap { dto ->
            if (ServerId(dto.serverId) != resolved.server.id) {
                ServerResult.Failure(MediaServerError.ServerMismatch())
            } else if (!isPathSafe(dto.user.id) || !EmbyTokens.isHeaderSafe(dto.accessToken)) {
                // A token the headers can't carry, or an id that is not one path segment: never kept, never echoed.
                ServerResult.Failure(MediaServerError.NotAMediaServer())
            } else {
                val session =
                    Session(
                        UserId(dto.user.id),
                        AccessToken(dto.accessToken),
                        resolved.server,
                        resolved.address,
                        acknowledgement?.takeIf { it.matches(resolved.address) },
                        dto.user.policy?.isAdministrator == true,
                    )
                calls.remember(session)
                ServerResult.Success(session)
            }
        }

    private fun isPathSafe(id: String) = id.isNotBlank() && id != "." && id != ".."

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
