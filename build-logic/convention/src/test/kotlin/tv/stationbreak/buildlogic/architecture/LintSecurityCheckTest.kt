// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic.architecture

import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LintSecurityCheckTest {
    @TempDir
    lateinit var projectDir: File

    // The view is lenient, so a lint-checks that did not resolve leaves the classpath without it: here, empty.
    @Test
    fun `a lint-checks that did not resolve fails naming the version and where to fix it`() {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        val task =
            project.tasks.register("checkLintSecurity", LintSecurityCheck::class.java) {
                lintChecksVersion.set("99.0.0")
                lintConfig.set(File(projectDir, "lint.xml").apply { writeText("<lint />") })
                report.set(File(projectDir, "missing.txt"))
            }

        val failure = assertFailsWith<GradleException> { task.get().check() }

        val message = failure.message.orEmpty()
        assertTrue("lint-checks:99.0.0" in message, message)
        assertTrue("LintSecurityRules.lintChecksVersion" in message, message)
    }
}
