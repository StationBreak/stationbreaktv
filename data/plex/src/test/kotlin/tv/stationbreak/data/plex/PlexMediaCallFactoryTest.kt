// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.ProbeTimeouts
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The player's media requests: the server token goes to the session's own server only (ADR-0036 s3). */
class PlexMediaCallFactoryTest {
    private val own = MockWebServer().apply { start() }
    private val foreign = MockWebServer().apply { start() }
    private val machine = ServerId("machine-1")
    private val token = fake("server")
    private val ownAddress = ServerAddress(Scheme.Http, own.hostName, own.port)

    private val calls =
        PlexAuthorizedCall(
            { error("no API call here") },
            AddressProbe { address ->
                ServerResult.Success(ResolvedServer(address, info(ServerKind.Plex)))
            },
            AdapterLog.NONE,
            { null },
        )

    private fun info(kind: ServerKind) = ServerInfo("Plex", machine, ServerVersion(0, 0, 0), kind)

    private val user = UserId("u")
    private val ack = CleartextAcknowledgement(ownAddress)

    private fun session(kind: ServerKind) = Session(user, AccessToken(token), info(kind), ownAddress, ack, false)

    private fun factory(session: Session?) =
        PlexMediaCallFactory(
            ClientFactory(OkHttpClient(), PlexAuthInterceptor(TEST_IDENTITY), ProbeTimeouts()),
            calls,
            DeviceIdProvider { TEST_CLIENT_ID },
        ) { session }

    @AfterTest
    fun close() {
        own.close()
        foreign.close()
    }

    private fun get(
        factory: PlexMediaCallFactory,
        url: okhttp3.HttpUrl,
    ) = factory.newCall(Request.Builder().url(url).build()).execute().close()

    private fun bound(session: Session) = calls.remember(session)

    @Test
    fun theTokenGoesInTheHeaderToTheSessionsOwnServer() {
        val session = session(ServerKind.Plex).also(::bound)
        own.enqueue(MockResponse.Builder().body("ok").build())
        get(factory(session), own.url("/library/parts/7/file.mkv"))
        val sent = own.takeRequest()
        assertEquals(token, sent.headers["X-Plex-Token"])
        assertEquals(TEST_CLIENT_ID, sent.headers["X-Plex-Client-Identifier"])
        assertNull(sent.url.queryParameter("X-Plex-Token"))
    }

    @Test
    fun theTokenIsWithheldFromAnotherHost() {
        val session = session(ServerKind.Plex).also(::bound)
        foreign.enqueue(MockResponse.Builder().body("ok").build())
        get(factory(session), foreign.url("/library/parts/7/file.mkv"))
        val sent = foreign.takeRequest()
        assertNull(sent.headers["X-Plex-Token"])
        assertNull(sent.headers["X-Plex-Client-Identifier"])
    }

    @Test
    fun aCallerSuppliedTokenIsDroppedForAForeignHostAndAQueryTokenEverywhere() {
        val session = session(ServerKind.Plex).also(::bound)
        foreign.enqueue(MockResponse.Builder().body("ok").build())
        val request =
            Request
                .Builder()
                .url(foreign.url("/x?X-Plex-Token=leak&a=1"))
                .header("X-Plex-Token", "leak")
                .header("Authorization", "leak")
                .build()
        factory(session).newCall(request).execute().close()
        val sent = foreign.takeRequest()
        assertNull(sent.headers["X-Plex-Token"])
        assertNull(sent.headers["Authorization"])
        assertEquals("/x?a=1", sent.target)
    }

    private fun assertNoToken(session: Session?) {
        own.enqueue(MockResponse.Builder().body("ok").build())
        get(factory(session), own.url("/seg.ts"))
        assertNull(own.takeRequest().headers["X-Plex-Token"], "$session")
    }

    @Test
    fun noSessionOrAnUnboundOneSendsNoToken() {
        assertNoToken(null)
        assertNoToken(session(ServerKind.Plex))
    }

    @Test
    fun aSessionOfAnotherKindSendsNoTokenEvenWhenBound() = assertNoToken(session(ServerKind.Jellyfin).also(::bound))

    @Test
    fun aPercentEncodedTokenNameIsStrippedOnTheOwnServerToo() {
        val session = session(ServerKind.Plex).also(::bound)
        own.enqueue(MockResponse.Builder().body("ok").build())
        get(factory(session), own.url("/seg.ts?X%2DPlex%2DToken=leak&a=1"))
        val sent = own.takeRequest()
        assertEquals("/seg.ts?a=1", sent.target)
        assertEquals(token, sent.headers["X-Plex-Token"])
    }

    @Test
    fun aCallerHeaderIsReplacedByTheSessionTokenOnTheOwnServer() {
        val session = session(ServerKind.Plex).also(::bound)
        own.enqueue(MockResponse.Builder().body("ok").build())
        val request =
            Request
                .Builder()
                .url(own.url("/seg.ts"))
                .header("X-Plex-Token", "leak")
                .header("Authorization", "leak")
                .build()
        factory(session).newCall(request).execute().close()
        val sent = own.takeRequest()
        assertEquals(listOf(token), sent.headers.values("X-Plex-Token"))
        assertNull(sent.headers["Authorization"])
    }

    @Test
    fun aPostOrAnEncodedSeparatorPathCarriesNoToken() {
        val session = session(ServerKind.Plex).also(::bound)
        own.enqueue(MockResponse.Builder().body("ok").build())
        own.enqueue(MockResponse.Builder().body("ok").build())
        val post =
            Request
                .Builder()
                .url(own.url("/seg.ts"))
                .post("x".toRequestBody())
                .build()
        factory(session).newCall(post).execute().close()
        assertNull(own.takeRequest().headers["X-Plex-Token"])
        get(factory(session), own.url("/a%2fb"))
        assertNull(own.takeRequest().headers["X-Plex-Token"])
    }

    @Test
    fun aRedirectToAnotherHostCarriesNoToken() {
        val session = session(ServerKind.Plex).also(::bound)
        foreign.enqueue(MockResponse.Builder().body("ok").build())
        val to = foreign.url("/elsewhere").toString()
        own.enqueue(
            MockResponse
                .Builder()
                .code(302)
                .addHeader("Location", to)
                .build(),
        )
        get(factory(session), own.url("/seg.ts"))
        assertEquals(token, own.takeRequest().headers["X-Plex-Token"])
        assertEquals(0, foreign.requestCount)
    }
}
