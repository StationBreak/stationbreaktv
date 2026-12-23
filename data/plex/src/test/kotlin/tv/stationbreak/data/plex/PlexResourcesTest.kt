// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The shape of a real answer (#1505): one server with a public https connection and two local `plex.direct` ones. */
private fun serverEntry(
    id: String,
    name: String = "Demo",
) = """{"name":"$name","provides":"server","clientIdentifier":"$id","accessToken":"t","connections":[]}"""

internal fun resourcesJson(
    serverToken: String,
    machineId: String = "machine-0001",
    connections: String = DOC_CONNECTIONS,
): String =
    """[
      {"name":"Living room player","provides":"player","clientIdentifier":"player-1","accessToken":"$serverToken","connections":[]},
      {"name":"Demo","provides":"server","clientIdentifier":"$machineId","owned":true,"accessToken":"$serverToken",
       "connections":[$connections]}
    ]"""

private const val DOC_CONNECTIONS = """
  {"protocol":"https","address":"203.0.113.9","port":443,"uri":"https://demo.example.net:443","local":false,"relay":false,"IPv6":false},
  {"protocol":"https","address":"192.0.2.10","port":32400,"uri":"https://192-0-2-10.abc.plex.direct:32400","local":true,"relay":false,"IPv6":false},
  {"protocol":"https","address":"198.51.100.2","port":8443,"uri":"https://198-51-100-2.abc.plex.direct:8443","local":true,"relay":false,"IPv6":false}"""

class PlexResourcesTest {
    private val token = fake("server")

    private fun servers(json: String): List<PlexServer> = (PlexResources.parse(json) as ServerResult.Success).value

    private fun address(
        host: String,
        scheme: Scheme = Scheme.Https,
        port: Int = 32400,
    ) = ServerAddress(scheme, host, port)

    @Test
    fun onlyServersAreKeptAndTheIdIsTheClientIdentifier() {
        val list = servers(resourcesJson(token))

        assertEquals(1, list.size)
        assertEquals(PlexIds.server("machine-0001").value, list.single().id.value)
        assertEquals("Demo", list.single().name)
        assertEquals(3, list.single().connections.size)
    }

    @Test
    fun theLocalConnectionsComeFirstThenTheRemoteOne() {
        val order = PlexResources.candidates(servers(resourcesJson(token)).single()) { false }

        assertEquals(
            listOf("192-0-2-10.abc.plex.direct", "198-51-100-2.abc.plex.direct", "demo.example.net"),
            order.map { it.address.host },
        )
    }

    @Test
    fun aRelayConnectionIsLastEvenWhenListedFirst() {
        val relay = """{"uri":"https://relay.example.net:443","local":false,"relay":true}"""
        val remote = """{"uri":"https://remote.example.net:443","local":false,"relay":false}"""
        val local = """{"uri":"https://local.example.net:32400","local":true,"relay":false}"""
        val server = servers(resourcesJson(token, connections = "$relay,$remote,$local")).single()
        val order = PlexResources.candidates(server) { false }

        val hosts = order.map { it.address.host }
        assertEquals(listOf("local.example.net", "remote.example.net", "relay.example.net"), hosts)
        assertTrue(order.last().relay)
    }

    @Test
    fun httpsBeatsHttpAndIpv4BeatsIpv6WithinOneKind() {
        val http = """{"uri":"http://192.0.2.1:32400","local":true,"relay":false}"""
        val v6 = """{"uri":"https://v6.example.net:32400","local":true,"relay":false,"IPv6":true}"""
        val https = """{"uri":"https://v4.example.net:32400","local":true,"relay":false}"""
        val server = servers(resourcesJson(token, connections = "$http,$v6,$https")).single()
        val order = PlexResources.candidates(server) { true }

        assertEquals(listOf("v4.example.net", "v6.example.net", "192.0.2.1"), order.map { it.address.host })
    }

