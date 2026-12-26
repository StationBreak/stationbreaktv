// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember

/**
 * [nowMs] as a clock that moves the drawing on (#1866). The cards read the schedule clock only while drawing, and
 * `System.currentTimeMillis` is not snapshot state, so nothing told a layer to draw again: a card froze on its first
 * frame. A read of the returned clock also reads a state that changes every frame, so each draw lambda that reads it
 * runs again with a frame and nothing recomposes. The frames come from `withInfiniteAnimationFrameNanos`: the animator
 * duration scale does not stop it, and a test cancels it as it does any infinite animation.
 */
@Composable
internal fun rememberFrameClock(nowMs: () -> Long): () -> Long {
    val frame = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) withInfiniteAnimationFrameNanos { frame.longValue = it }
    }
    return { frame.longValue.let { nowMs() } }
}
