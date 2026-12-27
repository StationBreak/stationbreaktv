// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.model.CollectionInfo
import tv.stationbreak.core.model.CollectionMember
import tv.stationbreak.core.model.CollectionMemberKind
import tv.stationbreak.core.model.CollectionMemberPage
import tv.stationbreak.core.model.CollectionPage
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.ItemPage
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryItemsPage
import tv.stationbreak.core.model.SeriesInfo
import tv.stationbreak.core.model.SeriesPage
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.NumericIds
import kotlin.time.Instant

/**
 * Library reads against the documented user routes: `GET /Users/{UserId}/Views` and `GET /Users/{UserId}/Items`
 * (Browsing the Library, dev.emby.media). Query names are the documented ones (`ParentId`, `IncludeItemTypes`,
 * `Fields`, `MinDateLastSaved`, `GroupItemsIntoCollections`). A credential is never put in the query.
 *
 * `Fields` is only the list the Items operation publishes. `OfficialRating`, `RunTimeTicks` and `PremiereDate` are
 * properties of `BaseItemDto` and are not in that list, so they are not requested; [embyMediaItem] reads them when
 * the answer carries them. `GroupItemsIntoCollections=false` asks the server not to hide a movie behind its box set.
 * The views route has no documented `includeHidden`; a library the user hid from the home screen may be absent.
 *
 * Sort is `SortName` ascending, the documented name sort. The sort-key list has no id, so a tie is not broken here.
 */
