// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic.architecture

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.net.URLClassLoader

/** Fails if Lint's own Security category has an issue that the lint config does not raise to fatal ([LintSecurityRules]). */
abstract class LintSecurityCheck : DefaultTask() {
    /** `lint-checks` of the Lint that matches the AGP in use, with its dependencies. */
    @get:Classpath
    abstract val lintClasspath: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val lintConfig: RegularFileProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val missing = LintSecurityRules.missingFatal(securityIds(), lintConfig.get().asFile)
        report.writeReportOrFail(
            missing,
            "Lint has Security issues that the lint config does not raise to fatal (#138). Add each as " +
                "<issue id=\"...\" severity=\"fatal\" /> to config/lint/lint.xml. Missing:",
        )
    }

    // Reflection, so build-logic needs no compile dependency on Lint; the registry is the one Lint itself runs.
    private fun securityIds(): Set<String> =
        URLClassLoader(lintClasspath.files.map { it.toURI().toURL() }.toTypedArray(), ClassLoader.getPlatformClassLoader())
            .use { loader ->
                // The registry reads the client name while loading its issues; any name will do.
                loader
                    .loadClass("com.android.tools.lint.client.api.LintClient")
                    .getMethod("setClientName", String::class.java)
                    .invoke(null, "stationbreak-check")
                val registry = loader.loadClass("com.android.tools.lint.checks.BuiltinIssueRegistry").getDeclaredConstructor().newInstance()
                val issues = registry.javaClass.getMethod("getIssues").invoke(registry) as List<*>
                issues
                    .filterNotNull()
                    .filter { issue ->
                        val category = issue.javaClass.getMethod("getCategory").invoke(issue)
                        category.javaClass.getMethod("getName").invoke(category) == "Security"
                    }.map { issue -> issue.javaClass.getMethod("getId").invoke(issue) as String }
                    .toSet()
                    .also { check(it.isNotEmpty()) { "Lint reported no Security issues; the lookup is broken." } }
            }
}
