// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.data.net.AddressCandidate

/**
 * Picks `https` or `http` for an address typed without a scheme. COPIED from data:jellyfin's `SchemeResolver` (#43,
 * to dedupe later): `https` first, then `http` only after a refusal, an unreachable network or a plaintext answer to
 * the TLS hello. Every other failure is final, and an explicit scheme is honoured exactly.
 */
internal class EmbySchemeResolver(
    private val probe: EmbyProbe,
) {
    suspend fun discover(candidate: AddressCandidate): ServerResult<ResolvedServer> {
        val explicit = candidate.explicit
        val first = probe.probe(explicit ?: candidate.at(Scheme.Https))
        val fallBack = explicit == null && first.errorOrNull()?.let(::allowsHttpFallback) == true
        return if (fallBack) {
            probe.probe(candidate.at(Scheme.Http).copy(viaFallback = true))
        } else {
            first
        }
    }

    private fun allowsHttpFallback(error: MediaServerError): Boolean =
        error is MediaServerError.ConnectionRefused ||
            error is MediaServerError.NetworkUnreachable ||
            error is MediaServerError.NotTls
}
