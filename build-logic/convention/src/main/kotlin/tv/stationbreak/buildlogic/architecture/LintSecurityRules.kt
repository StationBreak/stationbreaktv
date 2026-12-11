// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic.architecture

import org.w3c.dom.Element
import java.io.File

/**
 * #138: the Lint DSL's `fatal += "Security"` does not raise a category, so `config/lint/lint.xml` lists every Security
 * issue as fatal. A Security issue that a later Lint adds and the file lacks would stay at its default severity.
 */
object LintSecurityRules {
    /**
     * The sorted IDs in [securityIds] that [lintXml] does not set to `severity="fatal"`. An ID in the file that is
     * not a Security issue (stale, or a deliberate extra) is ignored: it does no harm and is not what this guards.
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
                .filter { it.getAttribute("severity") == "fatal" }
                .map { it.getAttribute("id") }
                .toSet()
        return (securityIds - fatal).sorted()
    }
}
