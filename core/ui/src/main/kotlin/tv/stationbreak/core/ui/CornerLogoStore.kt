// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private val Context.cornerLogoFile by viewerPreferencesFile("corner-logo")

/**
 * Whether live TV draws the channel's logo in the picture's top-right corner while the viewer watches (SPEC §9.4
 * addendum). The viewer's choice on this TV only, kept on the device. On until the viewer turns it off.
 */
object CornerLogos {
    private var store: BooleanPreferenceStore? = null

    /** The one store of the process, so a choice made in the guide reaches live TV at once. */
    @Synchronized
    fun get(context: Context): BooleanPreferenceStore {
        val existing = store
        if (existing != null) return existing
        val file = context.applicationContext.cornerLogoFile
        return BooleanPreferenceStore(file, PreferenceWrites, default = true, label = "corner-logo").also { store = it }
    }
}

@Composable
fun rememberCornerLogoStore(): BooleanPreferenceStore {
    val context = LocalContext.current
    return remember(context) { CornerLogos.get(context) }
}
