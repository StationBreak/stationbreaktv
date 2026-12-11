// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelAiring
import tv.stationbreak.core.domain.lineup.ChannelOnAir
import tv.stationbreak.core.domain.lineup.ScheduleBuild
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import kotlin.time.Instant

/** The debug-only device timing probe (spec 12): numbers only in its log line, once per process, never in release. */
class LineupTimingProbeTest {
    @Suppress("InjectDispatcher") // A test: Unconfined runs the probe where it is fired.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val lines = mutableListOf<String>()
    private var calls = 0
    private var counts: Pair<Int, Int>? = 3 to 1

    private val source =
        object : ScheduleSource {
            override suspend fun airings(at: Instant): List<ChannelAiring> {
                calls++
                return emptyList()
            }

            override suspend fun onAir(
                channel: ChannelId,
                at: Instant,
                next: Int,
            ): ChannelOnAir? = null

            override suspend fun standIns(
                channel: ChannelId,
                block: AiringBlock,
                exclude: Set<CanonicalId>,
            ): List<AiringBlock> = emptyList()

            override suspend fun schedule(
                from: Instant,
                until: Instant,
                build: ScheduleBuild,
            ): ScheduleWindow? = null
        }

    private val epoch = Instant.fromEpochMilliseconds(0)

    private fun probe() = LineupTimingProbe(scope, { source }, { epoch }, { counts }) { lines += it }

    @After
    fun stop() = scope.cancel()

    @Test
    fun logsTheTimeAndTheCountAsNumbersOnly() {
        val probe = probe()

        probe.onRefreshed()

        assertTrue(lines.first(), Regex("""AiringsTookMs=\d+ channels=0""").matches(lines.first()))
    }

    @Test
    fun logsTheAiringNowhereCountsAsNumbersOnly() {
        val probe = probe()

        probe.onRefreshed()

        assertEquals("AiringNowhere=3 grownUpDropped=1", lines.last())
        assertEquals(2, lines.size)
    }

    @Test
    fun logsNoCountWithNoAccount() {
        counts = null
        val probe = probe()

        probe.onRefreshed()

        assertEquals(1, lines.size)
    }

    @Test
    fun runsOnlyForTheFirstRefreshInTheProcess() {
        val probe = probe()

        probe.onRefreshed()
        probe.onRefreshed()

        assertEquals(1, calls)
        assertEquals(2, lines.size)
    }

    @Test
    fun releaseBuildsGetNoProbe() {
        assertNull(lineupTimingProbeFor(debug = false, scope, { source }, { counts }) { lines += it })
        assertNotNull(lineupTimingProbeFor(debug = true, scope, { source }, { counts }) { lines += it })
        assertEquals(0, calls)
        assertTrue(lines.isEmpty())
    }
}
