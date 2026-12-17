// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.SeriesInfo

/**
 * Plex's `MediaContainer.Metadata` answers as the port's items (ADR-0036 sections 5 and 6). Every field is read from
 * the JSON tree by name and type, so a missing or wrong-typed field is that field's absence, never a failed item or
 * page. Only an item with no usable `ratingKey` is dropped: it has no id. Unknown keys, URLs and file paths are never
 * read. A list answer carries no `Guid` and no `Label`; they appear on `/library/metadata/{id}?includeGuids=1`.
 */
internal object PlexItems {
    private val json = Json { ignoreUnknownKeys = true }

    /** The items of a page, or null when [text] is not a JSON object (the server isn't answering with Plex's API). */
    fun items(text: String): List<MediaItem>? = metadata(text)?.mapNotNull(::mediaItem)

    /** The shows of a page, as [items] reads items. */
    fun series(text: String): List<SeriesInfo>? = metadata(text)?.mapNotNull(::seriesInfo)

    private fun metadata(text: String): List<JsonObject>? {
        val root =
            try {
                json.parseToJsonElement(text) as? JsonObject
            } catch (_: SerializationException) {
                null
            }
        val list = (root?.get("MediaContainer") as? JsonObject)?.get("Metadata") as? JsonArray
        return if (root == null) null else list.orEmpty().mapNotNull { it as? JsonObject }
    }

    /** One item, or null when its `ratingKey` is missing or not a valid [ItemId]. */
    fun mediaItem(item: JsonObject): MediaItem? {
        val id = itemId(item["ratingKey"]) ?: return null
        val kind = KINDS[text(item["type"])] ?: ItemKind.Other
        val parent = itemId(item["parentRatingKey"])
        val grandparent = itemId(item["grandparentRatingKey"])
        return MediaItem(
            id = id,
            name = text(item["title"]).orEmpty(),
            kind = kind,
            runtime = number(item["duration"])?.let(::duration),
            parentId = parent,
            dateCreated = number(item["addedAt"])?.let(::instant),
            premiereDate = text(item["originallyAvailableAt"])?.let(::date),
            productionYear = int(item["year"]),
            officialRating = text(item["contentRating"]),
            genres = tags(item["Genre"]),
            tags = tags(item["Label"]),
            seriesId = if (kind == ItemKind.Season) parent else grandparent,
            seasonId = if (kind == ItemKind.Episode) parent else null,
            // A season's `index` is its season number; an episode's `parentIndex` is its season and `index` its own.
            seasonNumber = int(item[if (kind == ItemKind.Season) "index" else "parentIndex"]),
            episodeNumber = if (kind == ItemKind.Season) null else int(item["index"]),
            studios = listOfNotNull(text(item["studio"])?.let(::studio)),
            providerIds = providerIds(item["Guid"]),
            seriesName = text(item["grandparentTitle"]),
        )
    }

    /** One show; its rating is the show's own `contentRating`, passed on as the server sent it. */
    fun seriesInfo(item: JsonObject): SeriesInfo? {
        val id = itemId(item["ratingKey"]) ?: return null
        return SeriesInfo(
            id = id,
            name = text(item["title"]).orEmpty(),
            officialRating = text(item["contentRating"]),
            genres = tags(item["Genre"]),
            tags = tags(item["Label"]),
            studios = listOfNotNull(text(item["studio"])?.let(::studio)),
            providerIds = providerIds(item["Guid"]),
        )
    }

    private val KINDS =
        mapOf(
            "movie" to ItemKind.Movie,
            "show" to ItemKind.Series,
            "season" to ItemKind.Season,
            "episode" to ItemKind.Episode,
            "clip" to ItemKind.Video,
        )
}
