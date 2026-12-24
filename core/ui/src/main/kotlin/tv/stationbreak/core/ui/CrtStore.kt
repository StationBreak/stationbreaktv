// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private val Context.crtFile by viewerPreferencesFile("crt")

/**
 * Whether live TV draws the CRT look over the picture (#92): scanlines and darker corners. The viewer's choice on this
 * TV only, kept on the device. Off until the viewer turns it on.
 */
object Crts {
    private var store: BooleanPreferenceStore? = null

    /** The one store of the process, so a choice made in the guide reaches live TV at once. */
    @Synchronized
    fun get(context: Context): BooleanPreferenceStore {
        val existing = store
        if (existing != null) return existing
        val file = context.applicationContext.crtFile
        return BooleanPreferenceStore(file, PreferenceWrites, default = false, label = "crt").also { store = it }
    }
}

@Composable
fun rememberCrtStore(): BooleanPreferenceStore {
    val context = LocalContext.current
    return remember(context) { Crts.get(context) }
}
