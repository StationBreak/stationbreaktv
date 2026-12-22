// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.domain.SecretStoreResult
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.ProbeTimeouts
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.seconds

internal const val TEST_CLIENT_ID = "client-0001"
internal val TEST_IDENTITY = ClientIdentity("StationBreak", "Living room TV", "0.0.1")

/** A random, obviously fake secret for one test run, so a leak test can't pass by matching a constant. */
internal fun fake(kind: String): String = "fake-$kind-${UUID.randomUUID()}"

// Doc-derived (developer.plex.tv; invented values apart from the documented sample's shape).
internal const val DOC_PIN_ID = 564964751L
internal const val DOC_PIN = """{"id": 564964751, "code": "8lzjqnq8lye02n52jq3fqxf8e"}"""

/** A [MockWebServer] that answers every request with [reply] and keeps the request log. No real network. */
internal class FakePlexTv(
    var reply: () -> MockResponse = {
        MockResponse
            .Builder()
            .code(200)
            .body(DOC_PIN)
            .build()
    },
) : AutoCloseable {
    private val server = MockWebServer()
    val log = CopyOnWriteArrayList<RecordedRequest>()
    val address: ServerAddress get() = ServerAddress(Scheme.Http, "127.0.0.1", server.port)

    init {
        server.dispatcher =
            object : mockwebserver3.Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    log += request
                    return reply()
                }
            }
        server.start()
    }

    fun transport(vararg interceptors: Interceptor) =
        PlexTransport(
            ClientFactory(
                OkHttpClient(),
                PlexAuthInterceptor(TEST_IDENTITY),
                ProbeTimeouts(2.seconds, 2.seconds, 5.seconds),
                interceptors.toList(),
            ),
            DeviceIdProvider { TEST_CLIENT_ID },
            address,
        )

    override fun close() = server.close()
}

internal fun status(code: Int): MockResponse = MockResponse.Builder().code(code).build()

internal fun json(body: String): MockResponse =
    MockResponse
        .Builder()
        .code(200)
        .body(body)
        .build()

/** An in-memory [SecretStore]; [failing] makes every call a store fault. */
internal class MemorySecrets : SecretStore {
    val values = mutableMapOf<String, String>()
    var failing = false

    override suspend fun save(
        key: String,
        value: String,
    ) = if (failing) SecretStoreResult.Failure else SecretStoreResult.Success(values.put(key, value).let { })

    override suspend fun load(key: String): SecretStoreResult<String?> {
        if (failing) return SecretStoreResult.Failure
        return SecretStoreResult.Success(values[key])
    }

    override suspend fun clear(key: String) =
        if (failing) SecretStoreResult.Failure else SecretStoreResult.Success(values.remove(key).let { })
}

/** The server-call layer of a test that must make none: any send or probe is a failure of the test. */
internal fun noServerCalls() =
    PlexAuthorizedCall(
        { error("no server call expected") },
        AddressProbe { error("no probe expected") },
        AdapterLog.NONE,
        PlexSessionRefresher { null },
    )
