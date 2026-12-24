// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

internal const val VOLUME_LEVELLING_FILE = "volume-levelling"

private val Context.volumeLevellingFile by viewerPreferencesFile(VOLUME_LEVELLING_FILE)

/**
 * Whether the TV evens out volume between quiet and loud shows (#498): the viewer's choice on this TV only, kept on the
 * device (it does not change the schedule, so it is not a rules field). On until the viewer turns it off.
 */
object VolumeLevellings {
    private var store: BooleanPreferenceStore? = null

    /** The one store of the process, so a choice made in the guide reaches the player at once. */
    @Synchronized
    fun get(context: Context): BooleanPreferenceStore {
        val existing = store
        if (existing != null) return existing
        val file = context.applicationContext.volumeLevellingFile
        return BooleanPreferenceStore(file, PreferenceWrites, default = true, label = "levelling", logRead = true)
            .also { store = it }
    }
}

@Composable
fun rememberVolumeLevellingStore(): BooleanPreferenceStore {
    val context = LocalContext.current
    return remember(context) { VolumeLevellings.get(context) }
}
