// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Authenticator
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionSpec
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.Derived
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.ProbeTimeouts
import tv.stationbreak.data.net.RedirectDecision
import tv.stationbreak.data.net.RedirectPolicy
import tv.stationbreak.data.net.TransportErrors
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.toJavaDuration

/**
 * `GET {base}/emby/System/Info/Public`: asks an address who it is, with no credentials of any kind.
 *
 * COPIED from data:jellyfin's `ServerProbe` (#43, to dedupe into data:net once the spike's shape is settled): the
 * only changes are the endpoint, the checks ([EmbyProbeChecks]) and the error mapping (no SDK types). The derived
 * client keeps the base's trust configuration and drops its interceptors, cookie jar and authenticators, never follows
 * a redirect itself, and this class follows at most [RedirectPolicy.MAX_REDIRECTS], each only if [RedirectPolicy]
 * adopts it. The answer is size-limited before it is parsed.
 */
internal class EmbyProbe(
    source: HttpClientSource,
    private val timeouts: ProbeTimeouts = ProbeTimeouts(),
    private val testInterceptors: List<Interceptor> = emptyList(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val derived = Derived(source) { base -> derive(base) }

    private fun derive(baseClient: OkHttpClient): OkHttpClient =
        baseClient
            .newBuilder()
            .apply {
                interceptors().clear()
                networkInterceptors().clear()
                testInterceptors.forEach(::addInterceptor)
            }.cookieJar(CookieJar.NO_COOKIES)
            .authenticator(Authenticator.NONE)
            .proxyAuthenticator(Authenticator.NONE)
            .followRedirects(false)
            .followSslRedirects(false)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.CLEARTEXT))
            .connectTimeout(timeouts.connect.toJavaDuration())
            .readTimeout(timeouts.read.toJavaDuration())
            .callTimeout(timeouts.call.toJavaDuration())
            .build()

    private val maxRedirects = RedirectPolicy.MAX_REDIRECTS

    suspend fun probe(address: ServerAddress): ServerResult<ResolvedServer> = follow(address, address, maxRedirects)

    private suspend fun follow(
        original: ServerAddress,
        current: ServerAddress,
        redirectsLeft: Int,
    ): ServerResult<ResolvedServer> =
        when (val answer = fetch(current)) {
            is Answer.Body -> {
                EmbyProbeChecks.check(answer.text).map { ResolvedServer(current, it) }
            }

            is Answer.Failed -> {
                ServerResult.Failure(answer.error)
            }

            is Answer.Redirect -> {
                val decision = answer.target?.let { RedirectPolicy.decide(original, it, ENDPOINT, current) }
                if (decision is RedirectDecision.Adopt && redirectsLeft > 0) {
                    follow(original, decision.address, redirectsLeft - 1)
                } else {
                    ServerResult.Failure(MediaServerError.Redirected())
                }
            }
        }

    private sealed interface Answer {
        class Body(
            val text: String,
        ) : Answer

        class Redirect(
            val target: HttpUrl?,
        ) : Answer

        class Failed(
            val error: MediaServerError,
        ) : Answer
    }

    private suspend fun fetch(address: ServerAddress): Answer {
        // A parser-less failure: toHttpUrl() would throw with the host in its message.
        val url =
            address.baseUrl
                .toHttpUrlOrNull()
                ?.newBuilder()
                ?.addPathSegments(ENDPOINT)
                ?.build()
                ?: return Answer.Failed(MediaServerError.InvalidAddress())
        val request =
            Request
                .Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
        return try {
            withContext(io) {
                derived
                    .get()
                    .newCall(request)
                    .await()
                    .use(::read)
            }
        } catch (error: IOException) {
            Answer.Failed(TransportErrors.map(error, secure = address.scheme == Scheme.Https))
        }
    }

    private fun read(response: Response): Answer =
        when {
            response.isRedirect -> Answer.Redirect(response.header("Location")?.let(response.request.url::resolve))

            // The probe asks for a fixed endpoint, so a 404 means "something else is here", not "no such item".
            response.code == HTTP_NOT_FOUND -> Answer.Failed(MediaServerError.NotAMediaServer())

            response.code != HTTP_OK -> Answer.Failed(TransportErrors.fromStatus(response.code))

            else -> readLimited(response)
        }

    private fun readLimited(response: Response): Answer {
        val source = response.body.source()
        source.request(EmbyProbeChecks.MAX_BODY_BYTES + 1L)
        return if (source.buffer.size > EmbyProbeChecks.MAX_BODY_BYTES) {
            Answer.Failed(MediaServerError.NotAMediaServer())
        } else {
            Answer.Body(source.buffer.readUtf8())
        }
    }

    companion object {
        /** Under `/emby` as the docs say (UNVERIFIED: the no-prefix form also answers on a real Emby). */
        const val ENDPOINT = "emby/System/Info/Public"
        private const val HTTP_OK = 200
        private const val HTTP_NOT_FOUND = 404
    }
}

internal suspend fun Call.await(): Response =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onFailure(
                    call: Call,
                    e: IOException,
                ) = continuation.resumeWithException(e)

                override fun onResponse(
                    call: Call,
                    response: Response,
                ) = continuation.resume(response) { response.close() }
            },
        )
    }
