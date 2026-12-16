// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Request
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.MediaRequestRules

/**
 * The call factory for the player's media requests (HLS playlists and segments, subtitles): the only handle a
 * long-lived consumer (Media3's data source) should keep. [currentSession] is asked for every request, so a sign-out or
 * a switch of server is seen by the next call and never by a stale copy.
 *
 * The `Authorization` header is added only when both hold. The request is for the session's own server: same scheme,
 * host and port, and a path under the address's base path. And the session may carry its token: it passes the
 * adapter's cleartext gate and its token is bound to that server ([AuthorizedCall.isCleared], the same checks every API
 * call makes), and it is a Jellyfin session (the bound check does not cover the kind). Anything else is sent without
 * credentials, and any `Authorization` header or tag the caller supplied is dropped, so neither a wrong origin nor a
 * wrong path on the right origin ever sees the token. Redirects are not followed (the credentialed client's rule), so a
 * redirect can't carry the header anywhere either.
 *
 * Also: only `GET` and `HEAD` get the header, a path with an encoded separator (`%2f`, `%5c`) never does, and every
 * token query parameter ([MediaRequestRules]) is removed from every request, on the session's server or any other.
 * The requests go through the media client ([ClientFactory.media]): no call timeout, a 30 s read timeout.
 * [JellyfinMediaServer.mediaCallFactory] builds it.
 */
internal class MediaCallFactory(
    private val clients: ClientFactory,
    private val calls: AuthorizedCall,
    private val deviceIds: DeviceIdProvider,
    private val currentSession: () -> Session?,
) : Call.Factory {
    override fun newCall(request: Request): Call {
        val builder =
            request
                .newBuilder()
                .url(MediaRequestRules.withoutTokenParameters(request.url))
                .removeHeader("Authorization")
                .tag(AuthTag::class.java, null)
        MediaRequestRules.TOKEN_HEADERS.forEach(builder::removeHeader)
        val session = currentSession()
        if (session != null && mayCarryToken(request, session) && calls.isCleared(session)) {
            // Cached after its first read, so this blocks at most once per install, on Media3's loader thread.
            val deviceId = runBlocking { deviceIds.deviceId() }
            builder.tag(AuthTag::class.java, AuthTag(deviceId, session.token))
        }
        return clients.media.newCall(builder.build())
    }

    /** Only a Jellyfin session's plain read, on its own server (the rules both adapters share). */
    private fun mayCarryToken(
        request: Request,
        session: Session,
    ): Boolean = session.server.kind == ServerKind.Jellyfin && MediaRequestRules.mayCarryToken(request, session.address)
}
