// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:OptIn(ExperimentalForInheritanceCoroutinesApi::class)

package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** A runner's signal whose changes reach a collector late, as another thread's can. [value] is current at once. */
private class LateStateFlow(
    private val inner: StateFlow<Boolean>,
) : StateFlow<Boolean> by inner {
    override suspend fun collect(collector: FlowCollector<Boolean>): Nothing =
        inner.collect {
            delay(LATE_MS)
            collector.emit(it)
        }
}

private const val LATE_MS = 50L

class SyncActivityTest {
    // #1849: one runner hands over to the other, and the stop is delivered before the other's start.
    @Test
    fun aHandOverDeliveredOutOfOrderNeverReadsAsIdle() =
        runBlocking<Unit> {
            val first = MutableStateFlow(true)
            val second = MutableStateFlow(false)
            val seen = mutableListOf<Boolean>()
            val job = launch { eitherWriting(first, LateStateFlow(second)).writing().collect { seen += it } }
            delay(LATE_MS * 4)

            second.value = true
            first.value = false
            delay(LATE_MS * 4)
            job.cancel()

            assertEquals(emptyList(), seen.filterNot { it }, "idle reported during the hand-over: $seen")
        }
}
