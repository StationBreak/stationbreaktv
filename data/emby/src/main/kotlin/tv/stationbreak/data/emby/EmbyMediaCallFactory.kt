// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Request
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.MediaRequestRules

/**
 * The call factory for the player's media requests to an Emby server (playlists, segments, subtitles): the only handle
 * a long-lived consumer should keep. [currentSession] is asked for every request, so a sign-out or a switch of server
 * is seen by the next call.
 *
 * `X-Emby-Token` is added only when the session is an Emby one, still cleared to carry its token
 * ([EmbyAuthorizedCall.isCleared]: cleartext gate, token bound to that server), and [MediaRequestRules.mayCarryToken]
 * holds (a plain read on the session's own server). Anything else goes out without credentials, and any credential the
 * caller supplied is dropped. Every token query parameter is removed from every request (the server's own URLs carry
 * `api_key`), and redirects are not followed, so a token never travels in a URL or to another host. Verified against
 * embydemo (Emby 4.11): the original file, `master.m3u8`, the variant playlist and the segments all answer 200 on the
 * header alone.
 */
internal class EmbyMediaCallFactory(
    private val clients: ClientFactory,
    private val calls: EmbyAuthorizedCall,
    private val deviceIds: DeviceIdProvider,
    private val currentSession: () -> Session?,
) : Call.Factory {
    override fun newCall(request: Request): Call {
        val builder =
            request
                .newBuilder()
                .url(MediaRequestRules.withoutTokenParameters(request.url))
                .removeHeader("Authorization")
                .tag(EmbyAuthTag::class.java, null)
        MediaRequestRules.TOKEN_HEADERS.forEach(builder::removeHeader)
        val session = currentSession()
        if (session != null && mayCarryToken(request, session)) {
            // Cached after its first read, so this blocks at most once per install, on the player's loader thread.
            val deviceId = runBlocking { deviceIds.deviceId() }
            builder.tag(EmbyAuthTag::class.java, EmbyAuthTag(deviceId, session.token))
        }
        return clients.media.newCall(builder.build())
    }

    /** Only an Emby session's plain read of its own server, while its token is still cleared to travel. */
    private fun mayCarryToken(
        request: Request,
        session: Session,
    ): Boolean =
        session.server.kind == ServerKind.Emby &&
            MediaRequestRules.mayCarryToken(request, session.address) &&
            calls.isCleared(session)
}
