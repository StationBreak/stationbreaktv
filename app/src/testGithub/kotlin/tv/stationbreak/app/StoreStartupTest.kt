// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.app.di.StoreStartup
import java.io.File

/** The GitHub flavor has no store to start (#1218), and the app still calls the hook first thing. */
class StoreStartupTest {
    @Test
    fun theHookIsTheFlavorsAndDoesNothing() {
        // It takes the Application and returns Unit: calling it needs no Android, and nothing is built.
        val start = StoreStartup::class.java.declaredMethods.single { it.name == "start" }
        assertEquals(Void.TYPE, start.returnType)
        assertEquals(1, start.parameterCount)
    }

    @Test
    fun theAppStillCallsItFirstThingInOnCreate() {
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
        assertEquals("StoreStartup.start(this)", body[1])
    }
}
