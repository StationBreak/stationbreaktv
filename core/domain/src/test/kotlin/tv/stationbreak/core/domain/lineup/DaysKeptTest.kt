// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.KidsLockedScheduleSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The guide reloads when days are kept (#1699): the built-in source says so, and both locks pass it on. */
class DaysKeptTest {
    private val library = CountingLibrary()
    private val store = RecordingStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)
    private val source = BuiltInScheduleSource(service, library) { selectionOf(LIBRARIES) }
    private val laughs = starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy")))

    init {
        runBlocking { library.delegate.useAccount(ACCOUNT) }
        library.seed(movie(100, "Comedy", rating = "R", runtimeMs = 30 * 60_000L))
        runBlocking { store.inner.save(ACCOUNT, LineupCodec.encode(lineupOf(laughs))) }
    }

    private val sixHours = 6.hours

    // How many times [of] says days were kept while [build] runs. A collector is resumed on this loop after the emit,
    // not inside it, so cancelling it right after the build can beat it to the value (it did, on a slow CI runner):
    // the loop is given real time to run it first. A missed emission still shows, as a count that stays short.
    private suspend fun told(
        of: ScheduleSource,
        build: suspend () -> Unit,
    ): Int {
        var count = 0
        coroutineScope {
            val job = launch(start = CoroutineStart.UNDISPATCHED) { of.daysKept.collect { count++ } }
            build()
            delay(SETTLE_MS)
            job.cancel()
        }
        return count
    }

    private suspend fun buildDays() = source.schedule(NOON, NOON + sixHours, ScheduleBuild.AsNeeded)

    @Test
    fun buildingDaysIsToldAndReadingKeptDaysIsNot() =
        runBlocking {
            assertEquals(1, told(source) { buildDays() })
            assertEquals(0, told(source) { buildDays() })
        }

    @Test
    fun theKidsLockPassesItOn() =
        runBlocking {
            val kids = KidsLockedScheduleSource(source, FakeKidsLock())

            assertEquals(1, told(kids) { buildDays() })
        }

    @Test
    fun theProLockPassesItOn() =
        runBlocking {
            val locked = ProLockedIds(FakeProEntitlement(initial = true), library, service)
            val pro = ProLockedScheduleSource(source, locked)

            assertEquals(1, told(pro) { buildDays() })
        }

    private companion object {
        const val SETTLE_MS = 200L
    }
}
