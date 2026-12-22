// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.ClientFactory

/** What plex.tv said about a stored user token. Only [Invalid] means discard it. */
internal enum class PlexTokenCheck { Valid, Invalid, Unknown }

/** The plex.tv calls of the PIN sign-in (ADR-0036 section 2), over [PlexTransport]. */
internal class PlexTvClient(
    private val transport: PlexTransport,
) {
    suspend fun createPin(): ServerResult<PlexPin> = pin(PlexEndpoint.createPin())

    suspend fun pollPin(id: Long): ServerResult<PlexPin> = pin(PlexEndpoint.pollPin(id), id)

    /**
     * `GET /api/v2/user`: 200 is [PlexTokenCheck.Valid], 401 is [PlexTokenCheck.Invalid]; any other status, a
     * redirect or a failure to reach plex.tv is [PlexTokenCheck.Unknown], which must not discard the token.
     */
    suspend fun checkUserToken(token: AccessToken): PlexTokenCheck =
        when (val result = transport.send(PlexEndpoint.user(), token)) {
            is ServerResult.Success -> {
                PlexTokenCheck.Valid
            }

            is ServerResult.Failure -> {
                if (result.error is MediaServerError.SessionExpired) PlexTokenCheck.Invalid else PlexTokenCheck.Unknown
            }
        }

    /** The account id of [token] (`GET /api/v2/user`), the real plex.tv id the session is for. */
    suspend fun account(token: AccessToken): ServerResult<UserId> =
        when (val result = transport.send(PlexEndpoint.user(), token)) {
            is ServerResult.Success -> PlexWire.parseAccountId(result.value)
            is ServerResult.Failure -> result
        }

    private suspend fun pin(
        endpoint: PlexEndpoint,
        expectedId: Long? = null,
    ): ServerResult<PlexPin> =
        when (val result = transport.send(endpoint)) {
            is ServerResult.Success -> PlexWire.parsePin(result.value, expectedId)
            is ServerResult.Failure -> result
        }
}

/**
 * `GET clients.plex.tv/api/v2/resources` (ADR-0036 section 3) with the user token. [https] is the production entry: its
 * transport is bound to [CLIENTS_PLEX_TV], so the user token goes to that host only. The constructor takes any
 * transport so same-module tests can point it at a loopback server.
 */
internal class PlexResourcesClient(
    private val transport: PlexTransport,
) {
    companion object {
        fun https(
            clients: ClientFactory,
            deviceIds: DeviceIdProvider,
        ) = PlexResourcesClient(PlexTransport.https(clients, deviceIds, CLIENTS_PLEX_TV))
    }

    suspend fun resources(userToken: AccessToken): ServerResult<List<PlexServer>> =
        when (val result = transport.send(PlexEndpoint.resources(), userToken)) {
            is ServerResult.Success -> PlexResources.parse(result.value)
            is ServerResult.Failure -> result
        }
}
