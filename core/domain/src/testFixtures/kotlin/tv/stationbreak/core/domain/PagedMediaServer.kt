// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import tv.stationbreak.core.model.CollectionInfo
import tv.stationbreak.core.model.CollectionMember
import tv.stationbreak.core.model.CollectionMemberKind
import tv.stationbreak.core.model.CollectionMemberPage
import tv.stationbreak.core.model.CollectionPage
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryItemsPage
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.SeriesInfo
import tv.stationbreak.core.model.SeriesPage
import tv.stationbreak.core.model.Session
import kotlin.time.Instant

/**
 * The items of one library as a server holds them, in the order it pages them (ADR-0004). A test builds it from a list
 * it can change while a sync runs, or from a generator so a big library is never held whole in memory.
 */
interface LibrarySource {
    /** How many items the library holds now. */
    val size: Int

    /** Up to [limit] items from [startIndex], empty past the end. */
    fun page(
        startIndex: Int,
        limit: Int,
    ): List<MediaItem>

    /** When the server last saved [item]: what a changed-since page compares with. */
    fun savedAt(item: MediaItem): Instant
}

/** A [LibrarySource] over a plain list a test can edit, with a save time per item (the creation date by default). */
class ListLibrarySource(
    val items: MutableList<MediaItem> = mutableListOf(),
) : LibrarySource {
    /** Items saved after they were created, by ID. */
    val saved = mutableMapOf<ItemId, Instant>()

    override val size: Int get() = items.size

    override fun page(
        startIndex: Int,
        limit: Int,
    ): List<MediaItem> = items.drop(startIndex).take(limit)

    override fun savedAt(item: MediaItem): Instant = saved[item.id] ?: item.dateCreated ?: Instant.fromEpochMilliseconds(0)
}

/**
 * The series of one library as a server holds them, in the order it pages them. A test edits [series] and [saved]
 * while a sync runs; a series with no entry in [saved] was saved at the epoch.
 */
class SeriesSource(
    val series: MutableList<SeriesInfo> = mutableListOf(),
) {
    /** When the server last saved a series: what a changed-since page compares with. */
    val saved = mutableMapOf<ItemId, Instant>()

    fun savedAt(series: SeriesInfo): Instant = saved[series.id] ?: Instant.fromEpochMilliseconds(0)
}

/**
 * The BoxSets of an account as a server holds them, in the order it pages them, and each one's direct members. A test
 * edits [collections], [members] and [saved] while a sync runs; a BoxSet with no entry in [saved] was saved at the
 * epoch, and one with no entry in [members] is empty.
 */
class CollectionSource(
    val collections: MutableList<CollectionInfo> = mutableListOf(),
) {
    /** The direct members of each BoxSet, in the order the server pages them. */
    val members = mutableMapOf<ItemId, MutableList<CollectionMember>>()

    /**
     * The seasons the server has, for [PagedMediaServer.seasonIds]. Null means every season that is a member of a BoxSet
     * exists; a list names them, so a season can be a member and gone.
     */
    var seasons: List<ItemId>? = null

    /** When the server last saved a BoxSet: what a changed-since page compares with. */
    val saved = mutableMapOf<ItemId, Instant>()

    fun savedAt(collection: CollectionInfo): Instant = saved[collection.id] ?: Instant.fromEpochMilliseconds(0)
}

/** Which collection call [PagedMediaServer] served. */
enum class CollectionCallKind { Listing, Ids, Seasons, Members }

/** One collection call [PagedMediaServer] served, as it saw it. [collection] is set for a members call only. */
data class PagedCollectionCall(
    val number: Int,
    val kind: CollectionCallKind,
    val collection: ItemId?,
    val startIndex: Int,
    val limit: Int,
    val changedSince: Instant?,
)

/** One call [PagedMediaServer] served, as it saw it. [series] is true for a series call. */
data class PagedCall(
    val number: Int,
    val library: Library,
    val startIndex: Int,
    val limit: Int,
    val changedSince: Instant?,
    val idsOnly: Boolean,
    val series: Boolean = false,
)

/**
 * A [MediaServer] that pages [LibrarySource]s the way the adapter does (the first page carries the total, a page past
 * the end is empty, a changed-since call returns only items saved at or after the moment), for tests of code that walks
 * a library. The rest of the port is [fake]'s. It can be told to misbehave: [respond] sees every call before it is
 * served and may change the library, fail the call or throw (a killed process); [maxItemsPerResponse] makes a larger
 * page fail as the adapter's 1 MiB limit does; [malformed] items fail the decode of any page that holds them.
 * Not thread-safe.
 */
