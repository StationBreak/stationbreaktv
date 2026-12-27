// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.ItemPage
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryItemsPage
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.SeriesInfo
import tv.stationbreak.core.model.SeriesPage
import kotlin.time.Instant

/**
 * The reads of the port (`items`, `libraryItems`, `libraryItemIds`, `librarySeries`, `librarySeriesIds` and
 * `seriesById`) over a [sender] bound to the chosen server (ADR-0036 sections 4 and 5), with the server token.
 *
 * Verified on the demo server (#1505): `sort=titleSort`, the numeric `type` ids (movie 1, show 2, season 3, episode 4)
 * and `updatedAt>=` (epoch seconds). **Not verified:** whether equal `titleSort` values keep one order across pages.
 * There is no tiebreaker to ask for (a `ratingKey` sort is a 500), so no page claims a total order: an item repeated
 * inside one page is returned once, and the sync's ID reconciliation covers what a shifted page boundary skips.
 *
 * A server that answers a paged call with more entries than the window asked for is not paging (the docs say to check),
 * and the answer is a [MediaServerError.ServerError]: taking it would repeat items on every page.
 */
internal class PlexItemsClient(
    private val sender: PlexSender,
    private val listing: PlexListing = PlexListing(sender),
) {
    /**
     * One page of the section's own children (movies, or shows: no type filter), with the section's total on every
     * page. A library of another kind has none of these: no call, an empty page.
     */
    suspend fun items(
        token: AccessToken,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemPage> {
        checkPage(startIndex, limit)
        if (itemType(library) == null) return ServerResult.Success(ItemPage(0, startIndex, emptyList()))
        val slice = PlexSlice(library.id, null, startIndex, limit, unfiltered = true)
        val window = listing.window(token, slice, wantTotal = true)
        return when (window) {
            is ServerResult.Failure -> {
                window
            }

            is ServerResult.Success -> {
                val items =
                    window.value.entries
                        .mapNotNull(PlexItems::mediaItem)
                        .distinctBy { it.id }
                ServerResult.Success(ItemPage(checkNotNull(window.value.total), startIndex, items))
            }
        }
    }

    suspend fun libraryItems(
        token: AccessToken,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<LibraryItemsPage> {
        checkPage(startIndex, limit)
        val slice = PlexSlice(library.id, itemType(library), startIndex, limit, changedSince)
        return when (val got = listing.window(token, slice)) {
            is ServerResult.Failure -> {
                got
            }

            is ServerResult.Success -> {
                val items =
                    got.value.entries
                        .mapNotNull(PlexItems::mediaItem)
                        .distinctBy { it.id }
                ServerResult.Success(LibraryItemsPage(startIndex, got.value.total, items))
            }
        }
    }

    suspend fun libraryItemIds(
        token: AccessToken,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = ids(token, library, itemType(library), startIndex, limit)

    /** The ids [libraryItemIds] lists that this user has played: the same listing, filtered by `viewCount>=1`. */
    suspend fun playedItemIds(
        token: AccessToken,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = ids(token, library, itemType(library), startIndex, limit, playedOnly = true)

    suspend fun librarySeries(
        token: AccessToken,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<SeriesPage> {
        checkPage(startIndex, limit)
        val type = seriesType(library)
        return when (val got = listing.window(token, PlexSlice(library.id, type, startIndex, limit, changedSince))) {
            is ServerResult.Failure -> {
                got
            }

            is ServerResult.Success -> {
                val series =
                    got.value.entries
                        .mapNotNull(PlexItems::seriesInfo)
                        .distinctBy { it.id }
                ServerResult.Success(SeriesPage(startIndex, got.value.total, series))
            }
        }
    }

    suspend fun librarySeriesIds(
        token: AccessToken,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = ids(token, library, seriesType(library), startIndex, limit)

    /** `GET /library/metadata/{id}`: a 404, or an item that is not a show, is no series. */
    suspend fun seriesById(
        token: AccessToken,
        id: ItemId,
    ): ServerResult<SeriesInfo?> =
        when (val answer = sender.send(PlexEndpoint.metadata(id), token)) {
            is ServerResult.Failure -> {
                if (answer.error is MediaServerError.NotFound) ServerResult.Success(null) else answer
            }

            is ServerResult.Success -> {
                val window = PlexItems.window(answer.value)
                val entry = window?.entries?.firstOrNull()
                when {
                    window == null -> ServerResult.Failure(MediaServerError.ServerError())
                    entry == null || PlexItems.mediaItem(entry)?.kind != ItemKind.Series -> ServerResult.Success(null)
                    else -> ServerResult.Success(PlexItems.seriesInfo(entry))
                }
            }
        }

    @Suppress("LongParameterList") // One id window: the token, the section and type, the window and the played filter.
    private suspend fun ids(
        token: AccessToken,
        library: Library,
        type: Int?,
        startIndex: Int,
        limit: Int,
        playedOnly: Boolean = false,
    ): ServerResult<ItemIdPage> {
        checkPage(startIndex, limit)
        val slice = PlexSlice(library.id, type, startIndex, limit, playedOnly = playedOnly)
        return when (val got = listing.window(token, slice)) {
            is ServerResult.Failure -> {
                got
            }

            is ServerResult.Success -> {
                val ids =
                    got.value.entries
                        .mapNotNull { itemId(it["ratingKey"]) }
                        .distinct()
                ServerResult.Success(ItemIdPage(startIndex, got.value.total, ids))
            }
        }
    }

    // Movies are type 1 and episodes 4; a section of the other kind has none of these items: no call, an empty page.
    private fun itemType(library: Library): Int? =
        when (library.kind) {
            LibraryKind.Movies -> MOVIE_TYPE
            LibraryKind.TvShows -> EPISODE_TYPE
            else -> null
        }

    private fun seriesType(library: Library): Int? = SHOW_TYPE.takeIf { library.kind == LibraryKind.TvShows }

    private companion object {
        const val MOVIE_TYPE = 1
        const val SHOW_TYPE = 2
        const val EPISODE_TYPE = 4
    }
}
