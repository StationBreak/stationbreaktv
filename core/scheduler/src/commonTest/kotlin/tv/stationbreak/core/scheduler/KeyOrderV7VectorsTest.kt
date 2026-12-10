// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.scheduler.vectors.KeyOrderV7VectorFile

/** Version 7, the fair walk of ADR-0035: `docs/rules-format/vectors/key-order-v7.json`. */
class KeyOrderV7VectorsTest : KeyOrderPassVectorsTest() {
    override val text = KeyOrderV7VectorFile.text
    override val policy = CuratedPolicy.PassesFair
}
