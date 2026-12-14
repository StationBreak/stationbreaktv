// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.TransportErrors
import tv.stationbreak.data.net.await
import java.io.IOException

/** The most of an answer the adapter reads (1 MiB): more is a server error, never an out-of-memory. */
internal const val MAX_BODY_BYTES = 1 shl 20

/**
 * One call to the server: its method, its path segments under the base address (each one encoded, so an id can't add a
 * segment), its query and what it carries. The `emby` API root is added here, once. A credential never goes in a URL:
 * the query is paging and filters only.
 */
internal class EmbyEndpoint(
    val method: String,
    val segments: List<String>,
    val query: List<Pair<String, String>> = emptyList(),
    val body: ByteArray? = null,
) {
    companion object {
        fun get(
            vararg segments: String,
            query: List<Pair<String, String>> = emptyList(),
        ) = EmbyEndpoint("GET", listOf("emby") + segments, query)

        fun post(
            vararg segments: String,
            body: ByteArray? = null,
        ) = EmbyEndpoint("POST", listOf("emby") + segments, body = body)
    }
}

/**
 * Sends one request on the no-redirect client and reads the answer as text. COPIED from data:jellyfin's `Transport`
 * (#43, to dedupe later), minus the image path. It hands the credentials to the client's interceptor through the
 * request's tag ([EmbyAuthTag]), never puts one in a URL, and turns every failure into a [MediaServerError] with no URL
 * in it. A 3xx is `Redirected`; a 401 on a call that sent a token is `SessionExpired`.
 */
internal class EmbyTransport(
    private val clients: ClientFactory,
    private val deviceIds: DeviceIdProvider,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun send(
        address: ServerAddress,
        endpoint: EmbyEndpoint,
        token: AccessToken? = null,
    ): ServerResult<String> {
        val url =
            address.baseUrl
                .toHttpUrlOrNull()
                ?.newBuilder()
                ?.apply {
                    endpoint.segments.forEach(::addPathSegment)
                    endpoint.query.forEach { (name, value) -> addQueryParameter(name, value) }
                }?.build()
                ?: return ServerResult.Failure(MediaServerError.InvalidAddress())
        val request =
            Request
                .Builder()
                .url(url)
                .header("Accept", "application/json")
                .tag(EmbyAuthTag::class.java, EmbyAuthTag(deviceIds.deviceId(), token))
                .method(endpoint.method, requestBody(endpoint))
                .build()
        return try {
            // Main-safe: the call and the body read run on `io`, not on the caller's dispatcher `await` resumes on.
            withContext(io) {
                clients.credentialed
                    .newCall(request)
                    .await()
                    .use { read(it, tokenBearing = token != null) }
            }
        } catch (error: IOException) {
            val secure = address.scheme == Scheme.Https
            ServerResult.Failure(TransportErrors.map(error, secure))
        }
    }

    private fun requestBody(endpoint: EmbyEndpoint) =
        if (endpoint.method == "GET") null else (endpoint.body ?: ByteArray(0)).toRequestBody(JSON)

    private fun read(
        response: Response,
        tokenBearing: Boolean,
    ): ServerResult<String> =
        when {
            response.code in REDIRECTS -> ServerResult.Failure(MediaServerError.Redirected())
            !response.isSuccessful -> ServerResult.Failure(TransportErrors.fromStatus(response.code, tokenBearing))
            else -> readLimited(response)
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
