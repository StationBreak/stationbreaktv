// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * R4: the raw value of a token or Quick Connect secret is read in three places only: the header builder, the session
 * serialiser, and the Quick Connect request that has to send the secret. A new reader fails this test.
 */
class SecretAccessScanTest {
    // Repo-relative paths, so a same-named file in another module doesn't pass.
    private val allowed =
        setOf(
            "core/model/src/commonMain/kotlin/tv/stationbreak/core/model/Secrets.kt",
            "core/domain/src/main/kotlin/tv/stationbreak/core/domain/SessionRepository.kt",
            "data/emby/src/main/kotlin/tv/stationbreak/data/emby/EmbyAuth.kt",
            "data/plex/src/main/kotlin/tv/stationbreak/data/plex/PlexAuth.kt",
            "data/jellyfin/src/main/kotlin/tv/stationbreak/data/jellyfin/AuthHeaderBuilder.kt",
            "data/jellyfin/src/main/kotlin/tv/stationbreak/data/jellyfin/QuickConnectRequests.kt",
        )

    // Every source set except the test ones, so a new flavor or build type is scanned without being listed here.
    private val testSourceSet = Regex("/src/[A-Za-z]*[Tt]est[A-Za-z]*/")

    private fun isProductionSource(path: String) = "/src/" in path && !testSourceSet.containsMatchIn(path)

    // #209: a module-wide opt-in (`-opt-in=...SecretAccess` or `optIn.add(...)` in a build script, or a Kotlin
    // compiler property) would let every file read secrets without naming the opt-in, past the scan above.
    @Test
    fun noBuildScriptOrPropertyOptsAModuleIntoSecretAccess() {
        val root =
            generateSequence(File("").absoluteFile) { it.parentFile }
                .first { File(it, "settings.gradle.kts").exists() }
        val users =
            root
                .walkTopDown()
                .onEnter { it.name !in setOf("build", ".git", ".gradle", ".claude") }
                .filter { it.isFile && (it.extension in setOf("kts", "gradle") || it.name == "gradle.properties") }
                .filter { "SecretAccess" in it.readText() }
                .map { it.relativeTo(root).path.replace('\\', '/') }
                .toSortedSet()
        assertEquals(emptySet(), users, "a build script or property mentions SecretAccess")
    }

    @Test
    fun theOptInAppearsOnlyInTheAllowedProductionSourceFiles() {
        val root =
            generateSequence(File("").absoluteFile) { it.parentFile }
                .first { File(it, "settings.gradle.kts").exists() }
        val users =
            root
                .walkTopDown()
                // `.claude` holds agent worktrees: whole checkouts of other branches, not this tree's sources.
                .onEnter { it.name !in setOf("build", ".git", ".gradle", ".claude") }
                .filter { it.isFile && it.extension == "kt" }
                .filter { isProductionSource(it.path.replace('\\', '/')) }
                .filter { "SecretAccess" in it.readText() }
                .map { it.relativeTo(root).path.replace('\\', '/') }
                .toSortedSet()
        assertEquals(emptySet(), users - allowed, "SecretAccess used outside the allowed files")
    }

    @Test
    fun flavorAndBuildTypeSourcesAreScannedAndTestSourcesAreNot() {
        val scanned =
            "main commonMain jvmMain amazon github play embyAdapters plexAdapters benchmark nonRelease debug release"
        scanned.split(" ").forEach { assertTrue(isProductionSource("/app/src/$it/kotlin/A.kt"), it) }
        val skipped =
            "test androidTest androidTestDebug testAmazon testPlayRelease commonTest contractTest testFixtures"
        skipped.split(" ").forEach { assertFalse(isProductionSource("/app/src/$it/kotlin/A.kt"), it) }
    }
}
