// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.Response
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.CredentialedSender
import tv.stationbreak.data.net.SenderCall
import tv.stationbreak.data.net.TransportErrors
import kotlin.time.Instant

/** One plex.tv call: method, path segments (each encoded, so an id can't add one) and a fixed query. No credential. */
internal class PlexEndpoint(
    val method: String,
    val segments: List<String>,
    val query: List<Pair<String, String>> = emptyList(),
    /** Plain request headers (the paging window); never a credential. */
    val headers: List<Pair<String, String>> = emptyList(),
) {
    @Suppress("TooManyFunctions") // One builder per Plex request the adapter makes.
    companion object {
        /** A 4-character PIN (the default; no `strong` parameter). */
        fun createPin() = PlexEndpoint("POST", listOf("api", "v2", "pins"))

        fun pollPin(id: Long) = PlexEndpoint("GET", listOf("api", "v2", "pins", id.toString()))

        fun user() = PlexEndpoint("GET", listOf("api", "v2", "user"))

        /** The account's servers, https, relay and IPv6 connections included (ADR-0036 section 3). */
        fun resources() =
            PlexEndpoint(
                "GET",
                listOf("api", "v2", "resources"),
                listOf("includeHttps" to "1", "includeRelay" to "1", "includeIPv6" to "1"),
            )

        /** The server's library sections (ADR-0036 section 4). */
        fun sections() = PlexEndpoint("GET", listOf("library", "sections"))

        /**
         * One window of a section's items of numeric [type] (movie 1, show 2, season 3, episode 4; null for no
         * filter), sorted by `titleSort` (the only sort argument the demo server accepts; a `ratingKey` sort
         * is a 500, so there is no tiebreaker to ask for). [size] 0 returns the total only. [changedSince] is
         * `updatedAt>=<epoch seconds>`: the query name is `updatedAt>`, as the filter operator rides in the
         * name. [playedOnly] is `viewCount>=1`, written the same way (the signed-in user's own view count).
         */
        @Suppress("LongParameterList") // One section window: where, which type, the window and two optional filters.
        fun items(
            section: ItemId,
            type: Int?,
            start: Int,
            size: Int,
            changedSince: Instant? = null,
            playedOnly: Boolean = false,
        ) = PlexEndpoint(
            "GET",
            listOf("library", "sections", section.wire, "all"),
            listOfNotNull(
                type?.let { "type" to it.toString() },
                "sort" to "titleSort",
                changedSince?.let { "updatedAt>" to it.epochSeconds.toString() },
                "viewCount>".takeIf { playedOnly }?.let { it to "1" },
            ),
            listOf("X-Plex-Container-Start" to start.toString(), "X-Plex-Container-Size" to size.toString()),
        )

        /** One item by its `ratingKey`, with its provider ids (a list answer carries none). */
        fun metadata(id: ItemId): PlexEndpoint {
            val path = listOf("library", "metadata", id.wire)
            return PlexEndpoint("GET", path, listOf("includeGuids" to "1"))
        }

        /** The item's `clearLogo` image: the path an `Image` entry of that type names, rebuilt from its two parts. */
        fun logo(
            owner: ItemId,
            tag: String,
        ) = PlexEndpoint("GET", listOf("library", "metadata", owner.wire, "clearLogo", tag))

        /** The item's own picture of [kind] (`thumb`, the poster, or `art`, the backdrop), no tag needed. */
        fun image(
            owner: ItemId,
            kind: String,
        ) = PlexEndpoint("GET", listOf("library", "metadata", owner.wire, kind))

        /** The server's plan for playing the item's first `Media` and `Part` (ADR-0036 section 7). */
        fun decision(
            item: ItemId,
            plan: PlexPlan,
        ) = PlexEndpoint("GET", TRANSCODE + "decision", plexPlanQuery(item, 0, plan))

        /**
         * Picks the audio and subtitle stream of [part] (developer.plex.tv: `PUT /library/parts/{id}` with
         * `audioStreamID`, `subtitleStreamID` (0 is none) and `allParts`). It is stored on the user's account, not on
         * this session. Seen on a real server (#1505, comment 7887196762): 200 with an empty body, the `selected`
         * flags move on the part's streams, and `subtitleStreamID=0` clears the subtitle. `audioStreamID` moves
         * `selected` between two audio streams (200); a stream id that is not in the part answers 400, nothing changed.
         */
        fun selectStreams(
            part: Long,
            audio: Int?,
            subtitle: Int?,
        ) = PlexEndpoint(
            "PUT",
            listOf("library", "parts", part.toString()),
            listOfNotNull(
                audio?.let { "audioStreamID" to it.toString() },
                subtitle?.let { "subtitleStreamID" to it.toString() },
                "allParts" to "1",
            ),
        )

        /** Ends the transcode [session] (observed on a real server, not documented). */
        fun stopTranscode(session: String) = PlexEndpoint("GET", TRANSCODE + "stop", listOf("session" to session))

        private val TRANSCODE = listOf("video", ":", "transcode", "universal")
    }
}

