// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.CredentialFreeProbe
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.ProbeSpec
import tv.stationbreak.data.net.ProbeTimeouts

/**
 * `GET {base}/System/Info/Public`: asks an address who it is, with no credentials of any kind. The probe itself is
 * data:net's [CredentialFreeProbe]; this supplies Jellyfin's endpoint, body checks ([ProbeChecks]) and error mapping.
 */
internal class ServerProbe(
    source: HttpClientSource,
    timeouts: ProbeTimeouts = ProbeTimeouts(),
    testInterceptors: List<Interceptor> = emptyList(),
    io: CoroutineDispatcher = Dispatchers.IO,
) : AddressProbe {
    constructor(
        baseClient: OkHttpClient,
        timeouts: ProbeTimeouts = ProbeTimeouts(),
        testInterceptors: List<Interceptor> = emptyList(),
        io: CoroutineDispatcher = Dispatchers.IO,
    ) : this(HttpClientSource { baseClient }, timeouts, testInterceptors, io)

    private val shared =
        CredentialFreeProbe(
            source,
            ProbeSpec(
                ENDPOINT,
                ProbeChecks.MAX_BODY_BYTES,
                ProbeChecks::check,
                { error, secure -> ErrorMapper.map(error, secure = secure) },
            ),
            timeouts,
            testInterceptors,
            io,
        )

    override suspend fun probe(address: ServerAddress): ServerResult<ResolvedServer> = shared.probe(address)

    companion object {
        const val ENDPOINT = "System/Info/Public"
    }
}
