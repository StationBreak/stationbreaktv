// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import kotlin.time.Instant

/** One window to read: a [section]'s items of a numeric [type], from [startIndex], at most [limit]. */
internal data class PlexSlice(
    val section: ItemId,
    /** A numeric Plex type; null is no filter when [unfiltered], else a section that has none of these items. */
    val type: Int?,
    val startIndex: Int,
    val limit: Int,
    val changedSince: Instant? = null,
    val unfiltered: Boolean = false,
    /** Only what the signed-in user has played (`viewCount>=1`). */
    val playedOnly: Boolean = false,
)

/**
 * One window of `GET /library/sections/{id}/all` for a numeric type, or of any other paged list ([read]), as a
 * [PlexWindow]. The total is returned for the first window (and wherever [wantTotal] asks), and a first window
 * without one is a server error. A [PlexSlice.type] of null is a section that has none of these items: no call, an
 * empty window. An answer with more entries than the window asked for is not paging (the docs say to check) and is a
 * server error, so a walk can't repeat items.
 */
internal class PlexListing(
    private val sender: PlexSender,
) {
    suspend fun window(
        token: AccessToken,
        slice: PlexSlice,
        wantTotal: Boolean? = null,
    ): ServerResult<PlexWindow> {
        val type = slice.type
        val startIndex = slice.startIndex
        val limit = slice.limit
        val needTotal = wantTotal ?: (startIndex == 0)
        if (type == null && !slice.unfiltered) {
            return ServerResult.Success(PlexWindow(0.takeIf { needTotal }, emptyList()))
        }
        val endpoint = PlexEndpoint.items(slice.section, type, startIndex, limit, slice.changedSince, slice.playedOnly)
        return read(token, endpoint, limit, needTotal)
    }

    /** Sends one paged [endpoint] asking for at most [limit] entries and reads its window (see the class doc). */
    suspend fun read(
        token: AccessToken,
        endpoint: PlexEndpoint,
        limit: Int,
        needTotal: Boolean,
    ): ServerResult<PlexWindow> =
        when (val answer = sender.send(endpoint, token)) {
            is ServerResult.Failure -> {
                answer
            }

            is ServerResult.Success -> {
                val window = PlexItems.window(answer.value)
                when {
                    window == null || window.entries.size > limit -> failure()
                    needTotal && window.total == null -> failure()
                    else -> ServerResult.Success(PlexWindow(window.total.takeIf { needTotal }, window.entries))
                }
            }
        }

    private fun failure() = ServerResult.Failure(MediaServerError.ServerError())
}

/** A caller's bug, not a server problem: a negative start or a limit outside 1 to [MediaServer.MAX_PAGE_SIZE]. */
internal fun checkPage(
    startIndex: Int,
    limit: Int,
) {
    require(startIndex >= 0) { "startIndex can't be negative" }
    require(limit in 1..MediaServer.MAX_PAGE_SIZE) { "limit must be 1 to ${MediaServer.MAX_PAGE_SIZE}" }
}
