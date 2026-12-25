// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.os.SystemClock
import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/** How long after the window gets its focus back a Back is taken for the one that closed the other window (#451). */
internal const val WINDOW_REGAIN_GRACE_MS = 300L

/**
 * When the window last got its focus back, so a Back that comes with it can be told from one the viewer pressed at
 * the picture (#451): the quick-settings panel's Back can reach the app as the focus returns.
 */
internal class WindowRegain {
    // Uptime ms; null when the window has not got its focus back since this was made.
    private var regainedAtMs: Long? = null
    private var lost = false

    /**
     * Notes a change of the window's focus at [atMs]. Only a gain that follows a loss is a window getting its focus
     * back: the first focus a window gets (a launch, or a screen shown for the first time) has no panel that just
     * closed, and a Back right after it is the viewer's.
     */
    fun focusChanged(
        focused: Boolean,
        atMs: Long,
    ) {
        if (!focused) {
            lost = true
        } else if (lost) {
            regainedAtMs = atMs
        }
    }

    /**
     * True when a key event at [atMs] came within [WINDOW_REGAIN_GRACE_MS] after the focus came back. An event with no
     * time is never one.
     */
    fun justRegained(atMs: Long?): Boolean {
        val regained = regainedAtMs ?: return false
        return atMs != null && atMs - regained in 0..WINDOW_REGAIN_GRACE_MS
    }
}

/** Tells [window] when the view's window gets its focus back. A view listener, so the time is the change's own. */
@Composable
internal fun NoteWindowRegained(window: WindowRegain) {
    val view = LocalView.current
    DisposableEffect(view, window) {
        val listener =
            ViewTreeObserver.OnWindowFocusChangeListener { focused ->
                window.focusChanged(focused, SystemClock.uptimeMillis())
            }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose { view.viewTreeObserver.removeOnWindowFocusChangeListener(listener) }
    }
}
