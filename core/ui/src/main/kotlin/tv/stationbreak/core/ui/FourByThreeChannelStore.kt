// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

private val Context.fourByThreeChannelsFile by viewerPreferencesFile("four-by-three-channels")

/**
 * The channels the viewer chose to show in a 4:3 window (#92), as the ids the lineup gives them, kept on this TV in a
 * preference file of its own (like the per-TV choice it adds to, it does not change the schedule). None until the
 * viewer marks one. An id for a channel that has left the lineup stays in the file and does no harm.
 */
class FourByThreeChannelStore(
    data: DataStore<Preferences>,
    scope: CoroutineScope,
    private val log: (String) -> Unit = { Log.i(TAG, it) },
) {
    private val preference = ViewerPreference(data, KEY, { it.orEmpty() }, { it }, scope)

    val channels: StateFlow<Set<String>> = preference.value

    /** Marks [id] if it is not marked and clears it if it is; [from] names the path that made it, for the log. */
    fun toggle(
        id: String,
        from: String,
    ) {
        val was = id in channels.value
        log("four by three channel toggle now=${!was} from=$from")
        preference.choose(if (was) channels.value - id else channels.value + id)
    }

    private companion object {
        const val TAG = "SBLIVE"
        val KEY = stringSetPreferencesKey("channels")
    }
}

/** The one [FourByThreeChannelStore] of the process, so a mark made on the channels screen reaches the player. */
object FourByThreeChannels {
    private var store: FourByThreeChannelStore? = null

    @Synchronized
    fun get(context: Context): FourByThreeChannelStore {
        val existing = store
        if (existing != null) return existing
        val file = context.applicationContext.fourByThreeChannelsFile
        return FourByThreeChannelStore(file, PreferenceWrites).also { store = it }
    }
}

@Composable
fun rememberFourByThreeChannelStore(): FourByThreeChannelStore {
    val context = LocalContext.current
    return remember(context) { FourByThreeChannels.get(context) }
}
