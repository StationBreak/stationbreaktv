// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

/** A lineup service takes one schedule source: its roll hook is a single slot (#650). */
class OneSourcePerServiceTest {
    private val library = CountingLibrary()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(RecordingStore(), library, clock, { 0 }, {}, TestCatalog)

    @Test
    fun aSecondSourceOnTheSameServiceIsRefused() {
        BuiltInScheduleSource(service, library) { selectionOf(LIBRARIES) }
        assertFailsWith<IllegalStateException> {
            BuiltInScheduleSource(service, library) { selectionOf(LIBRARIES) }
        }
    }
}
