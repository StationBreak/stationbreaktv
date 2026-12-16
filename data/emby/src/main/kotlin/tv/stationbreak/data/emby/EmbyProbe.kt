// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.Interceptor
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.CredentialFreeProbe
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.ProbeSpec
import tv.stationbreak.data.net.ProbeTimeouts
import tv.stationbreak.data.net.TransportErrors

/**
 * `GET {base}/emby/System/Info/Public`: asks an address who it is, with no credentials of any kind. The probe itself
 * is data:net's [CredentialFreeProbe]; this supplies Emby's endpoint, body checks ([EmbyProbeChecks]) and error
 * mapping (no SDK types).
 */
internal class EmbyProbe(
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
                EmbyProbeChecks.MAX_BODY_BYTES,
                EmbyProbeChecks::check,
                { error, secure -> TransportErrors.map(error, secure = secure) },
            ),
            timeouts,
            testInterceptors,
            io,
        )

    override suspend fun probe(address: ServerAddress): ServerResult<ResolvedServer> = shared.probe(address)

    companion object {
        /** Under `/emby` as the docs say. Verified on Emby 4.11.0.24: the no-prefix form answers too, same body. */
        const val ENDPOINT = "emby/System/Info/Public"
    }
}
