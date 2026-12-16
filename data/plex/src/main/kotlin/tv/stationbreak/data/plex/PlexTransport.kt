// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.CredentialedSender
import tv.stationbreak.data.net.SenderCall
import tv.stationbreak.data.net.TransportErrors

/** One plex.tv call: its method and path segments (each encoded, so an id can't add one). No query, no credential. */
internal class PlexEndpoint(
    val method: String,
    val segments: List<String>,
) {
    companion object {
        /** A 4-character PIN (the default; no `strong` parameter). */
        fun createPin() = PlexEndpoint("POST", listOf("api", "v2", "pins"))

        fun pollPin(id: Long) = PlexEndpoint("GET", listOf("api", "v2", "pins", id.toString()))

        fun user() = PlexEndpoint("GET", listOf("api", "v2", "user"))
    }
}

/** plex.tv is HTTPS on 443. */
internal val PLEX_TV = ServerAddress(Scheme.Https, "plex.tv", 443)

/**
 * Sends one request to plex.tv and reads the answer as JSON text over data:net's [CredentialedSender]. The client id is
 * the install's one [DeviceIdProvider] id (global, kept when signed out); the token rides on the request's tag and
 * ends up in the `X-Plex-Token` header only.
 */
internal class PlexTransport(
    clients: ClientFactory,
    private val deviceIds: DeviceIdProvider,
    private val address: ServerAddress = PLEX_TV,
    io: CoroutineDispatcher = Dispatchers.IO,
) {
    init {
        // The token rides in a header: https only, except the loopback host the tests' MockWebServer uses.
        require(address.scheme == Scheme.Https || address.host == "127.0.0.1") { "plain-http address" }
    }

    private val sender = CredentialedSender(clients, { error, secure, _ -> TransportErrors.map(error, secure) }, io)

    suspend fun send(
        endpoint: PlexEndpoint,
        token: AccessToken? = null,
    ): ServerResult<String> {
        val clientId = deviceIds.deviceId()
        return sender.send(
            address,
            token,
            SenderCall(
                method = endpoint.method,
                body = null,
                accept = "application/json",
                path = { url -> endpoint.segments.forEach(url::addPathSegment) },
                tag = { it.tag(PlexAuthTag::class.java, PlexAuthTag(clientId, token)) },
                read = CredentialedSender::readLimited,
            ),
        )
    }
}
