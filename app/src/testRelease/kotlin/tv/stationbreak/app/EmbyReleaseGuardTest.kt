// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #43: Emby ships in the release builds, on by default. If the default flips back or the `releaseImplementation` of
 * `:data:emby` is dropped, a release would register no Emby and nothing else would fail: the registration skips Emby
 * when no adapter is bound. (Build with `-Pstationbreak.emby=false` and this fails on purpose.)
 */
class EmbyReleaseGuardTest {
    @Test
    fun theFlagIsOnInARelease() {
        assertTrue("EMBY_ENABLED is off in a release build", BuildConfig.EMBY_ENABLED)
    }

    @Test
    fun theEmbyFactoryIsCompiledIntoTheRelease() {
        // Looked up by name: the factory is in src/embyAdapters, which only builds that have :data:emby compile.
        Class.forName("tv.stationbreak.app.di.EmbyServerFactory")
    }
}
