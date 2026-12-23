// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayBundleCheckTest {
    private val good = listOf("base/manifest/AndroidManifest.xml", "base/dex/classes.dex", "BundleConfig.pb")

    @Test
    fun `a bundle with the right levels and no native library passes`() {
        assertEquals(emptyList(), PlayBundleCheck.violations(good, 25, 34))
        assertEquals(emptyList(), PlayBundleCheck.violations(good, 25, 36))
    }

    @Test
    fun `a minSdk other than 25 fails`() {
        for (min in listOf(24, 26)) {
            assertTrue(PlayBundleCheck.violations(good, min, 34).single().contains("minSdk"), "$min")
        }
    }

    @Test
    fun `a targetSdk below 34 fails`() {
        assertTrue(PlayBundleCheck.violations(good, 25, 33).single().contains("targetSdk"))
    }

    @Test
    fun `a native library fails`() {
        val found = PlayBundleCheck.violations(good + "base/lib/arm64-v8a/libx.so", 25, 34)
        assertTrue(found.single().contains("libx.so"))
    }

    @Test
    fun `a zip with no base manifest fails, so a scan that read nothing cannot pass`() {
        assertTrue(PlayBundleCheck.violations(listOf("BundleConfig.pb"), 25, 34).single().contains("no base manifest"))
    }

    @Test
    fun `every problem is reported`() {
        assertEquals(4, PlayBundleCheck.violations(listOf("a.so"), 24, 30).size)
    }
}
