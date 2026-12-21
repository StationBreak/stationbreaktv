// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * #822 and #1578: the password's JSON escaper is written once, in `:data:net` (`PasswordBody`). An adapter module under
 * `data/` that writes its own (a `\u` escape written out by hand) fails here; it calls `PasswordBody.encode`.
 */
class PasswordBodyOnceTest {
    private val mainSourceSet = Regex("/src/[A-Za-z]*[Mm]ain/")

    // A hand-written `\uXXXX` escape: the quoted text `"\\u"`.
    private val handWrittenEscape = "\"\\\\u\""

    @Test
    fun noAdapterModuleWritesItsOwnJsonEscape() {
        val root =
            generateSequence(File("").absoluteFile) { it.parentFile }
                .first { File(it, "settings.gradle.kts").exists() }
        val offenders =
            File(root, "data")
                .walkTopDown()
                .onEnter { it.name !in setOf("build", ".git", ".gradle") }
                .filter { it.isFile && it.extension == "kt" }
                .map { it.relativeTo(root).path.replace('\\', '/') }
                .filter { mainSourceSet.containsMatchIn("/$it") && !it.startsWith("data/net/") }
                .filter {
                    handWrittenEscape in File(root, it).readText() ||
                        "object .*PasswordBody".toRegex().containsMatchIn(File(root, it).readText())
                }.toSortedSet()
        assertEquals(emptySet(), offenders, "an adapter writes its own password escaper; call PasswordBody.encode")
    }
}
