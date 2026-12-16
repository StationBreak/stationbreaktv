// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import tv.stationbreak.core.domain.MediaServerError
import java.io.InterruptedIOException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Turns whatever a call threw into a [MediaServerError] (S0.3.4, Angua (Security) R11), for any adapter.
 *
 * The whole cause chain is read, not just the top. Only exception types and messages are inspected, never copied: the
 * result carries the chain's class names and nothing else, because a message can hold a URL, a host or a token.
 * [CancellationException] is rethrown, never mapped. An adapter that wraps failures in its own types passes what only
 * it can recognise ([map]'s `status`, `isTimeout`, `isTls`); every other rule is here, in a fixed order.
 */
object TransportErrors {
    private const val STATUS_UNAUTHORIZED = 401
    private const val STATUS_FORBIDDEN = 403
    private const val STATUS_NOT_FOUND = 404
    private val SERVER_ERRORS = 500..599

    /**
     * Order: [status] (the adapter's own answer, read first), then DNS, timeouts, TLS, the connection. [secure] is true
     * when the call was on TLS: a connection closed before any answer is then a failed handshake.
     */
    fun map(
        error: Throwable,
        secure: Boolean = false,
        status: (chain: List<Throwable>, names: List<String>) -> MediaServerError? = { _, _ -> null },
        isTimeout: (Throwable) -> Boolean = { false },
        isTls: (Throwable) -> Boolean = { false },
    ): MediaServerError {
        if (error is CancellationException) throw error
        val graph = error.causeGraph()
        val chain = graph.nodes
        val names = chain.map { it.javaClass.name }
        val mapped =
            status(chain, names)
                ?: lookup(chain, names)
                ?: timeout(chain, names, isTimeout)
                ?: TlsErrors.map(chain, names, isTls)
                ?: NetworkErrors.map(chain, names, secure)
                ?: MediaServerError.Unknown(names)
        // Past the cap there may be a TLS failure nobody read, so nothing that allows the http fallback is reported.
        return if (graph.truncated && mapped.allowsHttpFallback()) MediaServerError.Unknown(names) else mapped
    }

    /**
     * The error for an HTTP status that arrived as a response, not an exception. A 404 is [MediaServerError.NotFound];
     * only a probe, which asks for a fixed endpoint, reads a 404 as "not a media server".
     */
    fun fromStatus(
        code: Int,
        tokenBearing: Boolean = false,
        causes: List<String> = emptyList(),
    ): MediaServerError =
        when (code) {
            STATUS_UNAUTHORIZED -> unauthorized(tokenBearing, causes)
            STATUS_FORBIDDEN -> MediaServerError.HttpForbidden(causes)
            STATUS_NOT_FOUND -> MediaServerError.NotFound(causes)
            in SERVER_ERRORS -> MediaServerError.ServerError(causes)
            else -> MediaServerError.Unknown(causes)
        }

    private fun unauthorized(
        tokenBearing: Boolean,
        causes: List<String>,
    ): MediaServerError {
        val expired = MediaServerError.SessionExpired(causes)
        return if (tokenBearing) expired else MediaServerError.HttpUnauthorized(causes)
    }

    private fun MediaServerError.allowsHttpFallback() =
        this is MediaServerError.ConnectionRefused ||
            this is MediaServerError.NetworkUnreachable ||
            this is MediaServerError.NotTls

    private fun lookup(
        chain: List<Throwable>,
        names: List<String>,
    ): MediaServerError? = if (chain.any { it is UnknownHostException }) MediaServerError.DnsFailure(names) else null

    private fun timeout(
        chain: List<Throwable>,
        names: List<String>,
        adapterTimeout: (Throwable) -> Boolean,
    ): MediaServerError? {
        val timedOut = chain.any { isTimeout(it) || adapterTimeout(it) }
        return if (timedOut) MediaServerError.Timeout(names) else null
    }

    // SocketTimeoutException is an InterruptedIOException.
    private fun isTimeout(e: Throwable): Boolean = e is InterruptedIOException || e.says("timed out", "etimedout")
}