    @Test
    fun aCleartextConnectionIsACandidateOnlyForTheAddressTheUserAcknowledged() {
        val http = """{"uri":"http://192.0.2.1:32400","local":true,"relay":false}"""
        val other = """{"uri":"http://192.0.2.2:32400","local":true,"relay":false}"""
        val server = servers(resourcesJson(token, connections = "$http,$other")).single()

        assertEquals(emptyList(), PlexResources.candidates(server) { false })
        assertEquals(
            listOf("192.0.2.1"),
            PlexResources.candidates(server) { it == address("192.0.2.1", Scheme.Http) }.map { it.address.host },
        )
    }

    @Test
    fun anEntryThatIsNotUsableIsDroppedAndTheRestStays() {
        val bad =
            listOf(
                """{"provides":"server","clientIdentifier":"no-token","connections":[]}""",
                """{"provides":"server","accessToken":"t","connections":[]}""",
                """{"provides":"server","clientIdentifier":"bad-token","accessToken":"a b","connections":[]}""",
                """{"provides":"server","clientIdentifier":"crlf","accessToken":"a\r\nX: y","connections":[]}""",
                """{"provides":"player","clientIdentifier":"p","accessToken":"t","connections":[]}""",
                "7",
                "null",
            )
        val good = """{"provides":"server,client","clientIdentifier":"ok","accessToken":"$token","connections":[]}"""

        val kept = servers("[${bad.joinToString(",")},$good]").map { it.id.value }
        assertEquals(listOf(PlexIds.server("ok").value), kept)
    }

    @Test
    fun aConnectionWithAPathUserInfoOrOddSchemeIsDropped() {
        val odd =
            listOf(
                """{"uri":"https://a.example.net:443/library"}""",
                """{"uri":"https://user:pw@b.example.net:443"}""",
                """{"uri":"https://c.example.net:443/?x=1"}""",
                """{"uri":"ftp://d.example.net:21"}""",
                """{"uri":"not a url"}""",
                """{"uri":7}""",
                """{}""",
            )
        val ok = """{"uri":"https://ok.example.net:443"}"""
        val server = servers(resourcesJson(token, connections = "${odd.joinToString(",")},$ok")).single()

        assertEquals(listOf("ok.example.net"), server.connections.map { it.address.host })
    }

    @Test
    fun aPasswordOnlyUserInfoOrAnIpv6LiteralIsHandledNotTrusted() {
        val odd =
            listOf(
                """{"uri":"https://:pw@a.example.net:443"}""",
                """{"uri":"https://[2001:db8::1]:32400","local":true}""",
            )
        val ok = """{"uri":"https://ok.example.net:443"}"""

        val server = servers(resourcesJson(token, connections = "${odd.joinToString(",")},$ok")).single()

        assertTrue("a.example.net" !in server.connections.map { it.address.host })
        assertTrue("ok.example.net" in server.connections.map { it.address.host })
    }

    @Test
    fun aRepeatedClientIdentifierKeepsTheFirstServerOnly() {
        val first = serverEntry("same", name = "First")
        val second = serverEntry("same", name = "Second")

        assertEquals(listOf("First"), servers("[$first,$second]").map { it.name })
    }

    @Test
    fun anIdWithAControlCharacterOrASpaceIsNotAServer() {
        val ids = listOf("a b", "a\\u0007b", "a\\r\\nb")

        assertEquals(emptyList(), servers("[${ids.joinToString(",") { serverEntry(it) }}]"))
    }

    @Test
    fun anAnswerThatIsNotAnArrayOrNotJsonIsAServerError() {
        for (text in listOf("{}", "not json", "\"x\"", "")) {
            assertIs<ServerResult.Failure>(PlexResources.parse(text), text)
        }
    }

    @Test
    fun aHostileNameFallsBackAndAHugeListIsCapped() {
        val named = serverEntry("s", name = "a\u0007b")
        assertEquals("Plex server", servers("[$named]").single().name)

        val many = (1..100).joinToString(",") { serverEntry("s$it") }
        assertEquals(32, servers("[$many]").size)
    }

    @Test
    fun toStringShowsNeitherTheTokenNorAnAddress() {
        val shown = servers(resourcesJson(token)).single().toString()

        assertFalse(token in shown)
        assertFalse("example" in shown)
    }
}
