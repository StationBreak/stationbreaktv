// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.SeriesInfo
import tv.stationbreak.core.model.Session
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
 * The views and items answers, read only for the fields the port keeps. Shapes are the documented
 * `QueryResult` of `BaseItemDto` (dev.emby.media ItemsService and UserViewsService). A URL, a file path or any other
 * field is ignored. A value of the wrong type fails the page: a silent default would cache a lie.
 */
@Serializable
internal class EmbyPageDto(
    @SerialName("Items") val items: List<EmbyItemDto> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int? = null,
    @SerialName("StartIndex") val startIndex: Int = 0,
)

@Serializable
internal class EmbyIdsPageDto(
    @SerialName("Items") val items: List<EmbyIdDto> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int? = null,
)

@Serializable
internal class EmbyIdDto(
    @SerialName("Id") val id: String,
)

/**
 * One `BaseItemDto`. [officialRating] and [runTimeTicks] are properties of that class, not names in the `Fields`
 * list, so a list query is not asked for them; they are read when the server sends them. [premiereDate] is the same.
 */
@Serializable
@Suppress("LongParameterList") // One property per documented wire field.
internal class EmbyItemDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String = "",
    @SerialName("Type") val type: String = "",
    @SerialName("CollectionType") val collectionType: String? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("ParentId") val parentId: String? = null,
    @SerialName("DateCreated") val dateCreated: String? = null,
    @SerialName("PremiereDate") val premiereDate: String? = null,
    @SerialName("ProductionYear") val productionYear: Int? = null,
    @SerialName("OfficialRating") val officialRating: String? = null,
    @SerialName("Genres") val genres: List<String>? = null,
    @SerialName("Tags") val tags: List<String>? = null,
    @SerialName("Studios") val studios: List<EmbyNameDto?>? = null,
    @SerialName("ProviderIds") val providerIds: JsonElement? = null,
    @SerialName("SeriesId") val seriesId: String? = null,
    @SerialName("SeasonId") val seasonId: String? = null,
    @SerialName("SeriesName") val seriesName: String? = null,
    @SerialName("ParentIndexNumber") val seasonNumber: Int? = null,
    @SerialName("IndexNumber") val episodeNumber: Int? = null,
)

/** One `NameLongIdPair`: only the name is read. The numeric id is not an item id. */
@Serializable
internal class EmbyNameDto(
    @SerialName("Name") val name: String? = null,
)

/** A view's video library. A null collection type is the documented mixed folder. Anything else is dropped. */
internal fun embyLibrary(view: EmbyItemDto): Library? {
    val kind =
        when (view.collectionType) {
            null -> LibraryKind.Mixed
            "movies" -> LibraryKind.Movies
            "tvshows" -> LibraryKind.TvShows
            "homevideos" -> LibraryKind.HomeVideos
            "musicvideos" -> LibraryKind.MusicVideos
            else -> null
        } ?: return null
    return Library(ItemId(view.id), view.name, kind)
}

/** One item. An id the domain model refuses fails the page, which the caller turns into `NotAMediaServer`. */
internal fun embyMediaItem(dto: EmbyItemDto): MediaItem =
    MediaItem(
        id = ItemId(dto.id),
        name = dto.name,
        kind = ITEM_KINDS[dto.type] ?: ItemKind.Other,
        runtime = dto.runTimeTicks?.let(::embyDuration),
        parentId = dto.parentId?.let(::ItemId),
        dateCreated = embyCreatedAt(dto.dateCreated),
        premiereDate = embyPremiereDate(dto.premiereDate),
        productionYear = dto.productionYear,
        officialRating = dto.officialRating,
        genres = dto.genres.orEmpty(),
        tags = dto.tags.orEmpty(),
        studios = embyStudios(dto.studios),
        providerIds = embyProviderIds(dto.providerIds),
        seriesId = dto.seriesId?.let(::ItemId),
        seasonId = dto.seasonId?.let(::ItemId),
        seriesName = dto.seriesName,
        // Item Information: IndexNumber is the season number on a season and the episode number on an episode.
        // ParentIndexNumber is the season number on an episode.
        seasonNumber = if (dto.type == "Season") dto.episodeNumber else dto.seasonNumber,
        episodeNumber = if (dto.type == "Season") null else dto.episodeNumber,
    )

/** The rating is the server's text, including blank. Genres and tags are empty when the server sends none. */
internal fun embySeries(dto: EmbyItemDto): SeriesInfo =
    SeriesInfo(
        id = ItemId(dto.id),
        name = dto.name,
        officialRating = dto.officialRating,
        genres = dto.genres.orEmpty(),
        tags = dto.tags.orEmpty(),
        studios = embyStudios(dto.studios),
        providerIds = embyProviderIds(dto.providerIds),
    )

