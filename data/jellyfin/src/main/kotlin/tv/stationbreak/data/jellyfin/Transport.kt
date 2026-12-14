// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.TransportErrors
import tv.stationbreak.data.net.await
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The most of an answer the adapter reads (1 MiB): more is a server error, never an out-of-memory. */
internal const val MAX_BODY_BYTES = 1 shl 20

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
 * Sends one request on the no-redirect client and reads the answer as text. It adds the `Authorization` header through
 * the request's tag, never puts a credential in a URL, and turns every failure into a [MediaServerError] with no URL
 * in it. A 3xx is `Redirected`; a 401 on a call that sent a token is `SessionExpired`.
 */
internal class Transport(
    private val clients: ClientFactory,
    private val deviceIds: DeviceIdProvider,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
) {
    /**
     * The server clock minus the device's at the latest answer of any status; null if that had no usable `Date`.
     * One per transport: device-wide, not per account.
     */
    @Volatile
    var serverClockOffset: Duration? = null
        private set

    suspend fun send(
        address: ServerAddress,
        endpoint: Endpoint,
        token: AccessToken? = null,
    ): ServerResult<String> = execute(address, endpoint, token, "application/json", ::readLimited)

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
        val url =
            address.baseUrl
                .toHttpUrlOrNull()
                ?.newBuilder()
                ?.addPathSegments(endpoint.path)
                ?.apply { endpoint.query.forEach { (name, value) -> addQueryParameter(name, value) } }
                ?.build()
                ?: return ServerResult.Failure(MediaServerError.InvalidAddress())
        val request =
            Request
                .Builder()
                .url(url)
                .header("Accept", accept)
                .tag(AuthTag::class.java, AuthTag(deviceIds.deviceId(), token))
                .method(endpoint.method, requestBody(endpoint))
                .build()
        return try {
            // Main-safe: the call and the body read run on `io`, not on the caller's dispatcher `await` resumes on.
            withContext(io) {
                clients.credentialed
                    .newCall(request)
                    .await()
                    .use {
                        serverClockOffset = serverClockOffset(it.headers, clock.now().toEpochMilliseconds())
                        read(it, tokenBearing = token != null, body)
                    }
            }
        } catch (error: IOException) {
            val secure = address.scheme == Scheme.Https
            ServerResult.Failure(ErrorMapper.map(error, tokenBearing = token != null, secure = secure))
        }
    }

    private fun requestBody(endpoint: Endpoint) =
        if (endpoint.method == "GET") null else (endpoint.body ?: ByteArray(0)).toRequestBody(JSON)

    private fun <T> read(
        response: Response,
        tokenBearing: Boolean,
        body: (Response) -> ServerResult<T>,
    ): ServerResult<T> =
        when {
            response.code in REDIRECTS -> ServerResult.Failure(MediaServerError.Redirected())
            !response.isSuccessful -> ServerResult.Failure(TransportErrors.fromStatus(response.code, tokenBearing))
            else -> body(response)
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

    private fun readLimited(response: Response): ServerResult<String> {
        val source = response.body.source()
        source.request(MAX_BODY_BYTES + 1L)
        return if (source.buffer.size > MAX_BODY_BYTES) {
            ServerResult.Failure(MediaServerError.ServerError())
        } else {
            ServerResult.Success(source.buffer.readUtf8())
        }
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
        val REDIRECTS = 300..399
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
