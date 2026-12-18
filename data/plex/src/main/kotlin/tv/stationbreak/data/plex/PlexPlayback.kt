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
import java.util.UUID

/**
 * The port's `playbackInfo` and `stopEncoding` over a [sender] bound to the chosen server (ADR-0036 section 7).
 * `GET /video/:/transcode/universal/decision` is asked for the item's first `Media` and `Part`, with a session id made
 * here (a random UUID, which is then the play session). The `Media` of the answer are the sources (the source id is
 * the `Media` id); a source plays as stored only when `directPlayDecisionCode` is 1000 and no transcode was forced,
 * and every source can be transcoded. The file path (`file`) and every URL or `key` in the answer are never read (R2).
 *
 * The request's audio and subtitle choice and its start are not sent: the playlist covers the whole runtime and the
 * player seeks, and Plex's documented way to pick a track (`PUT /library/parts/{id}`) rewrites the user's stored
 * choice on their account, so it is not built until the owner decides it should be.
 *
 * **Not verified on a real server:** every field name here is the documented one (the decision answer was not
 * recorded), so an answer that differs drops its fields or fails as a [MediaServerError.ServerError]. Only the stop
 * call was seen on a real server (#1505).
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
        return finish(decide(token, item, request, session), item, session)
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
        val NUMBER = Regex("\\d{1,20}")
        val SESSION = Regex("[A-Za-z0-9_-]{1,64}")
    }
}

/** The sources of one decision answer, and where each source's file is. */
internal class PlexAnswer(
    val sources: List<MediaSource>,
    val parts: Map<MediaSourceId, PlexPartRef>,
)
