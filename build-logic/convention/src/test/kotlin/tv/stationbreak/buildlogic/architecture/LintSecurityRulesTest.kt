// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class LintSecurityRulesTest {
    private fun lintXml(vararg issues: String): File =
        File.createTempFile("lint", ".xml").apply {
            deleteOnExit()
            writeText("<lint>${issues.joinToString("") { it }}</lint>")
        }

    private fun fatal(id: String) = """<issue id="$id" severity="fatal" />"""

    @Test
    fun `a complete config has nothing missing`() {
        assertEquals(emptyList(), LintSecurityRules.missingFatal(setOf("A", "B"), lintXml(fatal("A"), fatal("B"))))
    }

    @Test
    fun `an issue the config lacks is named`() {
        assertEquals(listOf("B", "C"), LintSecurityRules.missingFatal(setOf("A", "B", "C"), lintXml(fatal("A"))))
    }

    @Test
    fun `an issue listed below fatal counts as missing`() {
        val xml = lintXml(fatal("A"), """<issue id="B" severity="warning" />""")
        assertEquals(listOf("B"), LintSecurityRules.missingFatal(setOf("A", "B"), xml))
    }

    @Test
    fun `a stale id in the config is ignored`() {
        assertEquals(emptyList(), LintSecurityRules.missingFatal(setOf("A"), lintXml(fatal("A"), fatal("Gone"))))
    }
}
