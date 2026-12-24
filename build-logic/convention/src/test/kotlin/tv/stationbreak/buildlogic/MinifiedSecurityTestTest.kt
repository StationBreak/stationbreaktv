// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MinifiedSecurityTestTest {
    @Test
    fun onlyTrueTurnsTheRunOn() = assertTrue(minifiedSecurityRequested("true"))

    @Test
    fun falseLeavesTheBuildAsItIs() = assertFalse(minifiedSecurityRequested("false"))

    @Test
    fun anAbsentPropertyLeavesTheBuildAsItIs() = assertFalse(minifiedSecurityRequested(null))

    @Test
    fun anythingElseLeavesTheBuildAsItIs() {
        assertFalse(minifiedSecurityRequested(""))
        assertFalse(minifiedSecurityRequested("yes"))
        assertFalse(minifiedSecurityRequested("1"))
    }

    @Test
    fun theSecurityRunsVersionNameSaysSo() = assertEquals("1.2.3-sectest", securityRunVersionName("1.2.3"))

    @Test
    fun aMissingVersionNameFailsTheBuild() {
        assertFailsWith<IllegalStateException> { securityRunVersionName(null) }
    }

    @Test
    fun everyTaskThatUsesTheTestApkRunsTheOverlapCheck() {
        val uses =
            listOf(
                "assembleGithubBenchmark",
                "connectedGithubBenchmarkAndroidTest",
                "installGithubBenchmark",
                "deviceGithubBenchmarkAndroidTest",
                "tvApi25GithubBenchmarkAndroidTest",
                "tvGroupGithubBenchmarkAndroidTest",
                "connectedCheck",
                "allDevicesCheck",
            )
        assertEquals(uses, uses.filter(::usesSecurityTestApk))
        val others = listOf("compileGithubBenchmarkKotlin", "securityTestClassesJar", "tvApi25PlayBenchmarkAndroidTest")
        assertEquals(emptyList(), others.filter(::usesSecurityTestApk))
    }
}
