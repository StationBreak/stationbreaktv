// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.HttpClientSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlexMediaClientTest {
    @Test
    fun theFactorySendsNoCredentialEvenWithASession() {
        val session =
            Session(
                UserId("u1"),
                AccessToken("tok"),
                ServerInfo("Home", ServerId("abc"), ServerVersion(4, 9, 0), ServerKind.Plex),
                ServerAddress(Scheme.Http, "localhost", 8096),
                null,
                false,
            )
        // A base client that would add a credential: the factory must drop it.
        val base =
            OkHttpClient
                .Builder()
                .addInterceptor {
                    it.proceed(
                        it
                            .request()
                            .newBuilder()
                            .header("X-Plex-Token", "leak")
                            .build(),
                    )
                }.build()
        MockWebServer().use { server ->
            server.enqueue(MockResponse.Builder().body("ok").build())
            server.start()
            val factory = PlexMediaClient(HttpClientSource { base }).mediaCallFactory { session }
            factory.newCall(Request.Builder().url(server.url("/seg.ts")).build()).execute().close()
            val sent = server.takeRequest()
            assertNull(sent.headers["X-Plex-Token"])
            assertNull(sent.headers["Authorization"])
            assertEquals("/seg.ts", sent.url.encodedPath)
        }
    }
}
