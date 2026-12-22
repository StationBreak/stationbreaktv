// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Request
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.MediaRequestRules

/**
 * The call factory for the player's media requests (HLS playlist and segments, direct-play file, subtitles, images):
 * the Plex counterpart of data:jellyfin's `MediaCallFactory` (ADR-0036 s3). [currentSession] is asked for every
 * request.
 *
 * `X-Plex-Token` (the chosen server's token) is added only when the request is a plain read of the session's own server
 * (the shared [MediaRequestRules]: same scheme, host, port and base path, no encoded separator), the session is a Plex
 * one, and [PlexAuthorizedCall.isCleared] holds (cleartext gate, and the server at that address is the one that issued
 * the token). Anything else, including plex.tv or any other host, is sent with no Plex header at all: a token or
 * credential header the caller supplied is dropped and an `X-Plex-Token` query parameter is removed. Redirects are
 * not followed (the credentialed client's rule), so a redirect cannot carry the header elsewhere. The token is read
 * only by [PlexAuthInterceptor] and appears in no message or log.
 */
internal class PlexMediaCallFactory(
    private val clients: ClientFactory,
    private val calls: PlexAuthorizedCall,
    private val deviceIds: DeviceIdProvider,
    private val currentSession: () -> Session?,
) : Call.Factory {
    override fun newCall(request: Request): Call {
        val builder =
            request
                .newBuilder()
                .url(MediaRequestRules.withoutTokenParameters(request.url))
                .removeHeader("Authorization")
                .tag(PlexAuthTag::class.java, null)
        MediaRequestRules.TOKEN_HEADERS.forEach(builder::removeHeader)
        val session = currentSession()
        if (session != null && mayCarryToken(request, session) && calls.isCleared(session)) {
            // Cached after its first read, so this blocks at most once per install, on Media3's loader thread.
            val deviceId = runBlocking { deviceIds.deviceId() }
            builder.tag(PlexAuthTag::class.java, PlexAuthTag(deviceId, session.token))
        }
        return clients.media.newCall(builder.build())
    }

    private fun mayCarryToken(
        request: Request,
        session: Session,
    ): Boolean = session.server.kind == ServerKind.Plex && MediaRequestRules.mayCarryToken(request, session.address)
}
