// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.ProbeTimeouts
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * #1259: OkHttp strips only `Authorization` when a redirect leaves the host, and Emby's token travels in
 * `X-Emby-Token`. The credentialed client follows no redirect, but a client derived from it that does (test code only,
 * as in data:jellyfin's `TwoHostRedirectTest`) must still not hand any credential header to the second host.
 */
class EmbyTwoHostRedirectTest {
    private val first = MockWebServer().apply { start() }
    private val second = MockWebServer().apply { start() }

    @AfterTest
    fun tearDown() {
        first.close()
        second.close()
    }

    @Test
    fun aRedirectFollowingClientDerivedFromTheCredentialedOneNeverSendsAnyCredentialToTheSecondHost() {
        second.enqueue(
            MockResponse
                .Builder()
                .code(200)
                .body("{}")
                .build(),
        )
        first.enqueue(
            MockResponse
                .Builder()
                .code(302)
                // 127.0.0.1 and localhost are different hosts to OkHttp.
                .addHeader("Location", "http://localhost:${second.port}/landing")
                .build(),
        )
        val factory =
            ClientFactory(OkHttpClient(), EmbyAuthInterceptor(EmbyAuthHeaders(TEST_IDENTITY)), ProbeTimeouts())
        val request =
            Request
                .Builder()
                .url(first.url("/start"))
                .tag(EmbyAuthTag::class.java, EmbyAuthTag(TEST_DEVICE_ID, AccessToken(fake("token"))))
                .build()

        factory.credentialed
            .newBuilder()
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
            .newCall(request)
            .execute()
            .close()

        val atFirst = first.takeRequest(5, TimeUnit.SECONDS)!!
        assertNotNull(atFirst.headers["X-Emby-Token"])
        val atSecond = second.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("/landing", atSecond.url.encodedPath)
        CREDENTIAL_HEADERS.forEach { assertNull(atSecond.headers[it], it) }
    }

    private companion object {
        val CREDENTIAL_HEADERS = listOf("Authorization", "X-Emby-Token", "X-Emby-Authorization", "X-MediaBrowser-Token")
    }
}
