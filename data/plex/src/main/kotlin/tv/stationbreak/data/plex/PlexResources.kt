// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId

/** One way to reach a server, as `resources` lists it. [address] is the origin only: scheme, host and port. */
internal class PlexConnection(
    val address: ServerAddress,
    val local: Boolean,
    val relay: Boolean,
    val ipv6: Boolean,
)

/**
 * A server of the account (a repeated `clientIdentifier` keeps the first). [id] is its `clientIdentifier`, which
 * `GET /identity` must repeat as `machineIdentifier`.
 * [accessToken] is this server's own token: it goes to a connection of this server and nowhere else, never to plex.tv.
 * [toString] shows neither the token nor the addresses.
 */
internal class PlexServer(
    val id: ServerId,
    val name: String,
    val accessToken: AccessToken,
    val connections: List<PlexConnection>,
) {
    override fun toString(): String = "PlexServer(***)"
}

/**
 * `GET clients.plex.tv/api/v2/resources?includeHttps=1&includeRelay=1&includeIPv6=1` (ADR-0036 section 3). Shape from
 * developer.plex.tv and the real-server record on #1505 (`provides: server`, `owned`, its own `accessToken`, and a
 * public https connection plus two local `*.plex.direct` ones); the field names of a connection (`uri`, `local`,
 * `relay`, `IPv6`) are doc-derived. A missing or wrong-typed field drops that entry, never the list.
 */
internal object PlexResources {
    private val json = Json { ignoreUnknownKeys = true }

    private const val MAX_SERVERS = 32
    private const val MAX_CONNECTIONS = 16
    private const val NAME_MAX = 128
    private const val TOKEN_MAX = 512
    private const val DEFAULT_NAME = "Plex server"

    /** The servers in [text], or a server error when it is not a JSON array. The text is never echoed. */
    fun parse(text: String): ServerResult<List<PlexServer>> =
        try {
            val root = json.parseToJsonElement(text) as? JsonArray
            if (root == null) {
                ServerResult.Failure(MediaServerError.ServerError())
            } else {
                ServerResult.Success(root.mapNotNull(::server).distinctBy { it.id }.take(MAX_SERVERS))
            }
        } catch (_: SerializationException) {
            ServerResult.Failure(MediaServerError.ServerError())
        } catch (_: IllegalArgumentException) {
            ServerResult.Failure(MediaServerError.ServerError())
        }

    private fun server(element: JsonElement): PlexServer? {
        val device = element as? JsonObject
        val id = identifier(device?.get("clientIdentifier"))
        val token = text(device?.get("accessToken"))?.takeIf { it.length <= TOKEN_MAX && isHeaderSafe(it) }
        val isServer = text(device?.get("provides"))?.split(',')?.any { it.trim() == "server" } == true
        return device?.takeIf { isServer }?.let { d -> id?.let { i -> token?.let { t -> build(d, i, t) } } }
    }

    private fun build(
        device: JsonObject,
        id: String,
        token: String,
    ): PlexServer {
        val connections = (device["connections"] as? JsonArray).orEmpty().mapNotNull(::connection).take(MAX_CONNECTIONS)
        val name = text(device["name"])?.takeIf { it.isNotBlank() && it.length <= NAME_MAX && noControl(it) }
        return PlexServer(PlexIds.server(id), name ?: DEFAULT_NAME, AccessToken(token), connections)
    }

    private fun noControl(name: String) = name.none { it.isISOControl() }

    private fun flag(element: JsonElement?): Boolean = (element as? JsonPrimitive)?.booleanOrNull ?: false

    private fun connection(element: JsonElement): PlexConnection? {
        val entry = element as? JsonObject
        val address = text(entry?.get("uri"))?.let(::origin)
        return if (entry == null || address == null) {
            null
        } else {
            PlexConnection(address, flag(entry["local"]), flag(entry["relay"]), flag(entry["IPv6"]))
        }
    }

    // Only the origin of a `uri` is kept: a path, query, fragment or user info makes it no connection. Only http(s).
    private fun origin(uri: String): ServerAddress? {
        val url = uri.toHttpUrlOrNull()?.takeIf(::isOrigin)
        val scheme = Scheme.entries.firstOrNull { it.text == url?.scheme }
        return if (url == null || scheme == null) {
            null
        } else {
            try {
                ServerAddress(scheme, url.host, url.port)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }

    private fun isOrigin(url: HttpUrl): Boolean {
        val bare = url.encodedPath == "/" && url.query == null && url.fragment == null
        return bare && url.username.isEmpty() && url.password.isEmpty()
    }

    /**
     * The connections to try, best first (ADR-0036 section 3): local, then remote, then relay (bandwidth is limited);
     * within one, https before http and IPv4 before IPv6. A cleartext (`http`) connection is a candidate only when
     * [cleartextAllowed] says the user acknowledged that exact address. The list's own order breaks ties.
     */
    fun candidates(
        server: PlexServer,
        cleartextAllowed: (ServerAddress) -> Boolean,
    ): List<PlexConnection> =
        server.connections
            .filter { it.address.scheme == Scheme.Https || cleartextAllowed(it.address) }
            .sortedWith(
                compareBy<PlexConnection> {
                    if (it.relay) {
                        2
                    } else if (it.local) {
                        0
                    } else {
                        1
                    }
                }.thenBy { if (it.address.scheme == Scheme.Https) 0 else 1 }
                    .thenBy { if (it.ipv6) 1 else 0 },
            )
}