@Suppress("TooManyFunctions") // One function per library read on the port.
internal class EmbyLibrary(
    private val calls: EmbyAuthorizedCall,
) {
    suspend fun libraries(session: Session): ServerResult<List<Library>> {
        val user = embyUserSegment(session) ?: return notAnId()
        val query = listOf("IncludeExternalContent" to "false")
        return calls.send(session, EmbyEndpoint.get("Users", user, "Views", query = query)).flatMap { text ->
            EmbyWire.parse(text, EmbyPageDto.serializer()).flatMap { page ->
                convert { page.items.mapNotNull(::embyLibrary) }
            }
        }
    }

    suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ): ServerResult<Set<ItemId>> {
        val user = embyUserSegment(session)
        if (candidates.isEmpty() || user == null) {
            return if (candidates.isEmpty()) ServerResult.Success(emptySet()) else notAnId()
        }
        val query =
            listOf(
                "Ids" to candidates.joinToString(",") { NumericIds.toWire(it) },
                // A real Emby (4.11) answers nothing for a library's id unless its type is asked for (found by the
                // contract suite): without this every library looks deleted.
                "IncludeItemTypes" to "CollectionFolder",
                "Limit" to candidates.size.toString(),
                "EnableTotalRecordCount" to "false",
                "EnableImages" to "false",
                "EnableUserData" to "false",
            )
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", query = query)).flatMap { text ->
            EmbyWire.parse(text, EmbyIdsPageDto.serializer()).flatMap { found ->
                convert {
                    found.items
                        .map { NumericIds.fromWire(it.id) }
                        .filter { it in candidates }
                        .toSet()
                }
            }
        }
    }

    suspend fun items(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemPage> {
        checkPage(startIndex, limit)
        val user = embyUserSegment(session) ?: return notAnId()
        val query = listOf("ParentId" to NumericIds.toWire(library.id)) + pagedQuery(startIndex, limit, count = true)
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", query = query)).flatMap { text ->
            EmbyWire.parse(text, EmbyPageDto.serializer()).flatMap { page ->
                convert { ItemPage(page.totalRecordCount ?: 0, page.startIndex, page.items.map(::embyMediaItem)) }
            }
        }
    }

    suspend fun libraryItems(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<LibraryItemsPage> {
        checkPage(startIndex, limit)
        return itemPage(session, ItemQuery(library, startIndex, limit, CACHED_TYPES, ITEM_FIELDS, changedSince))
    }

    suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        checkPage(startIndex, limit)
        return idListing(session, library, startIndex, limit, CACHED_TYPES)
    }

    /** The ids [libraryItemIds] lists that this user has played: `Filters=IsPlayed` on the user's own `Items` route. */
    suspend fun playedItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        checkPage(startIndex, limit)
        return idListing(session, library, startIndex, limit, CACHED_TYPES, playedOnly = true)
    }

    suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<SeriesPage> {
        checkPage(startIndex, limit)
        val user = embyUserSegment(session) ?: return notAnId()
        val query = recursiveQuery(ItemQuery(library, startIndex, limit, SERIES_TYPE, SERIES_FIELDS, changedSince))
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", query = query)).flatMap { text ->
            EmbyWire.parse(text, EmbyPageDto.serializer()).flatMap { page ->
                firstPageTotal(startIndex, page.totalRecordCount).flatMap { total ->
                    convert { SeriesPage(startIndex, total, page.items.map(::embySeries)) }
                }
            }
        }
    }

    suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        checkPage(startIndex, limit)
        return idListing(session, library, startIndex, limit, SERIES_TYPE)
    }

    /**
     * `GET /Users/{UserId}/Items/{Id}`, which the browsing doc says returns the whole item. A 404, or an item whose
     * `Type` is not `Series`, is no series.
     */
    suspend fun seriesById(
        session: Session,
        id: ItemId,
    ): ServerResult<SeriesInfo?> {
        val user = embyUserSegment(session) ?: return notAnId()
        val query = listOf("Fields" to SERIES_FIELDS)
        val endpoint = EmbyEndpoint.get("Users", user, "Items", NumericIds.toWire(id), query = query)
        return when (val answer = calls.send(session, endpoint)) {
            is ServerResult.Failure -> {
                if (answer.error is MediaServerError.NotFound) ServerResult.Success(null) else answer
            }

            is ServerResult.Success -> {
                EmbyWire.parse(answer.value, EmbyItemDto.serializer()).flatMap { dto ->
                    if (dto.type != SERIES_TYPE) ServerResult.Success(null) else convert { embySeries(dto) }
                }
            }
        }
    }

    suspend fun collections(
        session: Session,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<CollectionPage> {
        checkPage(startIndex, limit)
        val query =
            typeQuery(BOX_SET_TYPE, startIndex, limit) +
                listOfNotNull(changedSince?.let { "MinDateLastSaved" to utcMillis(it) })
        return listing(session, query, startIndex) { total, page ->
            CollectionPage(startIndex, total, page.items.map { CollectionInfo(NumericIds.fromWire(it.id), it.name) })
        }
    }

    suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = typeIds(session, BOX_SET_TYPE, startIndex, limit)

    /** Every season the account can see, in any library: the IDs a deleted season is missing from. */
    suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = typeIds(session, SEASON_TYPE, startIndex, limit)

    suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ): ServerResult<CollectionMemberPage> {
        checkPage(startIndex, limit)
        // The direct children only: a recursive call would flatten nested box sets into the member list.
        val query =
            listOf("ParentId" to NumericIds.toWire(collection)) +
                pagedQuery(startIndex, limit, startIndex == 0) +
                ID_ONLY
        return listing(session, query, startIndex) { total, page ->
            val members = page.items.map { CollectionMember(NumericIds.fromWire(it.id), memberKind(it.type)) }
            CollectionMemberPage(startIndex, total, members)
        }
    }

    private fun memberKind(type: String) = MEMBER_KINDS[type] ?: CollectionMemberKind.Other

    /** Every item of [type] the account can see, anywhere: no `ParentId`, because a collection is under no library. */
    private fun typeQuery(
        type: String,
        startIndex: Int,
        limit: Int,
    ): List<Pair<String, String>> =
        listOf("Recursive" to "true", "IncludeItemTypes" to type) +
            pagedQuery(startIndex, limit, startIndex == 0) + ID_ONLY

    private suspend fun typeIds(
        session: Session,
        type: String,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        checkPage(startIndex, limit)
        return listing(session, typeQuery(type, startIndex, limit), startIndex) { total, page ->
            ItemIdPage(startIndex, total, page.items.map { NumericIds.fromWire(it.id) })
        }
    }

    /** One user-items page, its first-page total checked, mapped by [build]. */
    private suspend fun <T> listing(
        session: Session,
        query: List<Pair<String, String>>,
        startIndex: Int,
        build: (Int?, EmbyPageDto) -> T,
    ): ServerResult<T> =
        userItems(session, query).flatMap { page ->
            firstPageTotal(startIndex, page.totalRecordCount).flatMap { total -> convert { build(total, page) } }
        }

    private suspend fun userItems(
        session: Session,
        query: List<Pair<String, String>>,
    ): ServerResult<EmbyPageDto> {
        val user = embyUserSegment(session) ?: return notAnId()
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", query = query)).flatMap { text ->
            EmbyWire.parse(text, EmbyPageDto.serializer())
        }
    }

    private suspend fun itemPage(
        session: Session,
        wanted: ItemQuery,
    ): ServerResult<LibraryItemsPage> {
        val user = embyUserSegment(session) ?: return notAnId()
        val query = recursiveQuery(wanted)
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", query = query)).flatMap { text ->
            EmbyWire.parse(text, EmbyPageDto.serializer()).flatMap { page ->
                firstPageTotal(wanted.startIndex, page.totalRecordCount).flatMap { total ->
                    convert { LibraryItemsPage(wanted.startIndex, total, page.items.map(::embyMediaItem)) }
                }
            }
        }
    }

    @Suppress("LongParameterList") // One page of one library's ids, of these types, played ones only or all.
    private suspend fun idListing(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        types: String,
        playedOnly: Boolean = false,
    ): ServerResult<ItemIdPage> {
        val user = embyUserSegment(session) ?: return notAnId()
        val played = if (playedOnly) listOf("Filters" to "IsPlayed") else emptyList()
        val query = recursiveQuery(ItemQuery(library, startIndex, limit, types)) + ID_ONLY + played
        return calls.send(session, EmbyEndpoint.get("Users", user, "Items", query = query)).flatMap { text ->
            EmbyWire.parse(text, EmbyIdsPageDto.serializer()).flatMap { page ->
                firstPageTotal(startIndex, page.totalRecordCount).flatMap { total ->
                    convert { ItemIdPage(startIndex, total, page.items.map { NumericIds.fromWire(it.id) }) }
                }
            }
        }
    }

    private fun recursiveQuery(wanted: ItemQuery): List<Pair<String, String>> =
        listOf(
            "ParentId" to NumericIds.toWire(wanted.library.id),
            "Recursive" to "true",
            "IncludeItemTypes" to wanted.types,
        ) + pagedQuery(wanted.startIndex, wanted.limit, count = wanted.startIndex == 0) +
            listOfNotNull(
                wanted.fields?.let { "Fields" to it },
                wanted.changedSince?.let { "MinDateLastSaved" to utcMillis(it) },
            )

    /** The pieces of one recursive item query. One object so the helpers stay under the parameter limit. */
    @Suppress("LongParameterList")
    private class ItemQuery(
        val library: Library,
        val startIndex: Int,
        val limit: Int,
        val types: String,
        val fields: String? = null,
        val changedSince: Instant? = null,
    )

    /** A bad page is the caller's bug, thrown before any request. `SortName` is a documented sort key. */
    private fun checkPage(
        startIndex: Int,
        limit: Int,
    ) {
        require(startIndex >= 0) { "startIndex can't be negative" }
        require(limit in 1..MediaServer.MAX_PAGE_SIZE) { "limit must be 1 to ${MediaServer.MAX_PAGE_SIZE}" }
    }

    /** The total is requested on the first page only. */
    private fun pagedQuery(
        startIndex: Int,
        limit: Int,
        count: Boolean,
    ): List<Pair<String, String>> =
        listOf(
            "SortBy" to "SortName",
            "SortOrder" to "Ascending",
            "StartIndex" to startIndex.toString(),
            "Limit" to limit.toString(),
            "EnableTotalRecordCount" to count.toString(),
            GROUP_OFF,
        )

    private fun firstPageTotal(
        startIndex: Int,
        total: Int?,
    ): ServerResult<Int?> =
        when {
            startIndex != 0 -> ServerResult.Success(null)
            total == null -> ServerResult.Failure(MediaServerError.ServerError())
            else -> ServerResult.Success(total)
        }

    /** ISO-8601 in UTC, the format `MinDateLastSaved` documents, at millisecond precision. */
    private fun utcMillis(at: Instant): String = Instant.fromEpochMilliseconds(at.toEpochMilliseconds()).toString()

    private fun notAnId(): ServerResult<Nothing> = ServerResult.Failure(MediaServerError.NotAMediaServer())

    private inline fun <T> convert(build: () -> T): ServerResult<T> =
        try {
            ServerResult.Success(build())
        } catch (_: IllegalArgumentException) {
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        }

    private companion object {
        /** Video items the cache holds. The Item Types page names each of these. */
        const val CACHED_TYPES = "Movie,Episode,Video,MusicVideo"

        const val SERIES_TYPE = "Series"
        const val SEASON_TYPE = "Season"

        /** The box set type: accepted by embydemo (Emby 4.11), which holds none, so the answer is an empty page. */
        const val BOX_SET_TYPE = "BoxSet"

        /** What a box set's member can be to the cache; every other type, and a missing one, is Other. */
        val MEMBER_KINDS =
            mapOf(
                "Movie" to CollectionMemberKind.Movie,
                "Episode" to CollectionMemberKind.Episode,
                "Series" to CollectionMemberKind.Series,
                "Season" to CollectionMemberKind.Season,
                "BoxSet" to CollectionMemberKind.Collection,
            )

        /**
         * Names from the `Fields` list on `GET /Users/{UserId}/Items`. `Tags` is a `BaseItemDto` property and is not
         * in that list, so it is not requested.
         */
        const val ITEM_FIELDS = "DateCreated,Genres,ParentId,ProviderIds,Studios,Taglines"

        const val SERIES_FIELDS = "Genres,ProviderIds,Studios,Taglines"

        /** Documented as whether to hide items behind their box sets. False keeps the movies in the list. */
        val GROUP_OFF = "GroupItemsIntoCollections" to "false"

        val ID_ONLY = listOf("EnableImages" to "false", "EnableUserData" to "false")
    }
}
