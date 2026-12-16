// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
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
import tv.stationbreak.data.net.TransportErrors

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
 * Sends one request and reads the answer as text. The request path is data:net's [CredentialedSender]; this supplies
 * Emby's endpoint shape (encoded segments under `emby`) and its credential tag ([EmbyAuthTag]). A credential never goes
 * in a URL.
 */
internal class EmbyTransport(
    clients: ClientFactory,
    private val deviceIds: DeviceIdProvider,
    io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val sender = CredentialedSender(clients, { error, secure, _ -> TransportErrors.map(error, secure) }, io)

    suspend fun send(
        address: ServerAddress,
        endpoint: EmbyEndpoint,
        token: AccessToken? = null,
    ): ServerResult<String> = execute(address, endpoint, token, "application/json", CredentialedSender::readLimited)

    /**
     * [send] for an image: the bytes of an answer that says it is an image (an `image` content type), size-capped.
     * Anything else is a server error and nothing is kept: the bytes are untrusted, and a caller decodes them with
     * bounds of its own.
     */
    suspend fun sendImage(
        address: ServerAddress,
        endpoint: EmbyEndpoint,
        token: AccessToken? = null,
    ): ServerResult<ByteArray> = execute(address, endpoint, token, "image/*", ::readImage)

    private suspend fun <T> execute(
        address: ServerAddress,
        endpoint: EmbyEndpoint,
        token: AccessToken?,
        accept: String,
        read: (Response) -> ServerResult<T>,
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
                    endpoint.segments.forEach(url::addPathSegment)
                    endpoint.query.forEach { (name, value) -> url.addQueryParameter(name, value) }
                },
                tag = { it.tag(EmbyAuthTag::class.java, EmbyAuthTag(deviceId, token)) },
                read = read,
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
