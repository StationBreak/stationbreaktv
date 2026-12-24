// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

// Re-runs the independent generator of the studio fold 2 vectors and diffs its output against the committed files
// (issue 761). The `-` argument skips only the Unicode file check, so the test needs no download.
class StudioFold2GeneratorTest {
    private val names = listOf("studio-fold-2.json", "kid-hold-4.json", "pool-v4.json")

    @Test
    fun theGeneratorReproducesTheCommittedVectors() {
        val script = requireNotNull(System.getProperty("studioFold2.script")) { "studioFold2.script is not set" }
        val out = createTempDirectory("studio-fold-2").toFile()
        try {
            val log = runGenerator(script, out)
            for (name in names) {
                val generated = File(out, name)
                assertTrue(generated.isFile, "the generator did not write $name:\n$log")
                val committed = File(File(RulesFormatFiles.dir, "vectors"), name)
                assertTrue(committed.isFile, "missing $committed")
                firstDifference(committed.readBytes().decodeToString(), generated.readBytes().decodeToString())
                    ?.let { fail("$name differs from the generator's output: $it. Re-run $script to update it.") }
            }
        } finally {
            out.deleteRecursively()
        }
    }

    @Test
    fun theDiffNamesTheFirstDifferingLine() {
        assertNull(firstDifference("a\nb\n", "a\nb\n"))
        assertEquals("line 2: expected \"b\", got \"c\"", firstDifference("a\nb\n", "a\nc\n"))
        assertEquals("line 3: expected \"\", got \"c\"", firstDifference("a\nb\n", "a\nb\nc\n"))
        assertEquals("line 3: expected \"c\", got \"\"", firstDifference("a\nb\nc\n", "a\nb\n"))
    }

    private fun runGenerator(
        script: String,
        out: File,
    ): String {
        val process =
            try {
                ProcessBuilder("python3", "-I", script, "-", out.absolutePath).redirectErrorStream(true).start()
            } catch (e: IOException) {
                fail("python3 is required to run $script and could not be started: ${e.message}")
            }
        val log = StringBuilder()
        val reader = Thread { log.append(process.inputStream.readBytes().decodeToString()) }.apply { start() }
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            fail("the generator did not finish in 60 seconds")
        }
        reader.join(5_000)
        assertEquals(0, process.exitValue(), "the generator failed:\n$log")
        return log.toString()
    }

    /** The first line where [generated] differs from [committed], or null; never the whole text. */
    private fun firstDifference(
        committed: String,
        generated: String,
    ): String? {
        val a = committed.split("\n")
        val b = generated.split("\n")
        return (0 until maxOf(a.size, b.size))
            .firstOrNull { a.getOrNull(it) != b.getOrNull(it) }
            ?.let { "line ${it + 1}: expected \"${a.lineAt(it)}\", got \"${b.lineAt(it)}\"" }
    }

    private fun List<String>.lineAt(index: Int): String = getOrElse(index) { "" }.take(200)
}