/**
 * `RunTimeTicks` in whole milliseconds, `floorDiv(ticks, 10000)`. The docs call the unit run time ticks; the same
 * 100 ns tick is what the rules format divides. Missing, zero or negative is no runtime.
 */
internal fun embyDuration(ticks: Long): Duration? = (ticks / TICKS_PER_MS).milliseconds.takeIf { ticks > 0 }

private const val TICKS_PER_MS = 10_000L

/**
 * The type strings from the Item Types page. A type the page does not name, including one added later, is [ItemKind.Other].
 */
private val ITEM_KINDS =
    mapOf(
        "Movie" to ItemKind.Movie,
        "Series" to ItemKind.Series,
        "Season" to ItemKind.Season,
        "Episode" to ItemKind.Episode,
        "Video" to ItemKind.Video,
        "MusicVideo" to ItemKind.MusicVideo,
        "Folder" to ItemKind.Folder,
    )

private const val STUDIOS_MAX = 16
private const val STUDIO_NAME_MAX = 256

/** Studio names in the server's order. A blank name, or one over 256 characters, is dropped rather than cut. */
internal fun embyStudios(raw: List<EmbyNameDto?>?): List<String> {
    if (raw.isNullOrEmpty()) return emptyList()
    val names = ArrayList<String>(minOf(raw.size, STUDIOS_MAX))
    for (studio in raw) {
        val name =
            studio
                ?.name
                ?.takeIf { it.length <= STUDIO_NAME_MAX }
                ?.let(::cleanStudioName)
                ?.takeIf { it.isNotEmpty() }
        if (name != null) {
            names.add(name)
            if (names.size == STUDIOS_MAX) break
        }
    }
    return names
}

private const val PROVIDER_IDS_MAX = 8
private const val PROVIDER_ID_VALUE_MAX = 64
private const val PROVIDER_ID_KEY_MAX = 32
private val PREFERRED_PROVIDERS = listOf("imdb", "tmdb", "tvdb")
private val PROVIDER_KEY = Regex("[a-z0-9._-]{1,$PROVIDER_ID_KEY_MAX}")

/**
 * `ProviderIds` is a dictionary. Keys are kept when they are `[a-z0-9._-]{1,32}` after lower-casing. A value is kept
 * when it is text, at most 64 characters, and printable ASCII with no space, `;` or `=`. At most eight, with imdb,
 * tmdb and tvdb first. Anything but an object is an empty map, so one odd item does not fail the page.
 */
internal fun embyProviderIds(raw: JsonElement?): Map<String, String> {
    val entries = (raw as? JsonObject) ?: return emptyMap()
    val usable = TreeMap<String, String>()
    for ((key, element) in entries.entries.sortedBy { it.key }) {
        val value = (element as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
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

private fun usableProviderId(value: String): Boolean =
    value.isNotBlank() &&
        value.length <= PROVIDER_ID_VALUE_MAX &&
        value.all { it in '!'..'~' && it != ';' && it != '=' }

/**
 * `DateCreated` as whole milliseconds. A time with no offset is read as UTC.
 * Unreadable text is null, not a failed page.
 */
internal fun embyCreatedAt(text: String?): Instant? =
    text?.let {
        try {
            val moment = embyMoment(it)?.toInstant() ?: return null
            val wholeSeconds = Math.multiplyExact(moment.epochSecond, MS_PER_SECOND)
            Instant.fromEpochMilliseconds(Math.addExact(wholeSeconds, (moment.nano / NANOS_PER_MS).toLong()))
        } catch (_: DateTimeException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

/** The UTC calendar date of a `PremiereDate`, or null when it is missing, unreadable, or outside year 1 to 9999. */
internal fun embyPremiereDate(text: String?): String? =
    text?.let {
        try {
            val date = embyMoment(it)?.withOffsetSameInstant(ZoneOffset.UTC)?.toLocalDate()
            date?.takeIf { day -> day.year in FIRST_YEAR..LAST_YEAR }?.toString()
        } catch (_: DateTimeException) {
            null
        }
    }

private fun embyMoment(text: String): OffsetDateTime? =
    when (val parsed = DateTimeFormatter.ISO_DATE_TIME.parseBest(text, OffsetDateTime::from, LocalDateTime::from)) {
        is OffsetDateTime -> parsed
        is LocalDateTime -> parsed.atOffset(ZoneOffset.UTC)
        else -> null
    }

private const val FIRST_YEAR = 1
private const val LAST_YEAR = 9999
private const val MS_PER_SECOND = 1000L
private const val NANOS_PER_MS = 1_000_000

private val USER_ID = Regex("[A-Za-z0-9_-]+")

/** The session's user id as a path segment, or null when it is not the plain run of characters an Emby id is. */
internal fun embyUserSegment(session: Session): String? = session.userId.value.takeIf { USER_ID.matches(it) }
