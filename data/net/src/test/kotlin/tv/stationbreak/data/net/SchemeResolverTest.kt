// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** https first; http only after a refusal, an unreachable network or a plaintext answer; an explicit scheme exactly. */
class SchemeResolverTest {
    private val info = ServerInfo("s", ServerId("id"), ServerVersion(1, 0, 0))
    private val asked = mutableListOf<ServerAddress>()

    private fun resolver(httpsError: MediaServerError?) =
        SchemeResolver { address ->
            asked += address
            if (address.scheme == Scheme.Https && httpsError != null) {
                ServerResult.Failure(httpsError)
            } else {
                ServerResult.Success(ResolvedServer(address, info))
            }
        }

    private fun discover(
        resolver: SchemeResolver,
        scheme: Scheme? = null,
    ) = runBlocking { resolver.discover(AddressCandidate(scheme, "tv.example", null, "")) }

    @Test
    fun httpIsTriedOnlyAfterRefusedUnreachableOrNotTls() {
        val errors =
            listOf(
                MediaServerError.ConnectionRefused(),
                MediaServerError.NetworkUnreachable(),
                MediaServerError.NotTls(),
            )
        for (error in errors) {
            asked.clear()
            val resolved = (discover(resolver(error)) as ServerResult.Success).value
            assertEquals(listOf(Scheme.Https, Scheme.Http), asked.map { it.scheme }, error.toString())
            assertEquals(Scheme.Http, resolved.address.scheme)
            assertEquals(true, resolved.resolvedByFallback)
        }
    }

    @Test
    fun anyOtherFailureIsFinalAndNeverFallsBack() {
        val errors =
            listOf(MediaServerError.Timeout(), MediaServerError.NotAMediaServer(), MediaServerError.Redirected())
        for (error in errors) {
            asked.clear()
            assertIs<ServerResult.Failure>(discover(resolver(error)))
            assertEquals(listOf(Scheme.Https), asked.map { it.scheme }, error.toString())
        }
    }

    @Test
    fun anExplicitSchemeIsProbedOnceAndNeverTheOtherWay() {
        assertIs<ServerResult.Failure>(discover(resolver(MediaServerError.ConnectionRefused()), Scheme.Https))
        assertEquals(listOf(Scheme.Https), asked.map { it.scheme })
        asked.clear()
        discover(resolver(null), Scheme.Http)
        assertEquals(listOf(Scheme.Http), asked.map { it.scheme })
    }
}
