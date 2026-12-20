// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.json.JsonObject
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CollectionInfo
import tv.stationbreak.core.model.CollectionMember
import tv.stationbreak.core.model.CollectionMemberKind
import tv.stationbreak.core.model.CollectionMemberPage
import tv.stationbreak.core.model.CollectionPage
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import kotlin.time.Instant

/**
 * The port's `collections`, `collectionIds` and `collectionMembers` (ADR-0036 section 4) over a [listing] bound to the
 * chosen server, with its token.
 *
 * Plex keeps collections per library section, so `collections` reads those of every section the adapter lists, one
 * section after the other, as one list sorted by name then id: the start index counts across sections, and the total
 * is on the first page only. The count is small, so each call reads them all (windows of
 * [MediaServer.MAX_PAGE_SIZE]) and slices; more than [MAX_COLLECTIONS] is a [MediaServerError.ServerError] and never
 * a silently short list. `changedSince` is applied here to each collection's `updatedAt` (one with none is kept), not
 * sent to the server. Members are the direct children (`collectionMembers`); Plex has no nested collections.
 *
 * Seen on a real server (read-only, #1505): both paths answer 200. A section's `collections` list has `size` and no
 * `totalSize` (hence reading until a short window), and an entry has `ratingKey`, `title`, `type` collection,
 * `subtype`, `childCount` and `updatedAt`; an empty section has `size` 0 and no `Metadata`. `children` are full item
 * `Metadata` in the server's own order (not by title), and the container attributes give `size` and `totalSize`. The server
 * also accepts `updatedAt>=` on the list; it is not used here, because filtering here covers a collection with no
 * `updatedAt`. `subtype` is not read.
 *
 * **To verify on a real server:** whether a collection's `updatedAt` moves when its members change (the sync's
 * changed-since reading relies on it), and a collection in a Shows section.
 */
internal class PlexCollections(
    private val listing: PlexListing,
    private val libraries: PlexLibraryClient,
) {
    suspend fun collections(
        token: AccessToken,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<CollectionPage> {
        checkPage(startIndex, limit)
        return when (val all = all(token)) {
            is ServerResult.Failure -> {
                all
            }

            is ServerResult.Success -> {
                val kept = all.value.filter { changed(it, changedSince) }
                val page = kept.drop(startIndex).take(limit).map { CollectionInfo(it.id, it.name) }
                ServerResult.Success(CollectionPage(startIndex, kept.size.takeIf { startIndex == 0 }, page))
            }
        }
    }

    suspend fun collectionIds(
        token: AccessToken,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        checkPage(startIndex, limit)
        return when (val all = all(token)) {
            is ServerResult.Failure -> {
                all
            }

            is ServerResult.Success -> {
                val ids = all.value.map { it.id }
                val total = ids.size.takeIf { startIndex == 0 }
                ServerResult.Success(ItemIdPage(startIndex, total, ids.drop(startIndex).take(limit)))
            }
        }
    }

    suspend fun members(
        token: AccessToken,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ): ServerResult<CollectionMemberPage> {
        checkPage(startIndex, limit)
        val endpoint = PlexCollectionEndpoints.children(collection, startIndex, limit)
        return when (val got = listing.read(token, endpoint, limit, needTotal = startIndex == 0)) {
            is ServerResult.Failure -> {
                got
            }

            is ServerResult.Success -> {
                val members =
                    got.value.entries
                        .mapNotNull(::member)
                        .distinctBy { it.id }
                ServerResult.Success(CollectionMemberPage(startIndex, got.value.total, members))
            }
        }
    }

    private class Found(
        val id: ItemId,
        val name: String,
        val changedAt: Instant?,
    )

    private suspend fun all(token: AccessToken): ServerResult<List<Found>> =
        when (val listed = libraries.libraries(token)) {
            is ServerResult.Failure -> {
                listed
            }

            is ServerResult.Success -> {
                val found = mutableListOf<Found>()
                val sections = listed.value.map { it.id }
                val failed = sections.firstNotNullOfOrNull { readSection(token, it, found) }
                failed ?: ServerResult.Success(sorted(found))
            }
        }

    // One with no `updatedAt` is kept: nothing says it did not change.
    private fun changed(
        found: Found,
        since: Instant?,
    ) = since == null || found.changedAt?.let { it >= since } != false

    private fun sorted(found: List<Found>): List<Found> {
        val byName = compareBy<Found>({ it.name.lowercase() }, { it.id.value })
        return found.sortedWith(byName)
    }

    // Adds the section's collections to [into]; a failure (or too many) is returned, null is success.
    private suspend fun readSection(
        token: AccessToken,
        section: ItemId,
        into: MutableList<Found>,
    ): ServerResult.Failure? {
        var start = 0
        var failure: ServerResult.Failure? = null
        var more = true
        while (more && failure == null) {
            val size = MediaServer.MAX_PAGE_SIZE
            val read = listing.read(token, PlexCollectionEndpoints.inSection(section, start, size), size, false)
            if (read is ServerResult.Failure) {
                failure = read
            } else {
                val entries = (read as ServerResult.Success).value.entries
                into += entries.mapNotNull(::found)
                start += entries.size
                more = entries.size == size
                if (into.size > MAX_COLLECTIONS) failure = ServerResult.Failure(MediaServerError.ServerError())
            }
        }
        return failure
    }

    private fun found(entry: JsonObject): Found? {
        val id = itemId(entry["ratingKey"]) ?: return null
        return Found(id, text(entry["title"]).orEmpty(), number(entry["updatedAt"])?.let(::instant))
    }

    private fun member(entry: JsonObject): CollectionMember? {
        val id = itemId(entry["ratingKey"]) ?: return null
        return CollectionMember(id, KINDS[text(entry["type"])] ?: CollectionMemberKind.Other)
    }

    private companion object {
        const val MAX_COLLECTIONS = 5_000
        val KINDS =
            mapOf(
                "movie" to CollectionMemberKind.Movie,
                "show" to CollectionMemberKind.Series,
                "season" to CollectionMemberKind.Season,
                "episode" to CollectionMemberKind.Episode,
                "collection" to CollectionMemberKind.Collection,
            )
    }
}

/** The two collection reads, with the paging window in the container headers like every list here (#1505). */
internal object PlexCollectionEndpoints {
    /** `GET /library/sections/{id}/collections`: one window of a section's collections. */
    fun inSection(
        section: ItemId,
        start: Int,
        size: Int,
    ) = PlexEndpoint("GET", listOf("library", "sections", section.value, "collections"), headers = window(start, size))

    /** `GET /library/collections/{id}/children`: one window of a collection's direct members. */
    fun children(
        collection: ItemId,
        start: Int,
        size: Int,
    ): PlexEndpoint {
        val path = listOf("library", "collections", collection.value, "children")
        return PlexEndpoint("GET", path, headers = window(start, size))
    }

    private fun window(
        start: Int,
        size: Int,
    ) = listOf("X-Plex-Container-Start" to start.toString(), "X-Plex-Container-Size" to size.toString())
}
