// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.lineup.repair.TodayRepairer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * #1842: the viewer's Pro, given to the service, reaches every place a day is built: the service, the schedule source
 * and the repairer each hold back the stored filler choices while it is off, and apply them when it is on.
 */
class FillerProWiringTest {
    private val library = CountingLibrary()
    private val choices = FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(2), 0L)
    private var pro = false
    private val service =
        LineupService(
            InMemoryLineupStore(),
            library,
            Clock.System,
            { 0 },
            {},
            LineupSeams(TestCatalog, fillersOn = { pro }),
        )

    // One source per service: the same pair is asked again after the flip.
    private val source = BuiltInScheduleSource(service, library) { null }
    private val repairer = TodayRepairer(service, source, library) { null }

    private fun applied(): List<FillerChoices> =
        listOf(
            service.days.fillersApplied(choices),
            source.days.fillersApplied(choices),
            repairer.days.fillersApplied(choices),
        )

    @Test
    fun whileProIsOff_noBuildPathAppliesTheStoredChoices() {
        applied().forEach { assertEquals(FillerChoices.NONE, it) }
    }

    @Test
    fun withPro_everyBuildPathAppliesThem_andAFlipReachesAllOfThem() {
        pro = true
        applied().forEach { assertEquals(choices, it) }

        pro = false
        applied().forEach { assertEquals(FillerChoices.NONE, it) }
    }
}
