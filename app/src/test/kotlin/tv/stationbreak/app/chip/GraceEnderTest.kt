// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.lineup.chip.PinGrace

/** What ends the chip's PIN grace window besides its timer (#991): the app going away, and the screen turning off. */
class GraceEnderTest {
    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private val grace = PinGrace(MonotonicClock { 0L })
    private val ender = GraceEnder(grace)
    private val process = Owner()

    init {
        process.registry.addObserver(ender)
        process.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        process.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    @Test
    fun theProcessStoppingEndsTheWindow() {
        grace.open()
        process.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        assertFalse(grace.isOpen)
    }

    @Test
    fun theProcessStartingOrResumingKeepsTheWindow() {
        grace.open()
        process.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        assertTrue(grace.isOpen)
    }

    @Test
    fun theScreenTurningOffEndsTheWindow() {
        grace.open()
        ender.onBroadcast(Intent.ACTION_SCREEN_OFF)
        assertFalse(grace.isOpen)
    }

    @Test
    fun anyOtherBroadcastKeepsIt() {
        grace.open()
        ender.onBroadcast(Intent.ACTION_SCREEN_ON)
        ender.onBroadcast(null)
        assertTrue(grace.isOpen)
    }
}
