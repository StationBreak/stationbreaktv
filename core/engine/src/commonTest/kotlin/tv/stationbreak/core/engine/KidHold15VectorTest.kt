// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import kotlin.test.Test

/** The cases of `docs/rules-format/vectors/kid-hold-15.json` (#1143), from [KidHold15VectorFile]. */
class KidHold15VectorTest {
    @Test
    fun theExplicitLabelVectorCasesHold() {
        KidHold6VectorCheck.run(KidHold15VectorFile.json, minRows = MIN_ROWS, explicitIsAdult = false)
    }

    private companion object {
        const val MIN_ROWS = 40
    }
}
