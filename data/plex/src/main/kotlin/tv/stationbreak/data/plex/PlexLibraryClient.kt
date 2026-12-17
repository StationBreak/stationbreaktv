// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library

/**
 * The library reads of the port (`libraries`, `existingLibraryIds`) over [transport], which is bound to the chosen
 * server's address: the server token goes there only. Both read the one `GET /library/sections` answer. Reading a
 * library's items (`items`, `libraryItems`) is not built: their stable order needs a `sort` argument ADR-0036 still
 * marks **to verify** on a real server, and an unverified call is not shipped.
 */
internal class PlexLibraryClient(
    private val transport: PlexTransport,
) {
    /** The movie and show libraries the token can see. */
    suspend fun libraries(serverToken: AccessToken): ServerResult<List<Library>> =
        when (val listed = sections(serverToken)) {
            is ServerResult.Success -> ServerResult.Success(PlexSections.libraries(listed.value))
            is ServerResult.Failure -> listed
        }

    /** Which of [candidates] are sections of the server, of any type: it answers only whether one is gone. */
    suspend fun existingLibraryIds(
        serverToken: AccessToken,
        candidates: Set<ItemId>,
    ): ServerResult<Set<ItemId>> =
        when (val listed = sections(serverToken)) {
            is ServerResult.Success -> ServerResult.Success(candidates intersect listed.value.map { it.id }.toSet())
            is ServerResult.Failure -> listed
        }

    private suspend fun sections(serverToken: AccessToken): ServerResult<List<PlexSection>> =
        when (val result = transport.send(PlexEndpoint.sections(), serverToken)) {
            is ServerResult.Success -> PlexSections.sections(result.value)
            is ServerResult.Failure -> result
        }
}
