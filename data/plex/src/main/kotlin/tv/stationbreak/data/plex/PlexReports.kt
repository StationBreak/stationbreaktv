// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.json.JsonObject
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.ResumePoint
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.UserItemState
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration.Companion.ZERO

/**
 * Playback check-ins and watched state over a [sender] bound to the chosen server (ADR-0036 section 8), with its
 * token. Start, progress and stop are one `PUT /:/timeline` each (`state`, `time` and `duration` in ms; seen on a real
 * server in #1505: the first call of a play session stores nothing, later calls store `viewOffset`, and `stopped`
 * keeps the final position). The port's report has no duration, so it is read once from the item (`duration` of
 * `GET /library/metadata/{id}`) and kept for the item being played. `markPlayed` is `PUT /:/scrobble`, which sets the
 * state only; the server marks an item watched itself near its end, so nothing is scrobbled on top. [userData] reads
 * `viewOffset` (ms) and `viewCount`, both absent when unplayed.
 *
 * Not sent: a stop's `failed` flag and the play method, which Plex's timeline has no field for; and `buffering`,
 * which the port cannot express. The caller's own cadence is kept (ADR-0018): nothing is throttled here.
 */
internal class PlexReports(
    private val sender: PlexSender,
    private val address: ServerAddress,
    private val memo: PlexDurationMemo,
) {
    // A start and a progress report are the same call: the first of a play session stores nothing, later ones do.
    suspend fun start(
        token: AccessToken,
        report: PlaybackReport,
    ) = progress(token, report)

    suspend fun progress(
        token: AccessToken,
        report: PlaybackReport,
    ): ServerResult<Unit> = timeline(token, report, if (report.isPaused) PAUSED else PLAYING)

    suspend fun stopped(
        token: AccessToken,
        report: PlaybackReport,
    ): ServerResult<Unit> = timeline(token, report, STOPPED)

    suspend fun markPlayed(
        token: AccessToken,
        item: ItemId,
    ): ServerResult<Unit> = sender.send(PlexReportEndpoints.scrobble(item), token).map { }

    suspend fun userData(
        token: AccessToken,
        item: ItemId,
    ): ServerResult<UserItemState> =
        when (val entry = entry(token, item)) {
            is ServerResult.Failure -> {
                entry
            }

            is ServerResult.Success -> {
                val position = number(entry.value["viewOffset"])?.let(::duration) ?: ZERO
                ServerResult.Success(UserItemState(position, (number(entry.value["viewCount"]) ?: 0) > 0))
            }
        }

    /**
     * The on-deck list (`GET /library/onDeck`) keeps the items with a `viewOffset`: the ones started and not finished.
     * The rest of the list is the next unwatched episode of each show, which has no offset and is left out. An episode
     * counts for its show, so a show appears once. The field names are from the docs, not a recorded answer.
     */
    suspend fun resumePoints(
        token: AccessToken,
        limit: Int,
    ): ServerResult<List<ResumePoint>> =
        sender.send(PlexReportEndpoints.onDeck(), token).map { text ->
            PlexItems
                .window(text)
                ?.entries
                .orEmpty()
                .mapNotNull(::resumePoint)
                .distinctBy { it.title }
                .take(limit)
        }

    private fun resumePoint(entry: JsonObject): ResumePoint? {
        val item = PlexItems.mediaItem(entry) ?: return null
        val title = if (item.kind == ItemKind.Episode) item.seriesId else item.id
        val position = number(entry["viewOffset"])?.takeIf { it > 0 }?.let(::duration)
        return position?.let { at -> title?.let { ResumePoint(it, at, item.runtime) } }
    }

    private suspend fun timeline(
        token: AccessToken,
        report: PlaybackReport,
        state: String,
    ): ServerResult<Unit> =
        when (val duration = durationMs(token, report.itemId)) {
            is ServerResult.Failure -> {
                duration
            }

            is ServerResult.Success -> {
                val time = report.position.coerceAtLeast(ZERO).inWholeMilliseconds
                sender.send(PlexReportEndpoints.timeline(report.itemId, state, time, duration.value), token).map { }
            }
        }

    private suspend fun durationMs(
        token: AccessToken,
        item: ItemId,
    ): ServerResult<Long> {
        memo.get(address, item)?.let { return ServerResult.Success(it) }
        return entry(token, item).map { number(it["duration"])?.takeIf { ms -> ms > 0 } ?: 0L }.also {
            if (it is ServerResult.Success && it.value > 0) memo.put(address, item, it.value)
        }
    }

    private suspend fun entry(
        token: AccessToken,
        item: ItemId,
    ) = when (val answer = sender.send(PlexEndpoint.metadata(item), token)) {
        is ServerResult.Failure -> {
            answer
        }

        is ServerResult.Success -> {
            val entry = PlexItems.window(answer.value)?.entries?.firstOrNull()
            if (entry == null) ServerResult.Failure(MediaServerError.NotFound()) else ServerResult.Success(entry)
        }
    }

    private companion object {
        const val PLAYING = "playing"
        const val PAUSED = "paused"
        const val STOPPED = "stopped"
    }
}

/** The two write calls of ADR-0036 section 8; the identifier is the one the recorded calls used (#1505). */
internal object PlexReportEndpoints {
    fun onDeck() = PlexEndpoint("GET", listOf("library", "onDeck"))

    private const val LIBRARY_IDENTIFIER = "com.plexapp.plugins.library"

    /** The play state of one item: [state] is `playing`, `paused` or `stopped`; time and duration in ms. */
    fun timeline(
        item: ItemId,
        state: String,
        timeMs: Long,
        durationMs: Long,
    ) = PlexEndpoint(
        "PUT",
        listOf(":", "timeline"),
        listOfNotNull(
            "ratingKey" to item.wire,
            "key" to "/library/metadata/${item.wire}",
            "state" to state,
            "time" to timeMs.toString(),
            // Unknown (the item named none) is left out: a made-up zero would be a false length.
            ("duration" to durationMs.toString()).takeIf { durationMs > 0 },
            "identifier" to LIBRARY_IDENTIFIER,
        ),
    )

    /** Marks the item watched: it sets the state only, no view history (the docs' own words). */
    fun scrobble(item: ItemId) =
        PlexEndpoint("PUT", listOf(":", "scrobble"), listOf("identifier" to LIBRARY_IDENTIFIER, "key" to item.wire))
}

/**
 * The duration of the item last reported, in ms, with the server it came from: a progress call is then one request and
 * not two, and an item id on another server never borrows it. One item at a time; a zero is never kept.
 */
internal class PlexDurationMemo {
    private class Entry(
        val address: ServerAddress,
        val item: ItemId,
        val ms: Long,
    )

    private val last = AtomicReference<Entry?>(null)

    fun get(
        address: ServerAddress,
        item: ItemId,
    ): Long? = last.get()?.takeIf { it.address == address && it.item == item }?.ms

    fun put(
        address: ServerAddress,
        item: ItemId,
        ms: Long,
    ) = last.set(Entry(address, item, ms))
}
