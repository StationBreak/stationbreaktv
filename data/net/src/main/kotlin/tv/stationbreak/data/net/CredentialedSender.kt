// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import java.io.IOException

/** What one call looks like to [CredentialedSender]: its URL, its credential tag and how it reads the answer. */
class SenderCall<T>(
    val method: String,
    val body: ByteArray?,
    val accept: String,
    /** Adds the call's path and query to the base URL. A credential never goes here. */
    val path: (HttpUrl.Builder) -> Unit,
    /** Hands the device id and token to the client's interceptor on the request's tag; never a URL or a log. */
    val tag: (Request.Builder) -> Request.Builder,
    val read: (Response) -> ServerResult<T>,
)

/**
 * Sends one request on the no-redirect credentialed client and reads the answer: the one request path both adapters use
 * (ADR-0005). A 3xx is `Redirected`; a 401 on a call that sent a token is `SessionExpired`; any other failure is a
 * [MediaServerError] with no URL in it. The credential header scheme and the endpoint shape stay with the adapter.
 */
class CredentialedSender(
    private val clients: ClientFactory,
    /** The adapter's mapping of a thrown failure; `tokenBearing` makes a 401 `SessionExpired`, not a bad login. */
    private val mapError: (error: IOException, secure: Boolean, tokenBearing: Boolean) -> MediaServerError,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Sees every answer of any status, before it is read (the Jellyfin adapter's clock reading). */
    private val onResponse: (Response) -> Unit = {},
) {
    suspend fun <T> send(
        address: ServerAddress,
        token: AccessToken?,
        call: SenderCall<T>,
    ): ServerResult<T> {
        val url =
            address.baseUrl
                .toHttpUrlOrNull()
                ?.newBuilder()
                ?.also(call.path)
                ?.build()
                ?: return ServerResult.Failure(MediaServerError.InvalidAddress())
        val request =
            Request
                .Builder()
                .url(url)
                .header("Accept", call.accept)
                .let(call.tag)
                .method(call.method, requestBody(call))
                .build()
        return try {
            // Main-safe: the call and the body read run on `io`, not on the caller's dispatcher `await` resumes on.
            withContext(io) {
                clients.credentialed
                    .newCall(request)
                    .await()
                    .use {
                        onResponse(it)
                        read(it, tokenBearing = token != null, call.read)
                    }
            }
        } catch (error: IOException) {
            ServerResult.Failure(mapError(error, address.scheme == Scheme.Https, token != null))
        }
    }

    private fun requestBody(call: SenderCall<*>): RequestBody? {
        if (call.method == "GET") return null
        return (call.body ?: ByteArray(0)).toRequestBody(JSON)
    }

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

    companion object {
        /** The most of a text answer the adapters read (1 MiB): more is a server error, never an out-of-memory. */
        const val MAX_BODY_BYTES = 1 shl 20

        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val REDIRECTS = 300..399

        /** The answer as text, or a server error when it is over [MAX_BODY_BYTES]. */
        fun readLimited(response: Response): ServerResult<String> {
            val source = response.body.source()
            source.request(MAX_BODY_BYTES + 1L)
            return if (source.buffer.size > MAX_BODY_BYTES) {
                ServerResult.Failure(MediaServerError.ServerError())
            } else {
                ServerResult.Success(source.buffer.readUtf8())
            }
        }

        /**
         * The answer as bytes: at most [maxBytes], and only when the server says it is an image (an
         * `image` content type). Anything else is a server error and nothing is kept: the bytes are untrusted, and a
         * caller decodes them with bounds of its own.
         */
        fun readImage(
            response: Response,
            maxBytes: Int,
        ): ServerResult<ByteArray> {
            val isImage = response.body.contentType()?.type == "image"
            if (!isImage) return ServerResult.Failure(MediaServerError.ServerError())
            val source = response.body.source()
            source.request(maxBytes + 1L)
            return if (source.buffer.size > maxBytes) {
                ServerResult.Failure(MediaServerError.ServerError())
            } else {
                ServerResult.Success(source.buffer.readByteArray())
            }
        }
    }
}
