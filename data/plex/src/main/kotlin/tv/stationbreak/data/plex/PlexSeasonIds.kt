// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.LibraryKind

/**
 * The port's `seasonIds`: the seasons (`type=3`) of every show section, one section after the other in the server's
 * order, as one list, so the start index counts across sections. Each section is asked for its total first (size 0,
 * which the demo server answers), so no call reads past the end of a section. The total is on the first page only.
 */
internal class PlexSeasonIds(
    private val libraries: PlexLibraryClient,
    private val listing: PlexListing,
) {
    suspend fun seasonIds(
        token: AccessToken,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        checkPage(startIndex, limit)
        return when (val listed = libraries.libraries(token)) {
            is ServerResult.Failure -> {
                listed
            }

            is ServerResult.Success -> {
                val shows = listed.value.filter { it.kind == LibraryKind.TvShows }.map { it.id }
                walk(token, shows, startIndex, limit)
            }
        }
    }

    private suspend fun walk(
        token: AccessToken,
        sections: List<ItemId>,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        val ids = mutableListOf<ItemId>()
        var skip = startIndex
        var total = 0
        for (section in sections) {
            // Only the first page reports the grand total, so a later full page needs no count of the rest.
            if (startIndex > 0 && ids.size >= limit) break
            val got = from(token, section, skip, limit - ids.size)
            if (got is ServerResult.Failure) return got
            val (size, found) = (got as ServerResult.Success).value
            total = (total.toLong() + size).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            ids += found
            skip = maxOf(0, skip - size)
        }
        return ServerResult.Success(ItemIdPage(startIndex, total.takeIf { startIndex == 0 }, ids.distinct()))
    }

    /** The section's total and up to [want] of its seasons from [skip] on (none when [skip] is past its end). */
    private suspend fun from(
        token: AccessToken,
        section: ItemId,
        skip: Int,
        want: Int,
    ): ServerResult<Pair<Int, List<ItemId>>> =
        when (val count = listing.window(token, PlexSlice(section, SEASON_TYPE, 0, 0), wantTotal = true)) {
            is ServerResult.Failure -> {
                count
            }

            is ServerResult.Success -> {
                val size = count.value.total ?: return ServerResult.Failure(MediaServerError.ServerError())
                val take = minOf(want, size - skip)
                if (take <= 0) {
                    ServerResult.Success(size to emptyList())
                } else {
                    val slice = PlexSlice(section, SEASON_TYPE, skip, take)
                    when (val page = listing.window(token, slice, wantTotal = false)) {
                        is ServerResult.Failure -> {
                            page
                        }

                        is ServerResult.Success -> {
                            val found = page.value.entries.mapNotNull { itemId(it["ratingKey"]) }
                            ServerResult.Success(size to found)
                        }
                    }
                }
            }
        }

    private companion object {
        const val SEASON_TYPE = 3
    }
}
