// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private val Context.fourByThreeFile by viewerPreferencesFile("four-by-three")

/**
 * Whether live TV frames the picture in a 4:3 window (#92): the viewer's choice on this TV only, kept on the device
 * (it does not change the schedule, so it is not a rules field). Off until the viewer turns it on.
 */
object FourByThrees {
    private var store: BooleanPreferenceStore? = null

    /** The one store of the process, so a choice made in the guide reaches the player at once. */
    @Synchronized
    fun get(context: Context): BooleanPreferenceStore {
        val existing = store
        if (existing != null) return existing
        val file = context.applicationContext.fourByThreeFile
        return BooleanPreferenceStore(file, PreferenceWrites, default = false, label = "four by three")
            .also { store = it }
    }
}

@Composable
fun rememberFourByThreeStore(): BooleanPreferenceStore {
    val context = LocalContext.current
    return remember(context) { FourByThrees.get(context) }
}
