// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import kotlin.test.Test

/** The cases of `docs/rules-format/vectors/kid-hold-16.json` (#1391), from [KidHold16VectorFile]. */
class KidHold16VectorTest {
    @Test
    fun theBareAdultOnlyAndExplicitSpellingVectorCasesHold() {
        KidHold6VectorCheck.run(KidHold16VectorFile.json, minRows = MIN_ROWS, explicitIsAdult = false)
    }

    private companion object {
        const val MIN_ROWS = 60
    }
}
