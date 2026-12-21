// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.PasswordBody
import tv.stationbreak.data.net.SessionAuthenticator
import tv.stationbreak.data.net.SignInSteps

/**
 * Password sign-in and resuming a stored session. The flow is data:net's [SessionAuthenticator]; this supplies Emby's
 * endpoints (under `/emby`), wire types, the profile check on `Users/{id}`, and Emby's extra checks on the sign-in
 * answer: a user id that is one path segment and a token the headers can carry.
 */
internal class EmbyAuthenticator(
    probe: EmbyProbe,
    private val transport: EmbyTransport,
    private val calls: EmbyAuthorizedCall,
    log: AdapterLog,
) : SignInSteps {
    private val flow = SessionAuthenticator(probe, calls.gate, log, this)

    suspend fun reach(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<ResolvedServer> = flow.reach(address, acknowledgement)

    suspend fun signIn(request: SignInRequest): ServerResult<Session> = flow.signIn(request)

    suspend fun resume(stored: StoredSession): ServerResult<Session> = flow.resume(stored)

    override fun passwordBody(request: SignInRequest) = PasswordBody.encode(request.username, request.password)

    override suspend fun postCredentials(
        address: ServerAddress,
        body: ByteArray,
    ): ServerResult<String> = transport.send(address, EmbyEndpoint.post("Users", "AuthenticateByName", body = body))

    override fun canCarry(token: AccessToken): Boolean = EmbyTokens.isHeaderSafe(token)

    /**
     * Validates the stored token with an authenticated `GET /emby/Users/{id}` (Emby has no `Users/Me`
     * in the docs; this path answers for the signed-in user's own id, verified on Emby 4.10.3 and 4.11.0 by the
     * contract suite).
     */
    override suspend fun profile(
        session: Session,
        stored: StoredSession,
    ): ServerResult<Session> =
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

    override fun readSession(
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
                ServerResult.Success(
                    Session(
                        UserId(dto.user.id),
                        AccessToken(dto.accessToken),
                        resolved.server,
                        resolved.address,
                        acknowledgement?.takeIf { it.matches(resolved.address) },
                        dto.user.policy?.isAdministrator == true,
                    ),
                )
            }
        }

    private fun isPathSafe(id: String) = id.isNotBlank() && id != "." && id != ".."
}
