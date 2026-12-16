// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.CollectionInfo
import tv.stationbreak.core.model.CollectionMember
import tv.stationbreak.core.model.CollectionMemberKind
import tv.stationbreak.core.model.CollectionMemberPage
import tv.stationbreak.core.model.CollectionPage
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.ItemPage
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryItemsPage
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.SeriesInfo
import tv.stationbreak.core.model.SeriesPage
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery
import tv.stationbreak.core.model.UserItemState
import tv.stationbreak.core.model.canonicalItemId
import tv.stationbreak.core.model.cleanStudioName
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.TreeMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * The libraries, items, playback-info and reporting calls (S0.3.3, R2). All of them go through [AuthorizedCall], so the
 * cleartext gate, the token binding, the no-redirect client and the header rules apply as they do to sign-out. Answers
 * are read into the small lenient DTOs in `Wire.kt`, and anything that is not a plain value of the domain model (a URL,
 * a file path, a key) is dropped there.
 */
@Suppress("TooManyFunctions") // One class for the media surface (libraries, items, playback, reports).
internal class MediaCalls(
    private val calls: AuthorizedCall,
    private val deviceIds: DeviceIdProvider,
) {
    // `includeHidden`: a library the user hid from the server's home screen is still listed (spec 26, Task 4.5).
    suspend fun libraries(session: Session): ServerResult<List<Library>> =
        calls.send(session, Endpoint.get("UserViews", listOf("includeHidden" to "true"))).flatMap { text ->
            Wire.parse(text, ViewsDto.serializer()).flatMap { views ->
                convert { views.items.mapNotNull(::library) }
            }
        }

    // Asks for the items with these IDs, as the signed-in user: a library that exists and is reachable comes back
    // whatever its kind and however the user's views are set up. Nothing else is read from the answer but the IDs.
    suspend fun existingLibraryIds(
        session: Session,
        candidates: Set<ItemId>,
    ): ServerResult<Set<ItemId>> {
        if (candidates.isEmpty()) return ServerResult.Success(emptySet())
        val query =
            listOf(
                "userId" to session.userId.value,
                "ids" to candidates.joinToString(",") { it.value },
                "limit" to candidates.size.toString(),
                "enableTotalRecordCount" to "false",
                "enableImages" to "false",
                "enableUserData" to "false",
            )
        return calls.send(session, Endpoint.get("Items", query)).flatMap { text ->
            Wire.parse(text, IdsDto.serializer()).flatMap { found ->
                convert {
                    found.items
                        .map { ItemId(it.id) }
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
        require(startIndex >= 0) { "startIndex can't be negative" }
        require(limit in 1..MediaServer.MAX_PAGE_SIZE) { "limit must be 1 to ${MediaServer.MAX_PAGE_SIZE}" }
        val query =
            listOf(
                "parentId" to library.id.value,
                "startIndex" to startIndex.toString(),
                "limit" to limit.toString(),
                "sortBy" to "SortName",
                "sortOrder" to "Ascending",
                COLLAPSE_BOX_SETS_OFF,
            )
        return calls.send(session, Endpoint.get("Items", query)).flatMap { text ->
            Wire.parse(text, ItemsDto.serializer()).flatMap { page ->
                convert { ItemPage(page.totalRecordCount ?: 0, page.startIndex, page.items.map(::toMediaItem)) }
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
        val query =
            recursiveQuery(library, startIndex, limit) +
                listOfNotNull(
                    "fields" to ITEM_FIELDS,
                    changedSince?.let { "minDateLastSaved" to utcMillis(it) },
                )
        return calls.send(session, Endpoint.get("Items", query)).flatMap { text ->
            Wire.parse(text, ItemsDto.serializer()).flatMap { page ->
                firstPageTotal(startIndex, page.totalRecordCount).flatMap { total ->
                    convert { LibraryItemsPage(startIndex, total, page.items.map(::toMediaItem)) }
                }
            }
        }
    }

    suspend fun libraryItemIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = idListing(session, library, startIndex, limit, CACHED_TYPES)

    suspend fun librarySeries(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        changedSince: Instant?,
    ): ServerResult<SeriesPage> {
        val query =
            recursiveQuery(library, startIndex, limit, SERIES_TYPE) +
                listOfNotNull(
                    "fields" to SERIES_FIELDS,
                    changedSince?.let { "minDateLastSaved" to utcMillis(it) },
                )
        return calls.send(session, Endpoint.get("Items", query)).flatMap { text ->
            Wire.parse(text, SeriesItemsDto.serializer()).flatMap { page ->
                firstPageTotal(startIndex, page.totalRecordCount).flatMap { total ->
                    convert { SeriesPage(startIndex, total, page.items.map(::toSeriesInfo)) }
                }
            }
        }
    }

    suspend fun librarySeriesIds(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> =
        idPage(
            session,
            recursiveQuery(library, startIndex, limit, SERIES_TYPE) + ID_ONLY,
            startIndex,
            ::canonicalItemId,
        )

    /**
     * One series by its id as the signed-in user (`GET /Items/{id}?userId=`, as `itemDetails` asks). A by-id read
     * still answers for a
     * series the list queries collapse away. A 404, or an item of another type, is "no such series" (null).
     */
    suspend fun seriesById(
        session: Session,
        id: ItemId,
    ): ServerResult<SeriesInfo?> {
        val query = listOf("userId" to session.userId.value, "fields" to SERIES_FIELDS)
        val endpoint = Endpoint.get("Items/${id.value}", query)
        return when (val answer = calls.send(session, endpoint)) {
            is ServerResult.Failure -> {
                if (answer.error is MediaServerError.NotFound) ServerResult.Success(null) else answer
            }

            is ServerResult.Success -> {
                Wire.parse(answer.value, ItemTypeDto.serializer()).flatMap { typed ->
                    if (typed.type != SERIES_TYPE) {
                        ServerResult.Success(null)
                    } else {
                        Wire.parse(answer.value, SeriesDto.serializer()).flatMap { convert { toSeriesInfo(it) } }
                    }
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
        val query =
            boxSetQuery(startIndex, limit) + listOfNotNull(changedSince?.let { "minDateLastSaved" to utcMillis(it) })
        return calls.send(session, Endpoint.get("Items", query)).flatMap { text ->
            Wire.parse(text, CollectionsDto.serializer()).flatMap { page ->
                firstPageTotal(startIndex, page.totalRecordCount).flatMap { total ->
                    convert { CollectionPage(startIndex, total, page.items.map(::toCollectionInfo)) }
                }
            }
        }
    }

    suspend fun collectionIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> = idPage(session, boxSetQuery(startIndex, limit), startIndex)

    /** Every season the account can see, in any library: the IDs a deleted season is missing from. */
    suspend fun seasonIds(
        session: Session,
        startIndex: Int,
        limit: Int,
    ): ServerResult<ItemIdPage> {
        val types = listOf("recursive" to "true", "includeItemTypes" to SEASON_TYPE)
        return idPage(session, types + pagedQuery(startIndex, limit) + NO_EXTRAS, startIndex)
    }

    suspend fun collectionMembers(
        session: Session,
        collection: ItemId,
        startIndex: Int,
        limit: Int,
    ): ServerResult<CollectionMemberPage> {
        // The direct children only: a recursive call would flatten nested BoxSets into the member list.
        val query = listOf("parentId" to collection.value) + pagedQuery(startIndex, limit) + NO_EXTRAS
        return calls.send(session, Endpoint.get("Items", query)).flatMap { text ->
            Wire.parse(text, CollectionMembersDto.serializer()).flatMap { page ->
                firstPageTotal(startIndex, page.totalRecordCount).flatMap { total ->
                    convert { CollectionMemberPage(startIndex, total, page.items.map(::toCollectionMember)) }
                }
            }
        }
    }

    /** Every BoxSet the account can see, in any place: no `parentId`, because a collection is under no library. */
    private fun boxSetQuery(
        startIndex: Int,
        limit: Int,
    ): List<Pair<String, String>> =
        listOf("recursive" to "true", "includeItemTypes" to BOX_SET_TYPE) + pagedQuery(startIndex, limit) + NO_EXTRAS

    private suspend fun idListing(
        session: Session,
        library: Library,
        startIndex: Int,
        limit: Int,
        types: String,
    ): ServerResult<ItemIdPage> {
        val query = recursiveQuery(library, startIndex, limit, types) + ID_ONLY
        return idPage(session, query, startIndex)
    }

    private suspend fun idPage(
        session: Session,
        query: List<Pair<String, String>>,
        startIndex: Int,
        toId: (String) -> ItemId = ::ItemId,
    ): ServerResult<ItemIdPage> =
        calls.send(session, Endpoint.get("Items", query)).flatMap { text ->
            Wire.parse(text, ItemIdsDto.serializer()).flatMap { page ->
                firstPageTotal(startIndex, page.totalRecordCount).flatMap { total ->
                    convert { ItemIdPage(startIndex, total, page.items.map { toId(it.id) }) }
                }
            }
        }

    /**
     * The query the cache calls share: the library's items of [types] at any depth, in a stable order. The total
     * count is asked for on the first page only, because the server counts the whole library for it.
     */
    private fun recursiveQuery(
        library: Library,
        startIndex: Int,
        limit: Int,
        types: String = CACHED_TYPES,
    ): List<Pair<String, String>> =
        listOf(
            "parentId" to library.id.value,
            "recursive" to "true",
            "includeItemTypes" to types,
            COLLAPSE_BOX_SETS_OFF,
        ) + pagedQuery(startIndex, limit)

    /**
     * The paging every cache call shares, after the argument checks: a stable order and the total asked for on the
     * first page only. Jellyfin 12 has no sort by ID (an unknown key is ignored), but it breaks every tie on the ID, in
     * ascending order whatever the direction (contract test: tiedNamesPageStably), so this order is total.
     */
    private fun pagedQuery(
        startIndex: Int,
        limit: Int,
    ): List<Pair<String, String>> {
        require(startIndex >= 0) { "startIndex can't be negative" }
        require(limit in 1..MediaServer.MAX_PAGE_SIZE) { "limit must be 1 to ${MediaServer.MAX_PAGE_SIZE}" }
        return listOf(
            "sortBy" to "SortName",
            "sortOrder" to "Ascending",
            "startIndex" to startIndex.toString(),
            "limit" to limit.toString(),
            "enableTotalRecordCount" to (startIndex == 0).toString(),
        )
    }

    /**
     * The total for a page: asked for, and so required, on the first page; never asked for, and so null, after it.
     * A first page without one is not an empty library, it is an answer we can't trust, so the page fails.
     */
    private fun firstPageTotal(
        startIndex: Int,
        total: Int?,
    ): ServerResult<Int?> =
        when {
            startIndex != 0 -> ServerResult.Success(null)
            total == null -> ServerResult.Failure(MediaServerError.ServerError())
            else -> ServerResult.Success(total)
        }

    /** The moment as UTC text with millisecond precision, which is as fine as the server reads. */
    private fun utcMillis(at: Instant): String = Instant.fromEpochMilliseconds(at.toEpochMilliseconds()).toString()

    suspend fun playbackInfo(
        session: Session,
        item: ItemId,
        request: PlaybackRequest,
    ): ServerResult<PlaybackInfo> {
        val body = DeviceProfiles.body(request, session.userId)
        return calls.send(session, Endpoint.post("Items/${item.value}/PlaybackInfo", body)).flatMap { text ->
            Wire.parse(text, PlaybackInfoDto.serializer()).flatMap { info ->
                if (info.errorCode != null) {
                    ServerResult.Failure(MediaServerError.ServerError())
                } else {
                    convert { playbackInfo(session.address, item, info) }
                }
            }
        }
    }

    /**
     * Stops the server's encode for [playSession] (`DELETE /Videos/ActiveEncodings`). An encode that is already gone
     * (a 404) is what was wanted, so it is success.
     */
    suspend fun stopEncoding(
        session: Session,
        playSession: PlaySessionId,
    ): ServerResult<Unit> {
        val query = listOf("DeviceId" to deviceIds.deviceId(), "PlaySessionId" to playSession.value)
        val answer = calls.send(session, Endpoint("DELETE", "Videos/ActiveEncodings", query))
        val gone = answer is ServerResult.Failure && answer.error is MediaServerError.NotFound
        return if (answer is ServerResult.Failure && !gone) answer else ServerResult.Success(Unit)
    }

    suspend fun report(
        session: Session,
        path: String,
        report: PlaybackReport,
        withPaused: Boolean,
        failed: Boolean = false,
    ): ServerResult<Unit> {
        val body =
            PlaybackReportDto(
                itemId = report.itemId.value,
                mediaSourceId = report.sourceId.value,
                positionTicks = PlaybackTicks.of(report.position),
                playSessionId = report.playSessionId?.value,
                isPaused = if (withPaused) report.isPaused else null,
                playMethod = if (withPaused) report.playMethod?.name else null,
                canSeek = if (withPaused) report.canSeek else null,
                failed = failed.takeIf { it },
            )
        val endpoint = Endpoint.post(path, Wire.encode(PlaybackReportDto.serializer(), body))
        return calls.send(session, endpoint).map { }
    }

    suspend fun userData(
        session: Session,
        itemId: ItemId,
    ): ServerResult<UserItemState> =
        calls.send(session, Endpoint.get("UserItems/${itemId.value}/UserData")).flatMap { text ->
            Wire.parse(text, UserDataDto.serializer()).map { dto ->
                UserItemState(duration(dto.playbackPositionTicks) ?: Duration.ZERO, dto.played)
            }
        }

    suspend fun itemDetails(
        session: Session,
        itemId: ItemId,
    ): ServerResult<ItemDetails> {
        // One call: the tracks ride on it as MediaSources, so the panel never makes a second request. The rating, the
        // scores and the image tags come with every item, as OfficialRating does for the sync's own call, so none is
        // named here: a name the server did not know could cost the whole answer.
        val fields = "Overview,Genres,MediaSources"
        val query = listOf("userId" to session.userId.value, "fields" to fields)
        return calls.send(session, Endpoint.get("Items/${itemId.value}", query)).flatMap { text ->
            Wire.parse(text, ItemDetailsDto.serializer()).map { dto -> ItemDetailsMapper.map(itemId, dto, ::duration) }
        }
    }

    suspend fun logo(
        session: Session,
        logo: ItemLogo,
        maxHeight: Int,
    ): ServerResult<ByteArray> {
        val query = listOf("tag" to logo.tag, "maxHeight" to maxHeight.coerceIn(1, MAX_LOGO_HEIGHT).toString())
        return calls.sendImage(session, Endpoint.get("Items/${logo.owner.value}/Images/Logo", query))
    }

    suspend fun markPlayed(
        session: Session,
        itemId: ItemId,
    ): ServerResult<Unit> = calls.send(session, Endpoint.post("UserPlayedItems/${itemId.value}")).map { }

    private inline fun <T> convert(build: () -> T): ServerResult<T> =
        try {
            ServerResult.Success(build())
        } catch (_: IllegalArgumentException) {
            // A blank or unsafe ID in an otherwise well-formed answer.
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        }

    private fun library(view: ViewDto): Library? {
        val kind = kind(view.collectionType) ?: return null
        return Library(ItemId(view.id), view.name, kind)
    }

    private fun playbackInfo(
        address: ServerAddress,
        item: ItemId,
        info: PlaybackInfoDto,
    ): PlaybackInfo {
        val playSession = info.playSessionId?.takeIf { it.isNotBlank() }?.let(::PlaySessionId)
        return PlaybackInfo(
            itemId = item,
            playSessionId = playSession,
            sources = info.mediaSources.map(::source),
            streams = HlsUrls(address, item, playSession),
        )
    }

    private fun source(dto: MediaSourceDto): MediaSource =
        MediaSource(
            id = MediaSourceId(dto.id),
            name = dto.name,
            container = dto.container,
            runtime = dto.runTimeTicks?.let(::duration),
            supportsDirectPlay = dto.supportsDirectPlay,
            supportsDirectStream = dto.supportsDirectStream,
            supportsTranscoding = dto.supportsTranscoding,
            streams = streams(dto.mediaStreams),
            defaultAudioIndex = dto.defaultAudioStreamIndex,
            defaultSubtitleIndex = dto.defaultSubtitleStreamIndex,
            bitrate = dto.bitrate?.coerceIn(0L, Int.MAX_VALUE.toLong())?.toInt(),
            transcodeReasons = reasons(dto.transcodeReasons),
            sizeBytes = (dto.size as? JsonPrimitive)?.takeUnless { it.isString }?.longOrNull?.takeIf { it > 0 },
        )

    /**
     * Video, audio and subtitle tracks; any other kind (an embedded picture, a data track) is dropped. Each embedded
     * track also gets its position among the embedded tracks of its kind, counted over the list as the server sent it
     * (a track with no index can't be chosen, but it is still a track in the file, so it holds its place).
     */
    private fun streams(dtos: List<MediaStreamDto>): List<MediaStreamInfo> {
        val seen = mutableMapOf<StreamKind, Int>()
        return dtos.mapNotNull { dto ->
            val kind = STREAM_KINDS[dto.type] ?: return@mapNotNull null
            val external = kind == StreamKind.SUBTITLE && dto.isExternal
            val position = if (external) null else seen.getOrDefault(kind, 0).also { seen[kind] = it + 1 }
            stream(dto, kind, position)
        }
    }

    private fun stream(
        dto: MediaStreamDto,
        kind: StreamKind,
        position: Int?,
    ): MediaStreamInfo? {
        val index = dto.index ?: return null
        val delivery = DELIVERY_METHODS[dto.deliveryMethod] ?: SubtitleDelivery.NONE
        return MediaStreamInfo(
            index = index,
            kind = kind,
            codec = Codecs.normalize(dto.codec),
            language = dto.language,
            channels = dto.channels,
            width = dto.width,
            height = dto.height,
            isExternal = dto.isExternal,
            isDefault = dto.isDefault,
            isForced = dto.isForced,
            delivery = delivery.takeIf { kind == StreamKind.SUBTITLE },
            positionInKind = position,
            // Video facts only. Level is level_idc as sent (h264 41 = 4.1, hevc 153 = 5.1), the probe's unit.
            videoProfile = Codecs.normalize(dto.profile).takeIf { kind == StreamKind.VIDEO },
            videoLevel = number(dto.level).takeIf { kind == StreamKind.VIDEO },
            bitDepth = number(dto.bitDepth).takeIf { kind == StreamKind.VIDEO },
            title = dto.title?.takeIf { it.isNotBlank() },
            displayTitle = dto.displayTitle?.takeIf { it.isNotBlank() },
            isHearingImpaired = dto.isHearingImpaired,
            frameRate = (rate(dto.realFrameRate) ?: rate(dto.averageFrameRate)).takeIf { kind == StreamKind.VIDEO },
            sampleRate = number(dto.sampleRate)?.takeIf { kind == StreamKind.AUDIO && it > 0 },
        )
    }

    private fun number(value: JsonElement?): Int? = (value as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull

    /** A positive, finite rate the server sent as a number; anything else is no fact. */
    private fun rate(value: JsonElement?): Double? =
        (value as? JsonPrimitive)?.takeUnless { it.isString }?.doubleOrNull?.takeIf { it.isFinite() && it > 0.0 }

    private fun reasons(value: JsonElement?): Set<String> =
        when (value) {
            is JsonArray -> {
                value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.toSet()
            }

            is JsonPrimitive -> {
                value.contentOrNull
                    .orEmpty()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }

            else -> {
                emptySet()
            }
        }

    private companion object {
        /**
         * With the user's "group movies into collections" setting on, the server hides a BoxSet's movies behind the
         * BoxSet unless an item call says otherwise. Every item call says so (spec 10, Vimes H5), so the cache lists
         * the movies whatever the setting.
         */
        val COLLAPSE_BOX_SETS_OFF = "collapseBoxSetItems" to "false"

        /** The tallest logo a caller may ask the server for, so a bad value cannot ask for a huge image. */
        const val MAX_LOGO_HEIGHT = 1024

        /** The video kinds the cache holds (spec 06): never series, seasons, folders or collections. */
        const val CACHED_TYPES = "Movie,Episode,Video,MusicVideo"

        /**
         * The optional fields the cache needs. `DateLastSaved` is not among them: neither 12.1 nor 12.2 returns it,
         * even when asked (contract test). The rest (production year, premiere date, rating, series, season and episode
         * numbers, runtime) come with every item, so asking for more would only make the answer bigger. Every name here
         * must be one of Jellyfin's `ItemFields`: `PremiereDate` isn't, and 12.x logged an exception for each call that
         * asked for it (#775).
         */
        const val ITEM_FIELDS = "DateCreated,Genres,Tags,Studios,ParentId,ProviderIds"

        /** The series calls (spec 10): only Series, never an episode, with the two fields a rule matches on. */
        const val SERIES_TYPE = "Series"

        /** `OfficialRating` and the name come with every item, so a series needs only these three asked for. */
        const val SERIES_FIELDS = "Genres,Tags,Studios,ProviderIds"

        /** The collection calls (spec 10, Unit 2): BoxSets, listed and read by their members. */
        const val BOX_SET_TYPE = "BoxSet"
        const val SEASON_TYPE = "Season"

        /**
         * What the ID listing leaves out. Images and user data are most of an item's bytes and the ID check reads
         * neither: on 12.1 and 12.2 a 6-item page measured 7.5 kB with the cache fields, 5.9 kB bare, 4.0 kB without
         * images and 2.9 kB without images and user data. Those sizes were measured before `ProviderIds` was asked
         * for and have not been re-measured (the contract suite does not measure page sizes): the "with the cache
         * fields" figure is now short by the provider ids, at most eight short entries per item ([providerIdsOf]),
         * so a 200-item page (`MediaServer.MAX_PAGE_SIZE`) stays far inside the 1 MiB answer limit; `PageSizeLimitTest`
         * checks that with a realistic ten-entry object.
         */
        val ID_ONLY = listOf("enableImages" to "false", "enableUserData" to "false")

        /**
         * The collection calls read IDs, names and types, so they ask for no images, no user data and no fields
         * (Jellyfin issue #18069: out-of-memory on a huge collection library on 12.1). They send the item calls' flag
         * too, so the "group movies into collections" setting can't hide a member behind its BoxSet.
         */
        val NO_EXTRAS = ID_ONLY + COLLAPSE_BOX_SETS_OFF

        /**
         * The wire values of the collection types worth a channel. An absent type is mixed content (checked against
         * the real servers by the contract suite, OQ3). A type that is present but unknown is dropped, never read as
         * absent.
         */
        fun kind(collectionType: String?): LibraryKind? =
            if (collectionType == null) {
                LibraryKind.Mixed
            } else {
                when (collectionType) {
                    "movies" -> LibraryKind.Movies
                    "tvshows" -> LibraryKind.TvShows
                    "homevideos" -> LibraryKind.HomeVideos
                    "musicvideos" -> LibraryKind.MusicVideos
                    else -> null
                }
            }
    }
}

/** The 100 ns units the server counts playback in. */
internal object PlaybackTicks {
    private const val NANOS_PER_TICK = 100L

    /** [position] in ticks; negative is zero, and a huge one can't overflow because nanoseconds are divided down. */
    fun of(position: Duration): Long = if (position.isNegative()) 0L else position.inWholeNanoseconds / NANOS_PER_TICK
}

/** One server item as the domain model's item. Dates and runtimes follow rules format v1, "Scheduler inputs". */
internal fun toMediaItem(dto: ItemDto): MediaItem =
    MediaItem(
        id = ItemId(dto.id),
        name = dto.name,
        kind = ITEM_KINDS[dto.type] ?: ItemKind.Other,
        runtime = dto.runTimeTicks?.let(::duration),
        parentId = dto.parentId?.let(::ItemId),
        dateCreated = createdAtOf(dto.dateCreated),
        premiereDate = premiereDateOf(dto.premiereDate),
        productionYear = dto.productionYear,
        officialRating = dto.officialRating,
        genres = dto.genres.orEmpty(),
        tags = dto.tags.orEmpty(),
        studios = studiosOf(dto.studios),
        providerIds = providerIdsOf(dto.providerIds),
        seriesId = dto.seriesId?.let(::canonicalItemId),
        seasonId = dto.seasonId?.let(::ItemId),
        seriesName = dto.seriesName,
        seasonNumber = dto.seasonNumber,
        episodeNumber = dto.episodeNumber,
    )

/** One BoxSet of a page: its ID and the name a person gave it. */
internal fun toCollectionInfo(dto: CollectionDto): CollectionInfo = CollectionInfo(ItemId(dto.id), dto.name)

/** One member of a BoxSet: its ID and what the server says it is. Only the type is read, never the item. */
internal fun toCollectionMember(dto: CollectionMemberDto): CollectionMember =
    CollectionMember(ItemId(dto.id), MEMBER_KINDS[dto.type] ?: CollectionMemberKind.Other)

/** One series of a page. The rating is passed on exactly as the server sent it: never trimmed, never blank-to-null. */
internal fun toSeriesInfo(dto: SeriesDto): SeriesInfo =
    SeriesInfo(
        id = canonicalItemId(dto.id),
        name = dto.name,
        officialRating = dto.officialRating,
        genres = dto.genres.orEmpty(),
        tags = dto.tags.orEmpty(),
        studios = studiosOf(dto.studios),
        providerIds = providerIdsOf(dto.providerIds),
    )

/** The most studios kept for one item or series; a real title has a handful, so more is a malformed answer. */
internal const val STUDIOS_MAX = 16

/** The longest studio name kept, in characters. */
private const val STUDIO_NAME_MAX = 256

/**
 * The studio names of [raw], in the server's order and spelling (no case fold). A null entry, or one with a null or
 * blank name, is dropped, and so is a name over 256 characters: a cut name could match the wrong studio. Each name is
 * cleaned as it enters the cache ([cleanStudioName]: control, bidi and other format characters and lone
 * surrogates removed, then trimmed), so a future display and the kid hold's matcher see the same text; a name with
 * nothing left is dropped. At most [STUDIOS_MAX] are kept.
 */
internal fun studiosOf(raw: List<StudioDto?>?): List<String> {
    if (raw.isNullOrEmpty()) return emptyList()
    val names = ArrayList<String>(minOf(raw.size, STUDIOS_MAX))
    for (studio in raw) {
        val text = studio?.name
        val name = text?.takeIf { it.length <= STUDIO_NAME_MAX }?.let(::cleanStudioName)?.takeIf { it.isNotEmpty() }
        if (name != null) {
            names.add(name)
            if (names.size == STUDIOS_MAX) break
        }
    }
    return names
}

/** The most provider ids kept for one item or series. */
internal const val PROVIDER_IDS_MAX = 8

/** The longest provider id value kept, in characters: a cut id could match the wrong title. */
private const val PROVIDER_ID_VALUE_MAX = 64

/** The longest provider id key kept, in characters. */
internal const val PROVIDER_ID_KEY_MAX = 32

/** The providers a re-match trusts most: kept first when present, whatever else the server sends. */
private val PREFERRED_PROVIDERS = listOf("imdb", "tmdb", "tvdb")

private val PROVIDER_KEY = Regex("[a-z0-9._-]{1,$PROVIDER_ID_KEY_MAX}")

/** Printable ASCII (U+0021 to U+007E), no spaces, `;` or `=`, at most 64 characters: safe for `k=v;k=v` storage. */
private fun usableProviderId(value: String): Boolean =
    value.isNotBlank() &&
        value.length <= PROVIDER_ID_VALUE_MAX &&
        value.all { it in '!'..'~' && it != ';' && it != '=' }

/**
 * The provider ids of [raw] (the server's `ProviderIds` object: provider name to id). Keys are lower-cased and kept
 * only if they match `[a-z0-9._-]{1,32}`. A value is kept only if it is text, not blank, at most 64 characters and
 * printable ASCII (U+0021 to U+007E), no spaces, `;` or `=`; an entry that fails either test is dropped,
 * never cut or repaired. At most eight are kept: `imdb`, `tmdb` and `tvdb` first when present, then the rest in key
 * order. The result is sorted by key, so the same ids always give the same map. Keys that differ only in case keep
 * the value of the one that sorts first as sent. Anything but an object gives an empty map: an odd answer must not
 * fail a page.
 */
internal fun providerIdsOf(raw: JsonElement?): Map<String, String> {
    val entries = (raw as? JsonObject) ?: return emptyMap()
    val usable = TreeMap<String, String>()
    for ((key, element) in entries.entries.sortedBy { it.key }) {
        val value = (element as? JsonPrimitive)?.takeIf { it.isString }?.content
        val name = key.lowercase()
        if (value != null && PROVIDER_KEY.matches(name) && usableProviderId(value)) usable.putIfAbsent(name, value)
    }
    val chosen = PREFERRED_PROVIDERS.filter { it in usable }.toMutableSet()
    for (name in usable.keys) {
        if (chosen.size == PROVIDER_IDS_MAX) break
        chosen.add(name)
    }
    return usable.filterKeys { it in chosen }
}

/**
 * `DateCreated` as the server's creation moment, in whole milliseconds: `floorDiv(T, 10000)` for `T` the time in
 * 100 ns ticks since the epoch, any UTC offset honoured, before 1970 too. Jellyfin writes seven fraction digits,
 * which `java.time` reads in full, and the seconds are floored first, so the result is exactly the format's
 * formula. A time with no offset or zone is read as UTC. Null when the text is missing, unreadable or out of range:
 * one odd date must not fail a page.
 */
internal fun createdAtOf(text: String?): Instant? =
    text?.let {
        try {
            val moment = momentOf(it)?.toInstant()
            if (moment == null) {
                null
            } else {
                // Instant keeps its nanoseconds in 0..999,999,999 also before 1970, so this is a floor.
                val wholeSeconds = Math.multiplyExact(moment.epochSecond, MS_PER_SECOND)
                // Any Long of milliseconds is inside kotlin's Instant range, so nothing is clamped; overflow throws.
                Instant.fromEpochMilliseconds(Math.addExact(wholeSeconds, (moment.nano / NANOS_PER_MS).toLong()))
            }
        } catch (_: DateTimeException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

/** The text as a date and time with an offset, or null. A time with no offset or zone is read as UTC. */
private fun momentOf(text: String): OffsetDateTime? =
    when (val parsed = DateTimeFormatter.ISO_DATE_TIME.parseBest(text, OffsetDateTime::from, LocalDateTime::from)) {
        is OffsetDateTime -> parsed
        is LocalDateTime -> parsed.atOffset(ZoneOffset.UTC)
        else -> null
    }

/**
 * `RunTimeTicks` as the runtime, in exactly `floorDiv(ticks, 10000)` milliseconds. A missing, zero or negative value
 * is no runtime.
 */
internal fun duration(ticks: Long): Duration? = (ticks / TICKS_PER_MS).milliseconds.takeIf { ticks > 0 }

/**
 * The UTC calendar date (`YYYY-MM-DD`) of a `PremiereDate`, or null if it is missing, unreadable or its UTC year is
 * outside 1 to 9999, which the rules format does not allow. A time with no offset or zone is read as UTC.
 */
internal fun premiereDateOf(text: String?): String? =
    text?.let {
        try {
            val date = momentOf(it)?.withOffsetSameInstant(ZoneOffset.UTC)?.toLocalDate()
            date?.takeIf { day -> day.year in FIRST_YEAR..LAST_YEAR }?.toString()
        } catch (_: DateTimeException) {
            null
        }
    }

private const val FIRST_YEAR = 1
private const val LAST_YEAR = 9999
private const val MS_PER_SECOND = 1000L
private const val NANOS_PER_MS = 1_000_000
private const val TICKS_PER_MS = 10_000L

private val STREAM_KINDS =
    mapOf("Video" to StreamKind.VIDEO, "Audio" to StreamKind.AUDIO, "Subtitle" to StreamKind.SUBTITLE)

// How the server delivers a subtitle. Anything else, including a missing method and "Drop", is not delivered.
private val DELIVERY_METHODS =
    mapOf(
        "Embed" to SubtitleDelivery.IN_STREAM,
        "External" to SubtitleDelivery.SEPARATE,
        "Hls" to SubtitleDelivery.SEPARATE,
        "Encode" to SubtitleDelivery.BURNED_IN,
    )

private val ITEM_KINDS =
    mapOf(
        "Movie" to ItemKind.Movie,
        "Series" to ItemKind.Series,
        "Season" to ItemKind.Season,
        "Episode" to ItemKind.Episode,
        "Video" to ItemKind.Video,
        "MusicVideo" to ItemKind.MusicVideo,
        "Folder" to ItemKind.Folder,
        "CollectionFolder" to ItemKind.Folder,
        "UserView" to ItemKind.Folder,
    )

// What a BoxSet's member can be to the cache; every other type, and a missing one, is Other.
private val MEMBER_KINDS =
    mapOf(
        "Movie" to CollectionMemberKind.Movie,
        "Episode" to CollectionMemberKind.Episode,
        "Series" to CollectionMemberKind.Series,
        "Season" to CollectionMemberKind.Season,
        "BoxSet" to CollectionMemberKind.Collection,
    )
