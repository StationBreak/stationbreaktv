// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.buffer
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.ProbeTimeouts
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The data layer is main-safe: a caller on a UI thread never reads a socket. A server that sends the headers, then
 * the body a byte at a time, makes the body read block for seconds; an interceptor records the thread of every socket
 * read, and none may be the thread the caller runs on (standing in for Android's main thread). On the old code the call
 * resumed on the caller's thread after the headers and read the body there (`NetworkOnMainThreadException` on Android).
 */
class MainSafeNetworkTest {
    private val server = MockWebServer().apply { start() }
    private val callerThread = Executors.newSingleThreadExecutor { Thread(it, CALLER) }
    private val caller = callerThread.asCoroutineDispatcher()

    @AfterTest
    fun tearDown() {
        callerThread.shutdownNow()
        server.close()
    }

    private fun slowBody() {
        server.enqueue(
            MockResponse
                .Builder()
                .code(200)
                .body(INFO)
                .bodyDelay(1500, TimeUnit.MILLISECONDS)
                .build(),
        )
    }

    @Test
    fun theProbeReadsABodyThatArrivesAfterTheHeadersOffTheCallersThread() {
        slowBody()
        val probe = ServerProbe(OkHttpClient(), testInterceptors = listOf(observer))
        assertNeverBlockedOnTheNetwork { probe.probe(ServerAddress(Scheme.Http, "127.0.0.1", server.port)) }
    }

    @Test
    fun theTransportReadsABodyThatArrivesAfterTheHeadersOffTheCallersThread() {
        slowBody()
        val header = AuthHeaderInterceptor(AuthHeaderBuilder(ClientIdentity("StationBreak", "Test", "0")))
        val clients = ClientFactory(OkHttpClient(), header, ProbeTimeouts(), listOf(observer))
        val transport = Transport(clients, DeviceIdProvider { "device" })
        assertNeverBlockedOnTheNetwork {
            transport.send(ServerAddress(Scheme.Http, "127.0.0.1", server.port), Endpoint.get("System/Info/Public"))
        }
    }

    /** Records the thread of every read of the response body's socket source, and the thread the call runs on. */
    private val readThreads = ConcurrentLinkedQueue<String>()
    private val observer =
        Interceptor { chain ->
            readThreads.add("intercept:${Thread.currentThread().name}")
            val response = chain.proceed(chain.request())
            val body = checkNotNull(response.body)
            val watched =
                object : ForwardingSource(body.source()) {
                    override fun read(
                        sink: Buffer,
                        byteCount: Long,
                    ): Long {
                        readThreads.add("read:${Thread.currentThread().name}")
                        return super.read(sink, byteCount)
                    }
                }.buffer()
            response
                .newBuilder()
                .body(watched.asResponseBody(body.contentType(), body.contentLength()))
                .build()
        }

    private fun assertNeverBlockedOnTheNetwork(call: suspend () -> Any) =
        runBlocking {
            CoroutineScope(caller).async { call() }.await()
            val seen = readThreads.toList()
            assertTrue(seen.any { it.startsWith("read:") }, "no socket read observed, nothing checked: $seen")
            // The coroutine debug agent appends " @coroutine#n" to the name of a thread that is running a coroutine.
            val onCaller = seen.filter { it.substringAfter(':').startsWith(CALLER) }
            assertTrue(onCaller.isEmpty(), "the caller's thread did network work: $onCaller of $seen")
            assertEquals(1, server.requestCount, "requests seen by the server; observed: $seen")
        }

    private companion object {
        const val INFO =
            "{\"ServerName\":\"x\",\"Id\":\"y\",\"Version\":\"12.2.1\"," +
                "\"ProductName\":\"Jellyfin Server\",\"StartupWizardCompleted\":true}"

        const val CALLER = "fake-main"
    }
}
