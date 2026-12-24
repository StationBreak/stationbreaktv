// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.app.di.AmazonStore
import tv.stationbreak.app.di.StoreStartup
import tv.stationbreak.core.domain.store.ClosedStore
import java.io.File

/** What the app does for the store before any Activity exists (#1218). */
class StoreStartupTest {
    private val sdk = FakeAppstoreSdk()

    @Test
    fun startingTheAppstoreStoreRegistersTheSdkAtOnceOnTheCallingThread() {
        val store = AmazonStore(sdk, CoroutineScope(Job()))
        assertEquals("nothing registered until the app starts it", 0, sdk.registers)

        StoreStartup.bindNow(store)

        assertEquals(1, sdk.registers)
    }

    @Test
    fun startingItAgainDoesNotRegisterASecondTime() {
        val store = AmazonStore(sdk, CoroutineScope(Job()))
        StoreStartup.bindNow(store)
        StoreStartup.bindNow(store)
        assertEquals(1, sdk.registers)
    }

    @Test
    fun theClosedStoreHasNothingToRegister() {
        StoreStartup.bindNow(ClosedStore)
        assertEquals(0, sdk.registers)
    }

    // The ordering is Application.onCreate's: no Activity may resume before the listener is registered. There is no
    // Robolectric here to launch one, so the first statement after super.onCreate() is pinned in the source instead.
    @Test
    fun theAppStartsTheStoreFirstThingInOnCreate() {
        val source =
            listOf(
                "src/main/kotlin/tv/stationbreak/app/StationBreakApp.kt",
                "app/src/main/kotlin/tv/stationbreak/app/StationBreakApp.kt",
            ).map(::File)
                .first { it.isFile }
                .readText()
        val body =
            source.substringAfter("override fun onCreate() {").lines().map { it.trim() }.filter {
                it.isNotEmpty() &&
                    !it.startsWith("//")
            }
        assertEquals("super.onCreate()", body[0])
        assertEquals("StoreStartup.start(this)", body[1])
    }
}
