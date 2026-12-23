// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model

/**
 * A series as the server describes it, for the library cache (spec 10, Unit 1): the fields a channel rule can match on
 * that an episode does not carry. [officialRating] is the server's text exactly as sent: null when it sends none, and
 * `""` and `" "` are kept as they are, never trimmed and never read as null. [genres], [tags] and [studios] are in the
 * server's order and empty when it sends none. [providerIds] works as on `MediaItem`: cleaned (keys
 * [a-z0-9._-]{1,32}, values printable ASCII, no spaces, ';' or '=', at most 64 chars); never log them.
 */
data class SeriesInfo(
    val id: ItemId,
    val name: String,
    val officialRating: String?,
    val genres: List<String>,
    val tags: List<String>,
    val studios: List<String> = emptyList(),
    val providerIds: Map<String, String> = emptyMap(),
) {
    /** Names, ids and provider ids are the server's and the viewer's: only the counts print. */
    override fun toString(): String = "SeriesInfo(genres=${genres.size}, tags=${tags.size}, providerIds=${providerIds.size})"
}

/** One page of a library's series for the cache. [totalCount] works as in [LibraryItemsPage]: page one only. */
data class SeriesPage(
    val startIndex: Int,
    val totalCount: Int?,
    val series: List<SeriesInfo>,
)
