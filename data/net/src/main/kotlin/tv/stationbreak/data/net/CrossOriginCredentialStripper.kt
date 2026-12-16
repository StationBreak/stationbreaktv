// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import okhttp3.Interceptor
import okhttp3.Response

/**
 * A **network** interceptor, so it sees every hop of a redirect chain: when the hop's origin (scheme, host, port)
 * differs from the origin of the call's first request, it removes the credential headers before the request is sent.
 * OkHttp strips only `Authorization` on its own; Emby's `X-Emby-Token`, Plex's `X-Plex-Token` and the other Emby and
 * Jellyfin credential headers would travel on to the new host. A same-origin request keeps its headers.
 */
internal object CrossOriginCredentialStripper : Interceptor {
    private val CREDENTIAL_HEADERS =
        listOf("Authorization", "X-Emby-Token", "X-Emby-Authorization", "X-MediaBrowser-Token", "X-Plex-Token")

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val first = chain.call().request().url
        val url = request.url
        val sameOrigin = url.scheme == first.scheme && url.host == first.host && url.port == first.port
        if (sameOrigin) return chain.proceed(request)
        val builder = request.newBuilder()
        CREDENTIAL_HEADERS.forEach(builder::removeHeader)
        return chain.proceed(builder.build())
    }
}
