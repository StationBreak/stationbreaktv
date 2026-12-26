// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.filler.FillerChoice

/**
 * What the Settings row Filler between shows shows: the stored [GuideFiller] choice, with a step shown at once. Steps
 * are stored one at a time, in the order they were taken; one that cannot be stored puts the row back to what is
 * stored only when no later step is waiting, so it never undoes a later one. Used on [scope]'s thread only.
 */
internal class FillerRow(
    private val filler: GuideFiller,
    private val scope: CoroutineScope,
    private val work: CoroutineDispatcher,
) {
    private val showing = MutableStateFlow<FillerChoice>(FillerChoice.Off)
    private val writes = Mutex()
    private var waiting = 0
    private var kept: FillerChoice = FillerChoice.Off

    /** The choice to show. */
    val shown: StateFlow<FillerChoice> = showing.asStateFlow()

    init {
        scope.launch {
            filler.stored.flowOn(work).collect {
                kept = it
                if (waiting == 0) showing.value = it
            }
        }
    }

    /** Returns once every step taken so far has been stored, or has failed to be. */
    suspend fun settled() = writes.withLock {}

    /** Shows [choice] at once and stores it after the steps taken before it. */
    fun choose(choice: FillerChoice) {
        showing.value = choice
        waiting++
        scope.launch {
            writes.withLock {
                var stored = false
                try {
                    stored = withContext(work) { filler.set(choice) }
                } finally {
                    if (stored) kept = choice
                    waiting--
                    if (waiting == 0) showing.value = kept
                }
            }
        }
    }
}
