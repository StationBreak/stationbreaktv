// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Whether live TV frames the picture in a 4:3 window (#92): the viewer's choice on this TV only, kept on the device (it
 * does not change the schedule, so it is not a rules field). Off until the viewer turns it on.
 */
interface FourByThreeStore {
    val enabled: StateFlow<Boolean>

    /** Saves the choice; [from] names the path that made it (a short word such as `settingsLeft`), for the log. */
    fun choose(
        enabled: Boolean,
        from: String,
    )
}

/** A preference file of its own, next to the volume levelling one. */
internal class DataStoreFourByThreeStore(
    data: DataStore<Preferences>,
    scope: CoroutineScope,
    private val log: (String) -> Unit = { Log.i(TAG, it) },
) : FourByThreeStore {
    private val preference = ViewerPreference(data, KEY, { it ?: DEFAULT }, { it }, scope)

    override val enabled: StateFlow<Boolean> = preference.value

    // Always logged, like the other viewer-setting stores: the line carries only the setting and its source.
    override fun choose(
        enabled: Boolean,
        from: String,
    ) {
        log("four by three choose enabled=$enabled was=${preference.value.value} from=$from")
        preference.choose(enabled)
    }

    private companion object {
        const val TAG = "SBLIVE"
        val KEY = booleanPreferencesKey("enabled")
        const val DEFAULT = false
    }
}

private val Context.fourByThreeFile by viewerPreferencesFile("four-by-three")

/** The one store of the process, so a choice made in the guide reaches the player at once. */
object FourByThrees {
    private var store: FourByThreeStore? = null

    @Synchronized
    fun get(context: Context): FourByThreeStore {
        val existing = store
        if (existing != null) return existing
        val file = context.applicationContext.fourByThreeFile
        return DataStoreFourByThreeStore(file, PreferenceWrites).also { store = it }
    }
}

@Composable
fun rememberFourByThreeStore(): FourByThreeStore {
    val context = LocalContext.current
    return remember(context) { FourByThrees.get(context) }
}
