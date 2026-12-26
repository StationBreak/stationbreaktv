// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * What a Settings filler row shows: the stored [GuideFiller] value, with a step shown at once. Steps
 * are stored one at a time, in the order they were taken; one that cannot be stored puts the row back to what is
 * stored only when no later step is waiting, so it never undoes a later one. Used on [scope]'s thread only.
 */
internal class FillerRow<T>(
    none: T,
    private val stored: Flow<T>,
    private val set: suspend (T) -> Boolean,
    private val scope: CoroutineScope,
    private val work: CoroutineDispatcher,
) {
    private val showing = MutableStateFlow(none)
    private val writes = Mutex()
    private var waiting = 0
    private var kept: T = none

    /** The choice to show. */
    val shown: StateFlow<T> = showing.asStateFlow()

    init {
        scope.launch {
            stored.flowOn(work).collect {
                kept = it
                if (waiting == 0) showing.value = it
            }
        }
    }

    /** Returns once every step taken so far has been stored, or has failed to be. */
    suspend fun settled() = writes.withLock {}

    /** Shows [choice] at once and stores it after the steps taken before it. */
    fun choose(choice: T) {
        showing.value = choice
        waiting++
        scope.launch {
            writes.withLock {
                var stored = false
                try {
                    stored = withContext(work) { set(choice) }
                } finally {
                    if (stored) kept = choice
                    waiting--
                    if (waiting == 0) showing.value = kept
                }
            }
        }
    }
}
