// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import okhttp3.Call
import okhttp3.Interceptor
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.MediaClientSource
import tv.stationbreak.data.net.ProbeTimeouts

/**
 * The skeleton of Plex's media client (#1492): its call factory sends every request with no credential, whatever
 * the session, because Plex's token header is added by a later PR. Only registered when the default-off
 * `stationbreak.plex` flag is on, so users never reach it.
 */
class PlexMediaClient(
    source: HttpClientSource,
) : MediaClientSource {
    // The pass-through interceptor adds nothing: the client is the pinned one with no cookies, no redirects.
    private val clients = ClientFactory(source, Interceptor { it.proceed(it.request()) }, ProbeTimeouts())

    override fun mediaCallFactory(currentSession: () -> Session?) = Call.Factory { clients.media.newCall(it) }
}
