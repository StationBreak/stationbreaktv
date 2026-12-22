// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * #1504: Plex is not in the builds that ship. If the flag came on in a release, or `:data:plex` reached its
 * classpath, a release would carry the unfinished adapter and nothing but the dex scan after `assemble` would fail.
 */
class PlexReleaseGuardTest {
    @Test
    fun theFlagIsOffInARelease() {
        assertFalse("PLEX_ENABLED is on in a release build", BuildConfig.PLEX_ENABLED)
    }

    @Test
    fun thePlexFactoryIsNotCompiledIntoTheRelease() {
        // Looked up by name: the factory is in src/plexAdapters, which only debug and benchmark compile.
        assertThrows(ClassNotFoundException::class.java) { Class.forName("tv.stationbreak.app.di.PlexServerFactory") }
    }
}
