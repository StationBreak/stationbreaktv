// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic.architecture

import org.w3c.dom.Element
import java.io.File

/**
 * #138: the Lint DSL's `fatal += "Security"` does not raise a category, so `config/lint/lint.xml` lists every Security
 * issue as fatal. A Security issue that a later Lint adds and the file lacks would stay at its default severity.
 */
object LintSecurityRules {
    private const val LINT_MAJOR_OFFSET = 23

    /**
     * The `com.android.tools.lint:lint-checks` version of the Lint that ships with AGP [agp]: the AGP major plus 23,
     * the rest unchanged (AGP 9.5.1 is Lint 32.5.1). If a new AGP breaks that offset, `checkLintSecurity` fails
     * naming the version it tried; change the offset here.
     */
    fun lintChecksVersion(agp: String): String {
        val parts = agp.split('.')
        require(parts.size == 3 && parts[0].toIntOrNull() != null) { "AGP version is not major.minor.patch: $agp" }
        return "${parts[0].toInt() + LINT_MAJOR_OFFSET}.${parts[1]}.${parts[2]}"
    }

    /**
     * The sorted IDs in [securityIds] that [lintXml] does not set to `severity="fatal"`. An ID in the file that is
     * not a Security issue (stale, or a deliberate extra) is ignored: it does no harm and is not what this guards.
     * An ID listed more than once counts as fatal only when every entry is fatal: which entry Lint applies depends on
     * their order, so a second, lower one could win.
     */
    fun missingFatal(
        securityIds: Set<String>,
        lintXml: File,
    ): List<String> {
        val issues =
            ManifestRules
                .parser()
                .newDocumentBuilder()
                .parse(lintXml)
                .getElementsByTagName("issue")
        val fatal =
            (0 until issues.length)
                .map { issues.item(it) as Element }
                .groupBy({ it.getAttribute("id") }, { it.getAttribute("severity") })
                .filterValues { severities -> severities.all { it == "fatal" } }
                .keys
        return (securityIds - fatal).sorted()
    }
}
