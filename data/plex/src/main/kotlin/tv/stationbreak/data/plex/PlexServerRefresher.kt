// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.SecretStoreResult
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Session

/**
 * Reads the account's `resources` again with the user token when a server refused its token (ADR-0036 s3), and gives
 * the same server back with its new token. Only the same server at the same address qualifies: otherwise (no user
 * token on record, a store or plex.tv fault, the server gone or reached some other way) there is no fresh session
 * and the caller's `SessionExpired` stands.
 */
internal class PlexServerRefresher(
    private val tokens: PlexUserTokens,
    private val discover: suspend (AccessToken) -> ServerResult<List<PlexChosenServer>>,
) : PlexSessionRefresher {
    override suspend fun refresh(session: Session): Session? {
        val user = (tokens.load(session.server.id, session.userId) as? SecretStoreResult.Success)?.value
        val servers = user?.let { (discover(it) as? ServerResult.Success)?.value }
        val same = servers?.firstOrNull { it.info.id == session.server.id && it.address == session.address }
        return same?.let { session.copy(token = it.accessToken) }
    }
}
