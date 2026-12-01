// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import tv.stationbreak.app.net.PinSyncingServerSettings
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerRouter
import tv.stationbreak.core.domain.ServerSettings
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.data.jellyfin.BaseHttpClient
import tv.stationbreak.data.jellyfin.HttpClientSource
import tv.stationbreak.data.net.trust.PinRegistry
import tv.stationbreak.data.net.trust.PinnedHttpClients
import javax.inject.Inject
import kotlin.time.Clock

/**
 * F0.3 task 3.13: the Hilt graph resolves the port to the router, the base `OkHttpClient` (qualified, so the
 * client with system trust can't be confused with F0.5's pinned one) and `Clock.System`, on the API 25 emulator. No
 * screen consumes them yet.
 */
@HiltAndroidTest
class MediaServerInjectionTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    // The selection's resume, as the app's start runs it, so nothing that waits on it waits for ever (spec 26).
    @get:Rule(order = 1)
    val selection = SelectionResumeRule()

    @Inject lateinit var mediaServer: MediaServer

    @Inject @BaseHttpClient
    lateinit var baseClient: HttpClientSource

    @Inject lateinit var pinRegistry: PinRegistry

    @Inject lateinit var serverSettings: ServerSettings

    @Inject lateinit var pinnedClients: PinnedHttpClients

    @Inject lateinit var clock: Clock

    @Before
    fun inject() = hilt.inject()

    @Test
    fun theGraphResolvesThePortToTheRouter() {
        assertTrue("MediaServer is ${mediaServer::class.java.name}", mediaServer is MediaServerRouter)
    }

    @Test
    fun theBaseClientIsThePinnedClientWithNoInterceptorsOfItsOwn() {
        // A binding that kept the client it first saw would still match here, so change the pins through the real
        // registry and ask again: the source must hand out the replacement.
        val before = baseClient.current()
        assertTrue(before === pinnedClients.current())
        val address = ServerAddress(Scheme.Https, "injection-test.invalid", 443)
        pinRegistry.pin(address, SpkiPin(ByteArray(SpkiPin.SIZE)))
        try {
            assertTrue(baseClient.current() === pinnedClients.current())
            assertTrue(baseClient.current() !== before)
        } finally {
            pinRegistry.unpin(address)
        }
        assertNotNull(baseClient.current().sslSocketFactory)
        assertEquals(emptyList<Any>(), baseClient.current().interceptors)
    }

    @Test
    fun thePinRegistryAndTheStoredPinAreTheSameClient() {
        assertTrue(pinRegistry === pinnedClients)
        assertTrue("ServerSettings is $serverSettings", serverSettings is PinSyncingServerSettings)
    }

    @Test
    fun theClockIsTheSystemClock() {
        assertTrue(clock === Clock.System)
    }
}
