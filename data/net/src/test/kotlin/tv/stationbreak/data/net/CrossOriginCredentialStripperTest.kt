// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CrossOriginCredentialStripperTest {
    private val credentials =
        listOf("Authorization", "X-Emby-Token", "X-Emby-Authorization", "X-MediaBrowser-Token", "X-Plex-Token")

    private val start = MockWebServer().apply { start() }
    private val otherPort = MockWebServer().apply { start() }

    private val client =
        OkHttpClient
            .Builder()
            .addNetworkInterceptor(CrossOriginCredentialStripper)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

    @AfterTest
    fun tearDown() {
        start.close()
        otherPort.close()
    }

    /** Sends a request carrying every credential header to [start], which redirects to [location]; [landed] answers. */
    private fun redirectedTo(
        location: String,
        landed: MockWebServer,
    ): RecordedRequest {
        start.enqueue(
            MockResponse
                .Builder()
                .code(302)
                .addHeader("Location", location)
                .build(),
        )
        landed.enqueue(MockResponse.Builder().code(200).build())
        val request = Request.Builder().url("http://127.0.0.1:${start.port}/start")
        credentials.forEach { request.header(it, "fake-$it") }

        client.newCall(request.build()).execute().close()

        val atStart = start.takeRequest(5, TimeUnit.SECONDS)!!
        credentials.forEach { assertNotNull(atStart.headers[it], "$it at the first hop") }
        return landed.takeRequest(5, TimeUnit.SECONDS)!!
    }

    @Test
    fun aSameOriginHopKeepsTheCredentialHeaders() {
        val landed = redirectedTo("http://127.0.0.1:${start.port}/landing", start)

        assertEquals("/landing", landed.url.encodedPath)
        credentials.forEach { assertNotNull(landed.headers[it], it) }
    }

    @Test
    fun anotherHostDropsEveryCredentialHeader() {
        // 127.0.0.1 and localhost are different hosts to OkHttp.
        assertNoCredentials(redirectedTo("http://localhost:${start.port}/landing", start))
    }

    @Test
    fun anotherPortDropsEveryCredentialHeader() {
        assertNoCredentials(redirectedTo("http://127.0.0.1:${otherPort.port}/landing", otherPort))
    }

    @Test
    fun anotherSchemeDropsEveryCredentialHeader() {
        // No TLS needed: the application interceptor rewrites https to http (same host and port), so the network hop
        // reaches the plain server while chain.call().request() still says https. Only the scheme differs.
        val schemeOnly =
            OkHttpClient
                .Builder()
                .addInterceptor { chain ->
                    val http =
                        chain
                            .request()
                            .url
                            .newBuilder()
                            .scheme("http")
                            .build()
                    chain.proceed(
                        chain
                            .request()
                            .newBuilder()
                            .url(http)
                            .build(),
                    )
                }.addNetworkInterceptor(CrossOriginCredentialStripper)
                .build()
        start.enqueue(MockResponse.Builder().code(200).build())
        val request = Request.Builder().url("https://127.0.0.1:${start.port}/landing")
        credentials.forEach { request.header(it, "fake-$it") }

        schemeOnly.newCall(request.build()).execute().close()

        assertNoCredentials(start.takeRequest(5, TimeUnit.SECONDS)!!)
    }

    private fun assertNoCredentials(landed: RecordedRequest) {
        assertEquals("/landing", landed.url.encodedPath)
        credentials.forEach { assertNull(landed.headers[it], it) }
    }
}
