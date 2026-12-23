// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveTimings
import kotlin.time.Duration.Companion.milliseconds

/** A flip key whose up never came is not held for ever (#447): past the release fallback it no longer counts. */
class StaleHeldKeyTest {
    private val fallbackMs = LiveTimings().flipReleaseFallback.inWholeMilliseconds
    private val sent = mutableListOf<LiveCommand>()
    private val held = HeldKeys()

    private fun key(
        type: KeyEventType,
        key: Key,
        atMs: Long,
        repeat: Int = 0,
    ) = handleLiveKey(type, key, OverlayUp.None, held, repeat, atMs = atMs) { sent += it }

    @Test
    fun aLostUpLeavesNoFlipHeldAfterTheFallback() {
        key(KeyEventType.KeyDown, Key.DirectionUp, atMs = 1_000)
        assertTrue(held.flipHeld(1_000 + fallbackMs))
        assertFalse(held.flipHeld(1_000 + fallbackMs + 1))
    }

    @Test
    fun aTapAfterALostUpStillReleasesTheFlip() {
        key(KeyEventType.KeyDown, Key.DirectionUp, atMs = 1_000) // Its up never comes.
        sent.clear()
        key(KeyEventType.KeyDown, Key.DirectionDown, atMs = 20_000)
        key(KeyEventType.KeyUp, Key.DirectionDown, atMs = 20_080)
        assertEquals(LiveCommand.FlipReleased, sent.last())
    }

    @Test
    fun aLiveRepeatStillCountsAsHeld() {
        key(KeyEventType.KeyDown, Key.DirectionUp, atMs = 1_000)
        for (i in 1..40) key(KeyEventType.KeyDown, Key.DirectionUp, atMs = 1_000 + i * 50L, repeat = i)
        assertTrue(held.flipHeld(3_000 + 100))
        // Rollover: Down is tapped while Up is still repeating, so its release is not the last flip key's.
        key(KeyEventType.KeyDown, Key.DirectionDown, atMs = 3_050)
        sent.clear()
        key(KeyEventType.KeyUp, Key.DirectionDown, atMs = 3_090)
        assertFalse(sent.contains(LiveCommand.FlipReleased))
    }

    @Test
    fun withNoEventTimeAPressNeverGoesStale() {
        handleLiveKey(KeyEventType.KeyDown, Key.DirectionUp, OverlayUp.None, held) { sent += it }
        assertTrue(held.flipHeld(1_000_000))
    }

    @Test
    fun clearingForgetsEveryHeldKey() {
        key(KeyEventType.KeyDown, Key.DirectionUp, atMs = 1_000)
        held.clear()
        assertFalse(held.flipHeld(1_000))
        assertEquals(null, held.consumedPress(Key.DirectionUp))
        assertFalse(held.passedThrough(Key.DirectionUp))
    }

    @Test
    fun aSlowRepeatStaysHeldUnderAStretchedFallbackButGoesStaleUnderTheDefault() {
        val stretched = LiveTimings.forKeyRepeatTimeout(1_500.milliseconds)
        assertEquals(3_000L, stretched.flipReleaseFallback.inWholeMilliseconds)
        val stretchedMs = stretched.flipReleaseFallback.inWholeMilliseconds
        for ((threshold, expected) in listOf(stretchedMs to true, fallbackMs to false)) {
            val slow = HeldKeys(threshold)
            handleLiveKey(KeyEventType.KeyDown, Key.DirectionUp, OverlayUp.None, slow, 0, atMs = 1_000) { sent += it }
            handleLiveKey(KeyEventType.KeyDown, Key.DirectionUp, OverlayUp.None, slow, 1, atMs = 2_500) { sent += it }
            assertEquals(expected, slow.flipHeld(4_000))
        }
    }
}
