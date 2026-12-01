// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import org.jellyfin.sdk.api.client.exception.InvalidContentException
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.exception.SecureConnectionException
import org.jellyfin.sdk.api.client.exception.TimeoutException
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.data.net.TransportErrors

/**
 * The Jellyfin half of the error mapping (S0.3.4, Angua (Security) R11): the SDK collapses refused, DNS and timeout
 * failures into one wrapper type and TLS failures into `SecureConnectionException`, so the cause chain is read whole by
 * [TransportErrors], which is told which SDK types to count. Only these branches name the SDK.
 */
internal object ErrorMapper {
    /**
     * [tokenBearing] is true for a call that sent a token: a 401 then means the token is no longer good
     * ([MediaServerError.SessionExpired]) rather than a wrong password. [secure] is true when the call was on TLS.
     */
    fun map(
        error: Throwable,
        tokenBearing: Boolean = false,
        secure: Boolean = false,
    ): MediaServerError =
        TransportErrors.map(
            error,
            secure,
            status = { chain, names -> sdkStatus(chain, tokenBearing, names) },
            isTimeout = { it is TimeoutException },
            isTls = { it is SecureConnectionException },
        )

    private fun sdkStatus(
        chain: List<Throwable>,
        tokenBearing: Boolean,
        names: List<String>,
    ): MediaServerError? {
        val status = chain.filterIsInstance<InvalidStatusException>().firstOrNull()
        return when {
            status != null -> TransportErrors.fromStatus(status.status, tokenBearing, names)
            chain.any { it is InvalidContentException } -> MediaServerError.NotAMediaServer(names)
            else -> null
        }
    }
}
