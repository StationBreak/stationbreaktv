// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken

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

    private suspend fun pin(
        endpoint: PlexEndpoint,
        expectedId: Long? = null,
    ): ServerResult<PlexPin> =
        when (val result = transport.send(endpoint)) {
            is ServerResult.Success -> PlexWire.parsePin(result.value, expectedId)
            is ServerResult.Failure -> result
        }
}
