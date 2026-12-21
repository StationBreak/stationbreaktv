// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.domain.map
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
 * Password sign-in and resuming a stored session. The flow is data:net's [SessionAuthenticator]; this supplies
 * Jellyfin's endpoints, wire types and its `Users/Me` profile check.
 */
internal class Authenticator(
    probe: ServerProbe,
    private val transport: Transport,
    private val calls: AuthorizedCall,
    log: AdapterLog,
) : SignInSteps {
    private val flow = SessionAuthenticator(probe, calls.gate, log, this)

    suspend fun reach(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<ResolvedServer> = flow.reach(address, acknowledgement)

    suspend fun signIn(request: SignInRequest): ServerResult<Session> = flow.signIn(request)

    suspend fun resume(stored: StoredSession): ServerResult<Session> = flow.resume(stored)

    /** Reads an `AuthenticationResult` into a [Session] for the server at [resolved], and remembers it as bound. */
    fun sessionFrom(
        text: String,
        resolved: ResolvedServer,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<Session> = flow.sessionFrom(text, resolved, acknowledgement)

    override fun passwordBody(request: SignInRequest) = PasswordBody.encode(request.username, request.password)

    override suspend fun postCredentials(
        address: ServerAddress,
        body: ByteArray,
    ): ServerResult<String> = transport.send(address, Endpoint.post("Users/AuthenticateByName", body))

    override fun readSession(
        text: String,
        resolved: ResolvedServer,
        acknowledgement: CleartextAcknowledgement?,
    ): ServerResult<Session> =
        Wire.parse(text, AuthResultDto.serializer()).flatMap { dto ->
            if (ServerId(dto.serverId) != resolved.server.id) {
                ServerResult.Failure(MediaServerError.ServerMismatch())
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

    override suspend fun profile(
        session: Session,
        stored: StoredSession,
    ): ServerResult<Session> =
        calls.send(session, Endpoint.get("Users/Me")).flatMap { text ->
            Wire.parse(text, UserDto.serializer()).map {
                session.copy(isAdministrator = it.policy?.isAdministrator == true)
            }
        }
}