/** plex.tv is HTTPS on 443. */
internal val PLEX_TV = ServerAddress(Scheme.Https, "plex.tv", 443)

/** The account's server list is served from here; the user token goes to these two hosts and no other. */
internal val CLIENTS_PLEX_TV = ServerAddress(Scheme.Https, "clients.plex.tv", 443)

/** Sends one Plex request and reads the answer as JSON text; the clients depend on this, not on a transport. */
internal interface PlexSender {
    suspend fun send(
        endpoint: PlexEndpoint,
        token: AccessToken? = null,
    ): ServerResult<String>

    /** [send] for an image: only an `image` answer, at most [MediaServer.MAX_LOGO_BYTES] of it, untrusted bytes. */
    suspend fun sendImage(
        endpoint: PlexEndpoint,
        token: AccessToken? = null,
    ): ServerResult<ByteArray>
}

/**
 * Sends one request to its one address (plex.tv, clients.plex.tv or a chosen server) and reads the answer as JSON
 * text over data:net's [CredentialedSender]. The client id is the install's one [DeviceIdProvider] id (global, kept
 * when signed out); the token rides on the request's tag and ends up in the `X-Plex-Token` header only. Production
 * builds it with [https]; the constructor does not check the scheme, so same-module tests can point it at a loopback
 * MockWebServer.
 */
internal class PlexTransport(
    clients: ClientFactory,
    private val deviceIds: DeviceIdProvider,
    private val address: ServerAddress,
    io: CoroutineDispatcher = Dispatchers.IO,
) : PlexSender {
    companion object {
        /** The production entry: the token rides in a header, so the address must be https (default plex.tv). */
        fun https(
            clients: ClientFactory,
            deviceIds: DeviceIdProvider,
            address: ServerAddress = PLEX_TV,
        ): PlexTransport {
            require(address.scheme == Scheme.Https) { "plain-http address" }
            return PlexTransport(clients, deviceIds, address)
        }
    }

    private val sender = CredentialedSender(clients, { error, secure, _ -> TransportErrors.map(error, secure) }, io)

    override suspend fun send(
        endpoint: PlexEndpoint,
        token: AccessToken?,
    ): ServerResult<String> = execute(endpoint, token, "application/json", CredentialedSender::readLimited)

    override suspend fun sendImage(
        endpoint: PlexEndpoint,
        token: AccessToken?,
    ): ServerResult<ByteArray> {
        val read = { response: Response -> CredentialedSender.readImage(response, MediaServer.MAX_LOGO_BYTES) }
        return execute(endpoint, token, "image/*", read)
    }

    private suspend fun <T> execute(
        endpoint: PlexEndpoint,
        token: AccessToken?,
        accept: String,
        read: (Response) -> ServerResult<T>,
    ): ServerResult<T> {
        val clientId = deviceIds.deviceId()
        return sender.send(
            address,
            token,
            SenderCall(
                method = endpoint.method,
                body = null,
                accept = accept,
                path = { url ->
                    endpoint.segments.forEach(url::addPathSegment)
                    endpoint.query.forEach { (name, value) -> url.addQueryParameter(name, value) }
                },
                tag = { request ->
                    endpoint.headers.forEach { (name, value) -> request.header(name, value) }
                    request.tag(PlexAuthTag::class.java, PlexAuthTag(clientId, token))
                },
                read = read,
            ),
        )
    }
}
