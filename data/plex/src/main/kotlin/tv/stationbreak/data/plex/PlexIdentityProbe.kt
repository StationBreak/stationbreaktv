// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.Interceptor
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.CredentialFreeProbe
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.ProbeSpec
import tv.stationbreak.data.net.ProbeTimeouts
import tv.stationbreak.data.net.TransportErrors

/**
 * `GET {base}/identity`: asks an address which Plex server it is, with no credentials of any kind (a real server
 * answers it without a token: `machineIdentifier` and `version`, #1505). The probe itself is data:net's
 * [CredentialFreeProbe]; this supplies Plex's endpoint and body check. `/identity` has no server name: discovery
 * puts the name from `resources` in its place.
 */
internal class PlexIdentityProbe(
    source: HttpClientSource,
    timeouts: ProbeTimeouts = ProbeTimeouts(),
    testInterceptors: List<Interceptor> = emptyList(),
    io: CoroutineDispatcher = Dispatchers.IO,
) : AddressProbe {
    private val shared =
        CredentialFreeProbe(
            source,
            ProbeSpec(
                ENDPOINT,
                MAX_BODY_BYTES,
                ::check,
                { error, secure -> TransportErrors.map(error, secure = secure) },
            ),
            timeouts,
            testInterceptors,
            io,
        )

    override suspend fun probe(address: ServerAddress): ServerResult<ResolvedServer> = shared.probe(address)

    companion object {
        const val ENDPOINT = "identity"

        /** An identity answer is a few hundred bytes. */
        private const val MAX_BODY_BYTES = 16 * 1024
        private const val PRODUCT = "Plex Media Server"
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * The server in an `/identity` answer. Plex wraps it in a `MediaContainer` when asked for JSON; the fields are
         * read from there, or from the top when it is absent (the nesting is not in the #1505 record: to verify).
         */
        internal fun check(body: String): ServerResult<ServerInfo> {
            val root =
                try {
                    json.parseToJsonElement(body) as? JsonObject
                } catch (_: SerializationException) {
                    null
                }
            val fields = (root?.get("MediaContainer") as? JsonObject) ?: root
            val id = identifier(fields?.get("machineIdentifier"))
            val version = text(fields?.get("version"))?.let(ServerVersion::parse)
            return if (id == null || version == null) {
                ServerResult.Failure(MediaServerError.NotAMediaServer())
            } else {
                ServerResult.Success(ServerInfo(PRODUCT, ServerId(id), version, ServerKind.Plex))
            }
        }
    }
}
