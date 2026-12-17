// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind

/** One section of `GET /library/sections`, of any type (the type is null when the server sent none we can read). */
internal class PlexSection(
    val id: ItemId,
    val type: String?,
    val title: String,
)

/**
 * `GET /library/sections` (ADR-0036 section 4): `MediaContainer.Directory[]`, each with `key` (the section id, text),
 * `type` and `title`. Shape from developer.plex.tv; not seen on a real server (#1505 did not record it). Only `movie`
 * and `show` sections are libraries (at most [MAX_SECTIONS], one per id); music, photo and anything else are skipped.
 * Whether a section exists reads every section with a usable `key`, whatever its type or title, and is not capped: a
 * "gone" answer removes channels. A section with no usable `key` is dropped, never the list; a `title` with control
 * characters or too long falls back to a generic name.
 */
internal object PlexSections {
    private val json = Json { ignoreUnknownKeys = true }

    private const val MAX_SECTIONS = 256
    private const val TITLE_MAX = 256

    private val KINDS = mapOf("movie" to LibraryKind.Movies, "show" to LibraryKind.TvShows)

    /** Every section in [text], or a server error when it is not a Plex `MediaContainer` answer. Text is not echoed. */
    fun sections(text: String): ServerResult<List<PlexSection>> {
        val container =
            try {
                (json.parseToJsonElement(text) as? JsonObject)?.get("MediaContainer") as? JsonObject
            } catch (_: SerializationException) {
                null
            }
        val directory = container?.get("Directory")
        // No Directory is an empty server only when it says `size` 0; anything else (a Directory that is not an array
        // too) is not an answer we understand, and reading it as "no sections" would report every library gone.
        val emptyServer = directory == null && number(container?.get("size")) == 0L
        return if (container == null || !(directory is JsonArray || emptyServer)) {
            ServerResult.Failure(MediaServerError.ServerError())
        } else {
            val directories = (directory as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            ServerResult.Success(directories.mapNotNull(::section))
        }
    }

    /** The libraries among [sections]: movie and show sections only, the first of a repeated id, capped. */
    fun libraries(sections: List<PlexSection>): List<Library> =
        sections
            .mapNotNull { section -> KINDS[section.type]?.let { Library(section.id, section.title, it) } }
            .distinctBy { it.id }
            .take(MAX_SECTIONS)

    private fun usableTitle(title: String): Boolean {
        val plain = title.isNotBlank() && title.length <= TITLE_MAX
        return plain && title.none(Char::isISOControl)
    }

    private fun section(entry: JsonObject): PlexSection? {
        val id = itemId(entry["key"])
        val title = text(entry["title"])?.takeIf(::usableTitle)
        return id?.let { PlexSection(it, text(entry["type"]), title ?: "Library ${it.value}") }
    }
}
