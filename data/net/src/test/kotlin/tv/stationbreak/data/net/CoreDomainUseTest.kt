// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** data:net may use only these names from core:domain (MODULES.md): a new one is a decision, not a drive-by import. */
class CoreDomainUseTest {
    private val allowed =
        setOf(
            "tv.stationbreak.core.domain.CleartextGate",
            "tv.stationbreak.core.domain.MediaServerError",
            "tv.stationbreak.core.domain.ResolvedServer",
            "tv.stationbreak.core.domain.ServerResult",
            "tv.stationbreak.core.domain.flatMap",
            "tv.stationbreak.core.domain.logName",
        )

    @Test
    fun mainCodeImportsOnlyTheAllowedNamesFromCoreDomain() {
        val used =
            File("src/main")
                .walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .flatMap { file -> file.readLines().map { it.trim() } }
                .filter { it.startsWith("import tv.stationbreak.core.domain.") }
                .map { it.removePrefix("import ").substringBefore(" as ") }
                .toSet()
        assertEquals(emptySet(), used - allowed, "an import from core:domain outside the allowed set")
    }
}
