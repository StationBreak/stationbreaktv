// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #1704: Plex ships in the release builds, on by default. If the default flips back or the `releaseImplementation` of
 * `:data:plex` is dropped, a release would register no Plex and nothing else would fail: the registration skips Plex
 * when no adapter is bound. (Build with `-Pstationbreak.plex=false` and this fails on purpose.)
 */
class PlexReleaseGuardTest {
    @Test
    fun theFlagIsOnInARelease() {
        assertTrue("PLEX_ENABLED is off in a release build", BuildConfig.PLEX_ENABLED)
    }

    @Test
    fun thePlexFactoryIsCompiledIntoTheRelease() {
        // Looked up by name: the factory is in src/plexAdapters, which only builds that have :data:plex compile.
        Class.forName("tv.stationbreak.app.di.PlexServerFactory")
    }
}
