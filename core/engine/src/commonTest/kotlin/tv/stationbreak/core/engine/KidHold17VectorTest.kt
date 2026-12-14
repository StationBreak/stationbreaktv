// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import kotlin.test.Test

/** The cases of `docs/rules-format/vectors/kid-hold-17.json` (#1440), from [KidHold17VectorFile]. */
class KidHold17VectorTest {
    @Test
    fun theChildrensRatingEvidenceVectorCasesHold() {
        KidHold6VectorCheck.run(KidHold17VectorFile.json, minRows = MIN_ROWS, explicitIsAdult = false)
    }

    private companion object {
        const val MIN_ROWS = 20
    }
}
