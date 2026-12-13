// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.audit

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A title's home in the audit is the curation's, also when the share rule (#1153) or the young-band home (#1302) puts
 * it on a channel that is not its best fit. The audit used to stop on such a title; on the household fixture it did.
 */
class TitleRowsHomeTest {
    @Test
    fun theHomeIsTheCurationsEvenWhenItIsNotTheBestFit() {
        val input = GateMain.inputOf(GateTestSupport.fixtures, GateTestSupport.case("household-anonymized"))
        val rows = LineupAudit.run(input).titles
        val notBest =
            rows.filter { row ->
                val home = row.home ?: return@filter false
                val runnerUp = row.runnerUp ?: return@filter false
                runnerUp.terms.total > home.terms.total
            }
        assertTrue(notBest.isNotEmpty(), "The fixture has a title homed off its best fit")
        assertTrue(notBest.none { it.home?.channel == it.runnerUp?.channel }, "The runner-up is another channel")
    }
}
