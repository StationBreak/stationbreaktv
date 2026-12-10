// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.scheduler.vectors.KeyOrderV6VectorFile

/** Version 6, the walk of ADR-0034, frozen: `docs/rules-format/vectors/key-order-v6.json`. */
class KeyOrderV6VectorsTest : KeyOrderPassVectorsTest() {
    override val text = KeyOrderV6VectorFile.text
    override val policy = CuratedPolicy.Passes
}
