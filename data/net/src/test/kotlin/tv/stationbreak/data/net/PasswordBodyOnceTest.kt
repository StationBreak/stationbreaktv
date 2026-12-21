// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * #822 and #1578: the password's JSON escaper is written once, in `:data:net` (`PasswordBody`). An adapter module under
 * `data/` that writes its own fails here; it calls `PasswordBody.encode`. The scan looks for the marks of such an
 * escaper (a written-out `\u` escape, a code-to-hex conversion, the `"Pw"` body key, a `PasswordBody` object), so it
 * catches a copy, not every possible rewrite: a review still reads any new code that touches the password.
 */
class PasswordBodyOnceTest {
    private val mainSourceSet = Regex("/src/[A-Za-z]*[Mm]ain/")

    private val marks =
        listOf(
            Regex("""\\\\u"""),
            Regex("""\.code\.toString\("""),
            Regex("""\bPw\\*""""),
            Regex("""object\s+\w*PasswordBody"""),
        )

    private fun hasEscaper(text: String) = marks.any { it.containsMatchIn(text) }

    @Test
    fun theScanSeesTheMarksOfAnEscaper() {
        assertTrue(hasEscaper("for (u in \"\\\\u\" + x) {}"))
        assertTrue(hasEscaper("val h = c.code.toString(16)"))
        assertTrue(hasEscaper("val body = \"{\\\"Username\\\":1,\\\"Pw\\\":\\\"\""))
        assertTrue(hasEscaper("internal object EmbyPasswordBody {"))
        assertFalse(hasEscaper("val x = PasswordBody.encode(name, pw)"))
    }

    @Test
    fun noAdapterModuleWritesItsOwnPasswordEscaper() {
        val root =
            generateSequence(File("").absoluteFile) { it.parentFile }
                .first { File(it, "settings.gradle.kts").exists() }
        val sources =
            File(root, "data")
                .walkTopDown()
                .onEnter { it.name !in setOf("build", ".git", ".gradle") }
                .filter { it.isFile && it.extension == "kt" }
                .map { it.relativeTo(root).path.replace('\\', '/') }
                .filter { mainSourceSet.containsMatchIn("/$it") && !it.startsWith("data/net/") }
                .toList()
        assertTrue(sources.size > 20, "the scan walked too few adapter sources: ${sources.size}")
        val offenders = sources.filter { hasEscaper(File(root, it).readText()) }.toSortedSet()
        assertEquals(emptySet(), offenders, "an adapter writes its own password escaper; call PasswordBody.encode")
    }
}
