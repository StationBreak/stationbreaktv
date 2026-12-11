// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.ProbeTimeouts
import tv.stationbreak.data.net.trust.PinRegistry
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

internal const val LOOPBACK = "127.0.0.1"
internal const val SERVER_ID = "emby0123abcd"
internal const val TEST_DEVICE_ID = "device-0001"
internal val TEST_IDENTITY = ClientIdentity("StationBreak", "Living room TV", "0.0.1")

/** UNVERIFIED: the shape of Emby's public info is from the docs (ServerName, Version, Id); invented values. */
internal fun publicInfo(
    version: String = "4.9.3.0",
    id: String = SERVER_ID,
    extra: String = "",
): String = "{\"ServerName\":\"Home Emby\",\"Version\":\"$version\",\"Id\":\"$id\"$extra}"

/** A random, obviously fake secret for one test run, so a leak test can't pass by matching a constant. */
internal fun fake(kind: String): String = "fake-$kind-${UUID.randomUUID()}"

/** UNVERIFIED: the answer's shape (single User object, ServerId equal to the public Id) is from the docs. */
internal fun authResult(
    token: String,
    admin: Boolean = false,
    userId: String = "user1",
    serverId: String = SERVER_ID,
): String =
    "{\"User\":{\"Id\":\"$userId\",\"Name\":\"alice\",\"Policy\":{\"IsAdministrator\":$admin}}," +
        "\"AccessToken\":\"$token\",\"ServerId\":\"$serverId\"}"

internal val QUICK = EmbyTuning(ProbeTimeouts(connect = 2.seconds, read = 2.seconds, call = 5.seconds))

internal fun testAdapter(
    client: OkHttpClient = OkHttpClient(),
    tuning: EmbyTuning = QUICK,
    log: AdapterLog = AdapterLog.NONE,
): EmbyMediaServer =
    EmbyMediaServer(
        HttpClientSource { client },
        PinRegistry.NONE,
        TEST_IDENTITY,
        DeviceIdProvider { TEST_DEVICE_ID },
        log,
        tuning,
    )

internal fun testSession(
    address: ServerAddress,
    token: String = fake("token"),
    acknowledgement: CleartextAcknowledgement? = null,
    serverId: String = SERVER_ID,
): Session =
    Session(
        UserId("user1"),
        AccessToken(token),
        ServerInfo("Home Emby", ServerId(serverId), ServerVersion(4, 9, 3), ServerKind.Emby),
        address,
        acknowledgement,
        false,
    )

/** Records the scheme of each request and fails the ones [failing] says to, as a refused or broken connection. */
internal class SchemeLog(
    private val failing: (String) -> Throwable? = { null },
) : Interceptor {
    val schemes = CopyOnWriteArrayList<String>()

    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val scheme = chain.request().url.scheme
        schemes += scheme
        failing(scheme)?.let { throw it }
        return chain.proceed(chain.request())
    }
}

/**
 * Keeps the [RequestBody] of every request that has one, as the client was handed it (the password body is wrapped
 * without a copy), so a test can read it after the call to see whether the buffer was wiped. With a [gate], a request
 * with a body waits there (up to 10 s) after [seen] is counted down, so a test can cancel the call in flight.
 */
internal class BodyKeeper(
    private val gate: CountDownLatch? = null,
) : Interceptor {
    val bodies = CopyOnWriteArrayList<RequestBody>()
    val seen = CountDownLatch(1)

    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val request = chain.request()
        request.body?.let {
            bodies += it
            seen.countDown()
            gate?.await(10, TimeUnit.SECONDS)
        }
        return chain.proceed(request)
    }
}

/** A [MockWebServer] that answers by method and path (the end of the path) and keeps the request log. */
internal class FakeEmby : AutoCloseable {
    val server = MockWebServer()
    val log = CopyOnWriteArrayList<RecordedRequest>()
    private val routes = ConcurrentHashMap<String, (RecordedRequest) -> MockResponse>()

    init {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    log += request
                    val route =
                        routes.entries
                            .filter { (key, _) -> key.substringBefore(' ') == request.method }
                            .firstOrNull { (key, _) -> request.url.encodedPath == key.substringAfter(' ') }
                            ?.value
                    return route?.invoke(request) ?: MockResponse.Builder().code(404).build()
                }
            }
        server.start()
        on("GET", "/emby/System/Info/Public") { json(publicInfo()) }
    }

    /** Plain http to the loopback: private, so it needs no acknowledgement. */
    val address: ServerAddress get() = ServerAddress(Scheme.Http, LOOPBACK, server.port)

    /** The same place reached by fallback, so cleartext to it needs an acknowledgement. */
    val fallbackAddress: ServerAddress get() = address.copy(viaFallback = true)

    fun on(
        method: String,
        path: String,
        handler: (RecordedRequest) -> MockResponse,
    ) {
        routes["$method $path"] = handler
    }

    fun requests(path: String): List<RecordedRequest> = log.filter { it.url.encodedPath == path }

    fun json(
        body: String,
        code: Int = 200,
    ): MockResponse =
        MockResponse
            .Builder()
            .code(code)
            .addHeader("Content-Type", "application/json")
            .body(body)
            .build()

    fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

    fun redirect(location: String): MockResponse =
        MockResponse
            .Builder()
            .code(302)
            .addHeader("Location", location)
            .build()

    override fun close() = server.close()
}
