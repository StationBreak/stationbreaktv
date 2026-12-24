// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * One on-or-off choice the viewer makes on this TV, kept on the device in a preference file of its own (see
 * [viewerPreferencesFile]) and `default` until they choose. A new setting of this kind uses this class and does not
 * copy it; [label] names the setting in the log line, and [logRead] adds a line for the first read.
 */
class BooleanPreferenceStore(
    data: DataStore<Preferences>,
    scope: CoroutineScope,
    default: Boolean,
    private val label: String,
    logRead: Boolean = false,
    private val log: (String) -> Unit = { Log.i(TAG, it) },
) {
    private val preference = ViewerPreference(data, KEY, { it ?: default }, { it }, scope)

    init {
        // For a setting whose first read is worth a line: it says what the file held, so a setting that changed between
        // runs can be traced.
        if (logRead) log("$label store read enabled=${preference.value.value} stored=${preference.stored ?: "absent"}")
    }

    val enabled: StateFlow<Boolean> = preference.value

    /** Saves the choice; [from] names the path that made it (a short word such as `settingsLeft`), for the log. */
    fun choose(
        enabled: Boolean,
        from: String,
    ) {
        log("$label choose enabled=$enabled was=${preference.value.value} from=$from")
        preference.choose(enabled)
    }

    private companion object {
        const val TAG = "SBLIVE"
        val KEY = booleanPreferencesKey("enabled")
    }
}
