// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.Headers
import okhttp3.Response
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.CredentialedSender
import tv.stationbreak.data.net.SenderCall
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The most of an answer the adapter reads (1 MiB): more is a server error, never an out-of-memory. */
internal const val MAX_BODY_BYTES = CredentialedSender.MAX_BODY_BYTES

/** One call to the server: its method, its path under the base address, and what it carries. */
internal class Endpoint(
    val method: String,
    val path: String,
    val query: List<Pair<String, String>> = emptyList(),
    val body: ByteArray? = null,
) {
    companion object {
        fun get(
            path: String,
            query: List<Pair<String, String>> = emptyList(),
        ) = Endpoint("GET", path, query)

        fun post(
            path: String,
            body: ByteArray? = null,
        ) = Endpoint("POST", path, body = body)
    }
}

/**
 * Sends one request and reads the answer as text or bytes. The request path is data:net's [CredentialedSender]; this
 * supplies Jellyfin's endpoint shape, its `Authorization` tag ([AuthTag]), the SDK-aware error mapping and the clock
 * reading. A credential never goes in a URL.
 */
internal class Transport(
    clients: ClientFactory,
    private val deviceIds: DeviceIdProvider,
    io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
) {
    private val sender =
        CredentialedSender(
            clients,
            mapError = { error, secure, tokenBearing -> ErrorMapper.map(error, tokenBearing, secure) },
            io = io,
            onResponse = ::noteServerClock,
        )

    /**
     * The server clock minus the device's at the latest answer of any status; null if that had no usable `Date`.
     * One per transport: device-wide, not per account.
     */
    @Volatile
    var serverClockOffset: Duration? = null
        private set

    private fun noteServerClock(response: Response) {
        serverClockOffset = serverClockOffset(response.headers, clock.now().toEpochMilliseconds())
    }

    suspend fun send(
        address: ServerAddress,
        endpoint: Endpoint,
        token: AccessToken? = null,
    ): ServerResult<String> = execute(address, endpoint, token, "application/json", CredentialedSender::readLimited)

    /**
     * Sends one request for an image and reads the answer as bytes: at most [MAX_LOGO_BYTES], and only when the server
     * says it is an image (an `image` content type). Anything else is a server error and nothing is kept: the bytes are
     * untrusted, and a caller decodes them with bounds of its own.
     */
    suspend fun sendImage(
        address: ServerAddress,
        endpoint: Endpoint,
        token: AccessToken? = null,
    ): ServerResult<ByteArray> = execute(address, endpoint, token, "image/*", ::readImage)

    private suspend fun <T> execute(
        address: ServerAddress,
        endpoint: Endpoint,
        token: AccessToken?,
        accept: String,
        body: (Response) -> ServerResult<T>,
    ): ServerResult<T> {
        val deviceId = deviceIds.deviceId()
        return sender.send(
            address,
            token,
            SenderCall(
                method = endpoint.method,
                body = endpoint.body,
                accept = accept,
                path = { url ->
                    url.addPathSegments(endpoint.path)
                    endpoint.query.forEach { (name, value) -> url.addQueryParameter(name, value) }
                },
                tag = { it.tag(AuthTag::class.java, AuthTag(deviceId, token)) },
                read = body,
            ),
        )
    }

    private fun readImage(response: Response): ServerResult<ByteArray> {
        if (response.body.contentType()?.type != "image") return ServerResult.Failure(MediaServerError.ServerError())
        val source = response.body.source()
        source.request(MediaServer.MAX_LOGO_BYTES + 1L)
        return if (source.buffer.size > MediaServer.MAX_LOGO_BYTES) {
            ServerResult.Failure(MediaServerError.ServerError())
        } else {
            ServerResult.Success(source.buffer.readByteArray())
        }
    }
}

/**
 * The server's `Date` header minus [deviceNowMs], or null when it is missing or not a date OkHttp reads (RFC 1123 and
 * its legacy forms). Never throws: bad input is no reading.
 */
internal fun serverClockOffset(
    headers: Headers,
    deviceNowMs: Long,
): Duration? =
    // java.util.Date, not java.time: OkHttp's own lenient HTTP-date parser, on every API level. A diagnostics read
    // never fails a request.
    runCatching { headers.getDate("Date")?.let { (it.time - deviceNowMs).milliseconds } }.getOrNull()
