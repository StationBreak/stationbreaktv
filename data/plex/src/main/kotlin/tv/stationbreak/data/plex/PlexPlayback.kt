// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.StreamKind
import java.util.UUID

/**
 * The port's `playbackInfo` and `stopEncoding` over a [sender] bound to the chosen server (ADR-0036 section 7).
 * `GET /video/:/transcode/universal/decision` is asked for the item's first `Media` and `Part`, with a session id made
 * here (a random UUID, which is then the play session). The `Media` of the answer are the sources (the source id is
 * the `Media` id); a source plays as stored only when `directPlayDecisionCode` is 1000 and no transcode was forced,
 * and every source can be transcoded. The file path (`file`) and every URL or `key` in the answer are never read (R2).
 *
 * The request's start is not sent: the playlist covers the whole runtime and the player seeks. Its audio and subtitle
 * choice is: a stream of the first source that is not already the selected one is picked with `PUT
 * /library/parts/{id}` (the owner accepted that this rewrites the user's stored choice on their account), and the
 * decision is asked again so its `selected` flags show the pick. A choice that names no stream of the source is
 * ignored, and a pick the server refuses leaves the server's own tracks: playback goes on either way.
 *
 * **Not verified on a real server:** every field name here is the documented one (the decision answer was not
 * recorded), so an answer that differs drops its fields or fails as a [MediaServerError.ServerError]. Seen on a real
 * server (#1505): the stop call, the subtitle pick, an audio pick moving `selected` between two audio streams of a
 * part, and a pick of a stream that is not in the part (400, nothing changed). A dub added as a second file of a movie
 * is a second source (`Media`) with its own part, and only the first source is picked from; tracks are told apart by
 * stream id, since two of them can share a language.
 */
internal class PlexPlayback(
    private val sender: PlexSender,
    private val address: ServerAddress,
    private val newSession: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun playbackInfo(
        token: AccessToken,
        item: ItemId,
        request: PlaybackRequest,
    ): ServerResult<PlaybackInfo> {
        if (!NUMBER.matches(item.value)) return ServerResult.Failure(MediaServerError.NotFound())
        val session = newSession()
        val first = decide(token, item, request, session)
        return finish(chosen(token, item, request, session, first), item, session)
    }

    /** Ends the transcode of [playSession]; one the server no longer has is what was wanted, so it is success. */
    suspend fun stopEncoding(
        token: AccessToken,
        playSession: PlaySessionId,
    ): ServerResult<Unit> {
        if (!SESSION.matches(playSession.value)) return ServerResult.Failure(MediaServerError.NotAMediaServer())
        return when (val answer = sender.send(PlexEndpoint.stopTranscode(playSession.value), token)) {
            is ServerResult.Success -> {
                ServerResult.Success(Unit)
            }

            is ServerResult.Failure -> {
                if (answer.error is MediaServerError.NotFound) ServerResult.Success(Unit) else answer
            }
        }
    }

    private suspend fun decide(
        token: AccessToken,
        item: ItemId,
        request: PlaybackRequest,
        session: String,
    ): ServerResult<PlexAnswer> {
        val plan = PlexPlan(session, !request.forceTranscode, kbps(request.capabilities))
        return when (val got = sender.send(PlexEndpoint.decision(item, plan), token)) {
            is ServerResult.Failure -> {
                got
            }

            is ServerResult.Success -> {
                PlexDecision.answer(got.value, !request.forceTranscode)?.let { ServerResult.Success(it) }
                    ?: ServerResult.Failure(MediaServerError.ServerError())
            }
        }
    }

    // The first answer, or the one asked again after the viewer's track pick took effect.
    private suspend fun chosen(
        token: AccessToken,
        item: ItemId,
        request: PlaybackRequest,
        session: String,
        first: ServerResult<PlexAnswer>,
    ): ServerResult<PlexAnswer> {
        val answer = (first as? ServerResult.Success)?.value ?: return first
        // PlexDecision.answer returns null for an answer with no source, so a successful one has at least one.
        val source = answer.sources.first()
        val part = answer.parts[source.id]?.partId
        val (audio, subtitle) = wanted(source, request)
        val set =
            if (part == null || (audio == null && subtitle == null)) {
                null
            } else {
                sender.send(PlexEndpoint.selectStreams(part, audio, subtitle), token)
            }
        return if (set is ServerResult.Success) {
            decide(
                token,
                item,
                request,
                session,
            ).takeIf { it is ServerResult.Success } ?: first
        } else {
            first
        }
    }

    // The audio and subtitle stream ids to pick: the request's, when they are streams of [source] and not selected.
    private fun wanted(
        source: MediaSource,
        request: PlaybackRequest,
    ): Pair<Int?, Int?> {
        val audio = pick(source, StreamKind.AUDIO, request.audioIndex, source.defaultAudioIndex)
        val subtitle =
            if (request.subtitleIndex == PlaybackRequest.SUBTITLES_OFF) {
                NO_SUBTITLE.takeIf { source.defaultSubtitleIndex != null }
            } else {
                pick(source, StreamKind.SUBTITLE, request.subtitleIndex, source.defaultSubtitleIndex)
            }
        return audio to subtitle
    }

    // The wanted stream's id when it is a stream of [kind] in [source] and not already the selected one, else null.
    private fun pick(
        source: MediaSource,
        kind: StreamKind,
        wanted: Int?,
        selected: Int?,
    ): Int? = wanted?.takeIf { it != selected && source.streams.any { s -> s.kind == kind && s.index == it } }

    private fun finish(
        answer: ServerResult<PlexAnswer>,
        item: ItemId,
        session: String,
    ): ServerResult<PlaybackInfo> =
        when (answer) {
            is ServerResult.Failure -> {
                answer
            }

            is ServerResult.Success -> {
                ServerResult.Success(
                    PlaybackInfo(
                        itemId = item,
                        playSessionId = PlaySessionId(session),
                        sources = answer.value.sources,
                        streams = PlexStreamUrls(address, item, session, answer.value.parts),
                    ),
                )
            }
        }

    private companion object {
        /** `subtitleStreamID` for no subtitle. */
        const val NO_SUBTITLE = 0
        val NUMBER = Regex("\\d{1,20}")
        val SESSION = Regex("[A-Za-z0-9_-]{1,64}")
    }
}

/** The sources of one decision answer, and where each source's file is. */
internal class PlexAnswer(
    val sources: List<MediaSource>,
    val parts: Map<MediaSourceId, PlexPartRef>,
)
