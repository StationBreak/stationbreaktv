// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Which version plays by default when an item has several (#578): the best one (the biggest picture this TV can play,
 * the default and what the app always did), or the lowest (the smallest known picture, for a slow network or a small
 * device). It ranks only the versions that play; the player's own checks come first.
 */
enum class DefaultVersion {
    Best,
    Lowest,
    ;

    companion object {
        // The stored words are literals of their own: renaming a constant must not change what is on a TV's disk.
        private const val STORED_BEST = "best"
        private const val STORED_LOWEST = "lowest"

        /** Best unless the stored value is Lowest: a missing or unknown value is the default. */
        fun decode(stored: String?): DefaultVersion = if (stored == STORED_LOWEST) Lowest else Best

        fun encode(version: DefaultVersion): String =
            when (version) {
                Best -> STORED_BEST
                Lowest -> STORED_LOWEST
            }
    }
}

/** The viewer's saved [DefaultVersion], on this TV only: it is not a rules field and never changes the schedule. */
interface DefaultVersionStore {
    val version: StateFlow<DefaultVersion>

    /** Saves the choice; [from] names the path that made it (a short word such as `settingsLeft`), for the log. */
    fun choose(
        version: DefaultVersion,
        from: String,
    )
}

/** A preference file of its own, next to the channel change one. */
internal class DataStoreDefaultVersionStore(
    data: DataStore<Preferences>,
    scope: CoroutineScope,
    private val log: (String) -> Unit = { Log.i(TAG, it) },
) : DefaultVersionStore {
    private val preference =
        ViewerPreference(data, KEY, DefaultVersion::decode, DefaultVersion::encode, scope)

    init {
        log("default version store read version=${preference.value.value} stored=${preference.stored ?: "absent"}")
    }

    override val version: StateFlow<DefaultVersion> = preference.value

    // Always logged, as the levelling store's are: only the viewer's own setting and its source.
    override fun choose(
        version: DefaultVersion,
        from: String,
    ) {
        log("default version choose version=$version was=${preference.value.value} from=$from")
        preference.choose(version)
    }

    private companion object {
        const val TAG = "SBLIVE"
        val KEY = stringPreferencesKey("version")
    }
}

private val Context.defaultVersionFile by viewerPreferencesFile("default-version")

/** The one store of the process, so a choice made in the guide reaches the next tune at once. */
object DefaultVersions {
    private var store: DefaultVersionStore? = null

    @Synchronized
    fun get(context: Context): DefaultVersionStore =
        store ?: DataStoreDefaultVersionStore(
            context.applicationContext.defaultVersionFile,
            PreferenceWrites,
        ).also { store = it }
}

@Composable
fun rememberDefaultVersionStore(): DefaultVersionStore {
    val context = LocalContext.current
    return remember(context) { DefaultVersions.get(context) }
}