class PagedMediaServer(
    var libraries: List<Library>,
    private val sources: Map<ItemId, LibrarySource>,
    val fake: FakeMediaServer = FakeMediaServer(),
) : MediaServer by fake {
    /** Every items or IDs call, in order. */
    val calls = mutableListOf<PagedCall>()

    /** Runs before each items or IDs call is served. Return an error to fail the call, or null to serve it. */
    var respond: (PagedCall) -> MediaServerError? = { null }

    /** A page asking for more than this many items fails with [MediaServerError.ServerError] (the size limit). */
    var maxItemsPerResponse: Int = Int.MAX_VALUE

    /** A page that includes one of these fails with [MediaServerError.NotAMediaServer] (the strict decode). */
    var malformed: Set<ItemId> = emptySet()

    /** Items the ID listing names but the item pages never return (a listed ID that cannot be fetched). */
    var hiddenFromItems: Set<ItemId> = emptySet()

    /** The series of each library, for [librarySeries] and [librarySeriesIds]. A library with none has no series. */
    val seriesSources = mutableMapOf<ItemId, SeriesSource>()

    /**
     * Series the server holds but its series lists leave out (two series items with one provider id): reachable only
     * by ID through [seriesById]. An ID in neither map is not a series ([seriesById] answers null).
     */
    val hiddenSeriesSources = mutableMapOf<ItemId, SeriesInfo>()

    /** The ID of every [seriesById] call, in order. */
    val seriesByIdCalls = mutableListOf<ItemId>()

    /** Runs before each [seriesById] call is served. Return an error to fail the call, or null to serve it. */
    var respondToSeriesById: (ItemId) -> MediaServerError? = { null }

    /** The account's BoxSets and their members, for [collections], [collectionIds] and [collectionMembers]. */
    var collectionSource = CollectionSource()

    /** Every collection call, in order. */
    val collectionCalls = mutableListOf<PagedCollectionCall>()

    /** Runs before each collection call is served. Return an error to fail the call, or null to serve it. */
    var respondToCollections: (PagedCollectionCall) -> MediaServerError? = { null }

    /** What [libraries] answers, when it should fail. */
    var librariesFailure: MediaServerError? = null

    val itemCalls: List<PagedCall> get() = calls.filter { !it.idsOnly && !it.series }

    /** How many times [libraries] was asked, so a test can pin one listing per run. */
    var librariesCount = 0
        private set

    override suspend fun libraries(session: Session): ServerResult<List<Library>> {
        librariesCount++
        librariesFailure?.let { return ServerResult.Failure(it) }
        return ServerResult.Success(libraries)
    }

    /** Libraries that exist but [libraries] does not list (grouped, or of a kind the app does not use). */
    var extraExistingLibraryIds: Set<ItemId> = emptySet()

    /** What [existingLibraryIds] answers when it should fail; the listing's own failure fails it too. */
    var existingLibraryIdsFailure: MediaServerError? = null

    /** The candidates of every [existingLibraryIds] call, in order. */
    val existingLibraryIdsCalls = mutableListOf<Set<ItemId>>()

    override suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ): ServerResult<Set<ItemId>> {
        existingLibraryIdsCalls += candidates
        (existingLibraryIdsFailure ?: librariesFailure)?.let { return ServerResult.Failure(it) }
        return ServerResult.Success(candidates intersect (libraries.map { it.id }.toSet() + extraExistingLibraryIds))
    }

    override suspend fun libraryItems(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<LibraryItemsPage> {
        require(startIndex >= 0 && limit in 1..MediaServer.MAX_PAGE_SIZE) { "Bad page request" }
        val call = PagedCall(calls.size + 1, library, startIndex, limit, changedSince, idsOnly = false)
        calls += call
        respond(call)?.let { return ServerResult.Failure(it) }
        if (limit > maxItemsPerResponse) return ServerResult.Failure(MediaServerError.ServerError())
        val source = sources.getValue(library.id)
        val items = selected(source, startIndex, limit, changedSince).filter { it.id !in hiddenFromItems }
        if (items.any { it.id in malformed }) return ServerResult.Failure(MediaServerError.NotAMediaServer())
        val total = if (startIndex == 0) totalOf(source, changedSince) else null
        return ServerResult.Success(LibraryItemsPage(startIndex, total, items))
    }

    override suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        require(startIndex >= 0 && limit in 1..MediaServer.MAX_PAGE_SIZE) { "Bad page request" }
        val call = PagedCall(calls.size + 1, library, startIndex, limit, null, idsOnly = true)
        calls += call
        respond(call)?.let { return ServerResult.Failure(it) }
        val source = sources.getValue(library.id)
        val ids = source.page(startIndex, limit).map { it.id }
        return ServerResult.Success(ItemIdPage(startIndex, if (startIndex == 0) source.size else null, ids))
    }

    /** The IDs the signed-in user has played, for [playedItemIds]. */
    val played = mutableSetOf<ItemId>()

    override suspend fun playedItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        require(startIndex >= 0 && limit in 1..MediaServer.MAX_PAGE_SIZE) { "Bad page request" }
        val source = sources.getValue(library.id)
        val ids = if (played.isEmpty()) emptyList() else source.page(0, source.size).map { it.id }.filter { it in played }
        val total = if (startIndex == 0) ids.size else null
        return ServerResult.Success(ItemIdPage(startIndex, total, ids.drop(startIndex).take(limit)))
    }

    override suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<SeriesPage> {
        require(startIndex >= 0 && limit in 1..MediaServer.MAX_PAGE_SIZE) { "Bad page request" }
        val call = PagedCall(calls.size + 1, library, startIndex, limit, changedSince, idsOnly = false, series = true)
        calls += call
        respond(call)?.let { return ServerResult.Failure(it) }
        val source = seriesSources[library.id] ?: SeriesSource()
        val matching = source.series.filter { changedSince == null || source.savedAt(it) >= changedSince }
        val total = if (startIndex == 0) matching.size else null
        val page = matching.drop(startIndex).take(limit)
        if (page.any { it.id in malformed }) return ServerResult.Failure(MediaServerError.NotAMediaServer())
        return ServerResult.Success(SeriesPage(startIndex, total, page))
    }

    override suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        require(startIndex >= 0 && limit in 1..MediaServer.MAX_PAGE_SIZE) { "Bad page request" }
        val call = PagedCall(calls.size + 1, library, startIndex, limit, null, idsOnly = true, series = true)
        calls += call
        respond(call)?.let { return ServerResult.Failure(it) }
        val all = seriesSources[library.id]?.series.orEmpty()
        val ids = all.drop(startIndex).take(limit).map { it.id }
        return ServerResult.Success(ItemIdPage(startIndex, if (startIndex == 0) all.size else null, ids))
    }

    override suspend fun seriesById(
        session: Session,
        id: ItemId,
    ): ServerResult<SeriesInfo?> {
        seriesByIdCalls += id
        respondToSeriesById(id)?.let { return ServerResult.Failure(it) }
        val listed = seriesSources.values.firstNotNullOfOrNull { source -> source.series.firstOrNull { it.id == id } }
        return ServerResult.Success(hiddenSeriesSources[id] ?: listed)
    }

    override suspend fun collections(
        session: Session,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<CollectionPage> {
        val call = collectionCall(CollectionCallKind.Listing, null, startIndex, limit, changedSince)
        respondToCollections(call)?.let { return ServerResult.Failure(it) }
        val source = collectionSource
        val matching = source.collections.filter { changedSince == null || source.savedAt(it) >= changedSince }
        val total = if (startIndex == 0) matching.size else null
        return ServerResult.Success(CollectionPage(startIndex, total, matching.drop(startIndex).take(limit)))
    }

    override suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        val call = collectionCall(CollectionCallKind.Ids, null, startIndex, limit, null)
        respondToCollections(call)?.let { return ServerResult.Failure(it) }
        val all = collectionSource.collections
        val ids = all.drop(startIndex).take(limit).map { it.id }
        return ServerResult.Success(ItemIdPage(startIndex, if (startIndex == 0) all.size else null, ids))
    }

    override suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        val call = collectionCall(CollectionCallKind.Seasons, null, startIndex, limit, null)
        respondToCollections(call)?.let { return ServerResult.Failure(it) }
        val source = collectionSource
        val all =
            source.seasons
                ?: source.members.values
                    .flatten()
                    .filter { it.kind == CollectionMemberKind.Season }
                    .map { it.id }
                    .distinct()
        val ids = all.drop(startIndex).take(limit)
        return ServerResult.Success(ItemIdPage(startIndex, if (startIndex == 0) all.size else null, ids))
    }

    override suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ): ServerResult<CollectionMemberPage> {
        val call = collectionCall(CollectionCallKind.Members, collection, startIndex, limit, null)
        respondToCollections(call)?.let { return ServerResult.Failure(it) }
        val all = collectionSource.members[collection].orEmpty()
        val members = all.drop(startIndex).take(limit)
        return ServerResult.Success(CollectionMemberPage(startIndex, if (startIndex == 0) all.size else null, members))
    }

    private fun collectionCall(
        kind: CollectionCallKind,
        collection: ItemId?,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): PagedCollectionCall {
        require(startIndex >= 0 && limit in 1..MediaServer.MAX_PAGE_SIZE) { "Bad page request" }
        return PagedCollectionCall(collectionCalls.size + 1, kind, collection, startIndex, limit, changedSince)
            .also { collectionCalls += it }
    }

    private fun selected(
        source: LibrarySource,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): List<MediaItem> =
        if (changedSince == null) {
            source.page(startIndex, limit)
        } else {
            changed(source, changedSince).drop(startIndex).take(limit).toList()
        }

    private fun totalOf(
        source: LibrarySource,
        changedSince: Instant?,
    ): Int = if (changedSince == null) source.size else changed(source, changedSince).count()

    // Read in chunks, so a generated library is never held whole.
    private fun changed(
        source: LibrarySource,
        since: Instant,
    ): Sequence<MediaItem> =
        sequence {
            var start = 0
            while (start < source.size) {
                yieldAll(source.page(start, CHUNK))
                start += CHUNK
            }
        }.filter { source.savedAt(it) >= since }

    private companion object {
        const val CHUNK = 500
    }
}
