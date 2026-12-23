// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.ProbeTimeouts
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

private val VERSION = ServerVersion(1, 41, 3)

private const val IDENTITY =
    """{"MediaContainer":{"size":0,"claimed":true,"machineIdentifier":"machine-0001","version":"1.41.3.9314-a0bfb8370"}}"""

class PlexDiscoveryTest {
    private val userRaw = fake("user")
    private val userToken = AccessToken(userRaw)
    private val serverToken = fake("server")
    private val plexTv = FakePlexTv()
    private val identity = MockWebServer()
    private val identityLog = CopyOnWriteArrayList<RecordedRequest>()

    init {
        identity.dispatcher =
            object : mockwebserver3.Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    identityLog += request
                    return json(IDENTITY)
                }
            }
        identity.start()
    }

    @AfterTest
    fun close() {
        plexTv.close()
        identity.close()
    }

    private fun discovery(probe: AddressProbe) = PlexDiscovery(PlexResourcesClient(plexTv.transport()), probe)

    private fun refused(): ServerResult<ResolvedServer> = ServerResult.Failure(MediaServerError.ConnectionRefused())

    private fun loopback(port: Int = identity.port) = ServerAddress(Scheme.Http, "127.0.0.1", port)

    private fun answer(
        machineId: String,
        at: ServerAddress,
    ): ServerResult<ResolvedServer> =
        ServerResult.Success(
            ResolvedServer(at, ServerInfo("Plex Media Server", PlexIds.server(machineId), VERSION, ServerKind.Plex)),
        )

    @Test
    fun theBestConnectionThatAnswersWinsAndTheIdIsTheMachineIdentifier() =
        runBlocking {
            plexTv.reply = { json(resourcesJson(serverToken)) }
            val tried = mutableListOf<String>()
            val probe =
                AddressProbe { address ->
                    tried += address.host
                    if (address.host.startsWith("192-0-2-10")) {
                        ServerResult.Failure(MediaServerError.ConnectionRefused())
                    } else {
                        answer("machine-0001", address)
                    }
                }

            val chosen = (discovery(probe).discover(userToken) as ServerResult.Success).value.single()

            assertEquals(listOf("192-0-2-10.abc.plex.direct", "198-51-100-2.abc.plex.direct"), tried)
            assertEquals("198-51-100-2.abc.plex.direct", chosen.address.host)
            assertEquals(PlexIds.server("machine-0001"), chosen.info.id)
            assertEquals("Demo", chosen.info.name)
            assertEquals(ServerKind.Plex, chosen.info.kind)
            assertFalse(chosen.relayed)
        }

    @Test
    fun aConnectionWhoseServerHasAnotherMachineIdentifierIsRejected() =
        runBlocking {
            plexTv.reply = { json(resourcesJson(serverToken)) }
            val probe =
                AddressProbe { address ->
                    answer(if (address.host.startsWith("demo")) "machine-0001" else "someone-else", address)
                }

            val chosen = (discovery(probe).discover(userToken) as ServerResult.Success).value.single()

            assertEquals("demo.example.net", chosen.address.host)
        }

    @Test
    fun aProbeThatEndedAtAnotherAddressIsRejected() =
        runBlocking {
            plexTv.reply = { json(resourcesJson(serverToken)) }
            val elsewhere = ServerAddress(Scheme.Https, "elsewhere.example.net", 443)
            val probe = AddressProbe { answer("machine-0001", elsewhere) }

            assertEquals(emptyList(), (discovery(probe).discover(userToken) as ServerResult.Success).value)
        }

    @Test
    fun aServerWithNoConnectionThatAnswersIsLeftOut() =
        runBlocking {
            plexTv.reply = { json(resourcesJson(serverToken)) }
            val probe = AddressProbe { ServerResult.Failure(MediaServerError.ConnectionRefused()) }

            assertEquals(emptyList(), (discovery(probe).discover(userToken) as ServerResult.Success).value)
        }

    @Test
    fun aRelayIsChosenOnlyWhenNothingElseAnswersAndIsFlagged() =
        runBlocking {
            val relay = """{"uri":"https://relay.example.net:443","local":false,"relay":true}"""
            val local = """{"uri":"https://local.example.net:32400","local":true,"relay":false}"""
            plexTv.reply = { json(resourcesJson(serverToken, connections = "$relay,$local")) }
            val onlyRelay =
                AddressProbe { address ->
                    if (address.host.startsWith(
                            "relay",
                        )
                    ) {
                        answer("machine-0001", address)
                    } else {
                        ServerResult.Failure(MediaServerError.ConnectionRefused())
                    }
                }
            val all = AddressProbe { address -> answer("machine-0001", address) }

            assertTrue((discovery(onlyRelay).discover(userToken) as ServerResult.Success).value.single().relayed)
            assertFalse((discovery(all).discover(userToken) as ServerResult.Success).value.single().relayed)
        }

    @Test
    fun noMoreThanTheProbeCapIsProbedAndItIsSpentInOrder() =
        runBlocking {
            val connections = (1..30).joinToString(",") { """{"uri":"https://h$it.example.net:443","local":true}""" }
            plexTv.reply = { json(resourcesJson(serverToken, connections = connections)) }
            val tried = mutableListOf<String>()
            val probe =
                AddressProbe { address ->
                    tried += address.host
                    refused()
                }

            val found = (discovery(probe).discover(userToken) as ServerResult.Success).value

            assertEquals(emptyList(), found)
            assertEquals(PlexDiscovery.MAX_PROBES, tried.size)
        }

    private fun twoServers(
        first: Int,
        second: Int,
    ): String {
        fun server(
            id: String,
            count: Int,
        ): String {
            val list = (1..count).joinToString(",") { """{"uri":"https://$id-$it.example.net:443","local":true}""" }
            return """{"provides":"server","clientIdentifier":"$id","accessToken":"t-$id","connections":[$list]}"""
        }
        return "[${server("s1", first)},${server("s2", second)}]"
    }

    @Test
    fun aFailedServerSpendsAllItsCandidatesAndTheNextOnlyGetsWhatIsLeft() =
        runBlocking {
            plexTv.reply = { json(twoServers(first = 5, second = 20)) }
            val tried = mutableListOf<String>()
            val probe =
                AddressProbe { address ->
                    tried += address.host.substringBefore('-')
                    refused()
                }

            discovery(probe).discover(userToken)

            assertEquals(5, tried.count { it == "s1" })
            assertEquals(PlexDiscovery.MAX_PROBES - 5, tried.count { it == "s2" })
        }

    @Test
    fun aWinnerAtZeroBasedIndexTwoCostsThreeProbes() =
        runBlocking {
            plexTv.reply = { json(twoServers(first = 6, second = 30)) }
            val tried = mutableListOf<String>()
            val probe =
                AddressProbe { address ->
                    tried += address.host.substringBefore('-')
                    // The third connection of the first server answers: three probes for it, nine left for the next.
                    if (address.host ==
                        "s1-3.example.net"
                    ) {
                        answer("s1", address)
                    } else {
                        ServerResult.Failure(MediaServerError.ConnectionRefused())
                    }
                }

            val found = (discovery(probe).discover(userToken) as ServerResult.Success).value

            assertEquals(listOf(PlexIds.server("s1").value), found.map { it.info.id.value })
            assertEquals(3, tried.count { it == "s1" })
            assertEquals(PlexDiscovery.MAX_PROBES - 3, tried.count { it == "s2" })
        }

    @Test
    fun anExhaustedBudgetProbesNoLaterServerAtAll() =
        runBlocking {
            plexTv.reply = { json(twoServers(first = 16, second = 5)) }
            val tried = mutableListOf<String>()
            val probe =
                AddressProbe { address ->
                    tried += address.host.substringBefore('-')
                    refused()
                }

            discovery(probe).discover(userToken)

            assertEquals(PlexDiscovery.MAX_PROBES, tried.size)
            assertEquals(0, tried.count { it == "s2" })
        }

    @Test
    fun theProductionResourcesClientIsBoundToClientsPlexTv() {
        assertEquals(Scheme.Https, CLIENTS_PLEX_TV.scheme)
        assertEquals("clients.plex.tv", CLIENTS_PLEX_TV.host)
        // Built the production way, it needs no address of its own.
        PlexResourcesClient.https(
            ClientFactory(OkHttpClient(), PlexAuthInterceptor(TEST_IDENTITY), ProbeTimeouts()),
            DeviceIdProvider { TEST_CLIENT_ID },
        )
    }

    @Test
    fun aFailureToListTheServersIsReturned() =
        runBlocking {
            plexTv.reply = { status(401) }

            val result = discovery(AddressProbe { error("never probed") }).discover(userToken)

            assertTrue((result as ServerResult.Failure).error is MediaServerError.SessionExpired)
        }

    @Test
    fun theUserTokenGoesToPlexTvOnlyAndTheServerTokenToNoOneHere() =
        runBlocking {
            val uri = "http://127.0.0.1:${identity.port}"
            val connection = """{"uri":"$uri","local":true,"relay":false}"""
            plexTv.reply = { json(resourcesJson(serverToken, connections = connection)) }
            val probe =
                PlexIdentityProbe(HttpClientSource { OkHttpClient() }, ProbeTimeouts(2.seconds, 2.seconds, 5.seconds))

            val found = discovery(probe).discover(userToken) { it == loopback() }
            val chosen = (found as ServerResult.Success).value.single()

            assertEquals(PlexIds.server("machine-0001"), chosen.info.id)
            assertEquals(1, plexTv.log.size)
            val listed = plexTv.log.single()
            assertEquals(userRaw, listed.headers["X-Plex-Token"])
            assertEquals(
                "/api/v2/resources?includeHttps=1&includeRelay=1&includeIPv6=1",
                listed.url.encodedPath + "?" + listed.url.encodedQuery,
            )
            // The server answered the identity probe, and saw no credential of any kind.
            assertEquals(listOf("/identity"), identityLog.map { it.url.encodedPath })
            assertNull(identityLog.single().headers["X-Plex-Token"])
            assertNull(identityLog.single().headers["Authorization"])
            // And the server token never appeared in any request, to either host.
            val everything = (plexTv.log + identityLog).joinToString { it.headers.toString() + it.url }
            assertFalse(serverToken in everything)
            assertFalse(userRaw in identityLog.joinToString { it.headers.toString() + it.url })
        }

    @Test
    fun anIdentityAnswerNeedsAMachineIdentifierAndAVersion() {
        val ok = PlexIdentityProbe.check(IDENTITY) as ServerResult.Success
        assertEquals(PlexIds.server("machine-0001"), ok.value.id)
        assertEquals(VERSION, ok.value.version)
        val bare = """{"machineIdentifier":"m","version":"1.0.0"}"""
        assertIs<ServerResult.Success<ServerInfo>>(PlexIdentityProbe.check(bare))
        for (body in listOf(
            """{"MediaContainer":{"version":"1.0.0"}}""",
            """{"MediaContainer":{"machineIdentifier":"m"}}""",
            "[]",
            "<xml/>",
            "",
            """{"machineIdentifier":"${"x".repeat(65)}","version":"1.0.0"}""",
        )) {
            assertIs<ServerResult.Failure>(PlexIdentityProbe.check(body), body)
        }
    }
}
