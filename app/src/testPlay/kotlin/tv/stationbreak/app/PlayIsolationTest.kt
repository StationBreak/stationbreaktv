// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

/** The Play build carries no other store's code and no Play Services or Billing yet (#1457; Billing is #1458). */
class PlayIsolationTest {
    @Test
    fun thePlayBuildCarriesNoAmazonStoreCode() {
        assertThrows(ClassNotFoundException::class.java) { Class.forName("tv.stationbreak.app.di.AmazonStore") }
    }

    // Reads what each jar holds, not its path (see ProGithubUnlockTest). The playRelease unit test is given
    // playReleaseRuntimeClasspath, what ships (app/build.gradle.kts); other play variants scan their own classpath.
    @Test
    fun thePlayRuntimeClasspathHoldsNoAmazonPlayServicesOrBillingClasses() {
        val shipped = System.getProperty("stationbreak.shippedClasspath")
        val entries = (shipped ?: System.getProperty("java.class.path")).split(File.pathSeparator).map(::File)
        assertTrue("the scan reads jar contents", entries.any { it.holds("kotlin/") })
        for (prefix in listOf("com/amazon/device/", "com/android/billingclient/", "com/google/android/gms/")) {
            val found = entries.filter { it.holds(prefix) }.map { it.name }
            assertEquals("$prefix classes on the play classpath", emptyList<String>(), found)
        }
    }

    private fun File.holds(prefix: String): Boolean =
        when {
            isDirectory -> File(this, prefix).exists()
            isFile && name.endsWith(".jar") -> jarHolds(prefix)
            else -> false
        }

    private fun File.jarHolds(prefix: String): Boolean =
        ZipFile(this).use { zip -> zip.entries().asSequence().any { it.name.startsWith(prefix) } }
}
