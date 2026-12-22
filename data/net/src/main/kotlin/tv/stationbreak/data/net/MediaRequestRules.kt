// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import tv.stationbreak.core.model.ServerAddress

/**
 * What both adapters' media call factories check before a request may carry a token (the player's HLS playlists,
 * segments and subtitles). One copy, so Jellyfin and Emby cannot drift: a plain read, of a path with no encoded
 * separator, on the session's own server, with every token query parameter taken off whatever the server's playlists
 * put in a URL.
 */
object MediaRequestRules {
    /** The headers a caller may not set: the servers read them as a token or auth. */
    val TOKEN_HEADERS = listOf("X-Emby-Token", "X-MediaBrowser-Token", "X-Emby-Authorization", "X-Plex-Token")

    /** Every query name either server reads as a token or auth (matched case-insensitively). */
    private val TOKEN_NAMES = listOf("api_key", "ApiKey") + TOKEN_HEADERS

    private val READ_METHODS = setOf("GET", "HEAD")

    /** `%2f` and `%5c` (any case) turn into a path separator on some servers and proxies. */
    private val ENCODED_SEPARATOR = Regex("%2f|%5c", RegexOption.IGNORE_CASE)

    /** Any URL will do: only its query is read, to decode one pair's name. */
    private const val PAIR_BASE = "http://pair.invalid/?"

    /** A plain read of a path with no encoded separator, on [address]'s own server (scheme, host, port, base path). */
    fun mayCarryToken(
        request: Request,
        address: ServerAddress,
    ): Boolean =
        request.method in READ_METHODS &&
            !ENCODED_SEPARATOR.containsMatchIn(request.url.encodedPath) &&
            isForServer(address, request.url)

    /**
     * [url] without any token query parameter. Each pair's name is compared decoded, as OkHttp decodes it
     * (removeAllQueryParameters misses a percent-encoded name like `api%5Fkey`), but the pairs that stay keep their raw
     * bytes, so a CDN or proxy URL signed over the query still validates (#898).
     */
    fun withoutTokenParameters(url: HttpUrl): HttpUrl {
        fun isToken(name: String) = TOKEN_NAMES.any { it.equals(name, ignoreCase = true) }
        if ((0 until url.querySize).none { isToken(url.queryParameterName(it)) }) return url
        val kept =
            url.encodedQuery
                .orEmpty()
                .split('&')
                .filterNot { isToken(decodedName(it)) }
        return url.newBuilder().encodedQuery(kept.joinToString("&").ifEmpty { null }).build()
    }

    /** One raw `name=value` pair's name, decoded by OkHttp itself. The pair comes from a parsed URL, so it parses. */
    private fun decodedName(pair: String): String = "$PAIR_BASE$pair".toHttpUrl().queryParameterName(0)

    private fun isForServer(
        address: ServerAddress,
        url: HttpUrl,
    ): Boolean {
        val base = address.baseUrl.toHttpUrlOrNull() ?: return false
        val prefix = base.encodedPath.trimEnd('/')
        val path = url.encodedPath
        return url.scheme == base.scheme &&
            url.host == base.host &&
            url.port == base.port &&
            url.username.isEmpty() &&
            url.password.isEmpty() &&
            (path == prefix || path.startsWith("$prefix/"))
    }
}
