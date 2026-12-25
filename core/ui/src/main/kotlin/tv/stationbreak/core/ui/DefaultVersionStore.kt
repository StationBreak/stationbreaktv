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
 * Which version plays by default when an item has several (#578, #1824): the biggest that plays without the server
 * converting it (the default), the biggest even if it must be converted, or the smallest.
 */
enum class DefaultVersion {
    Fastest,
    Highest,
    Lowest,
    ;

    companion object {
        // The stored words are literals of their own: renaming a constant must not change what is on a TV's disk.
        private const val STORED_FASTEST = "fastest"
        private const val STORED_HIGHEST = "highest"
        private const val STORED_LOWEST = "lowest"

        /** Fastest unless stored otherwise: that takes in the old "best", a missing value and an unknown one. */
        fun decode(stored: String?): DefaultVersion =
            when (stored) {
                STORED_HIGHEST -> Highest
                STORED_LOWEST -> Lowest
                else -> Fastest
            }

        fun encode(version: DefaultVersion): String =
            when (version) {
                Fastest -> STORED_FASTEST
                Highest -> STORED_HIGHEST
                Lowest -> STORED_LOWEST
            }
    }
}

/** The biggest version the viewer wants picked (#1824). */
enum class VersionCap {
    None,
    UpTo1080p,
    UpTo720p,
    ;

    companion object {
        private const val STORED_NONE = "none"
        private const val STORED_1080P = "1080p"
        private const val STORED_720P = "720p"

        /** None unless stored otherwise. */
        fun decode(stored: String?): VersionCap =
            when (stored) {
                STORED_1080P -> UpTo1080p
                STORED_720P -> UpTo720p
                else -> None
            }

        fun encode(cap: VersionCap): String =
            when (cap) {
                None -> STORED_NONE
                UpTo1080p -> STORED_1080P
                UpTo720p -> STORED_720P
            }
    }
}

/** The viewer's saved [DefaultVersion] and [VersionCap], on this TV only: they never change the schedule. */
interface DefaultVersionStore {
    val version: StateFlow<DefaultVersion>
    val cap: StateFlow<VersionCap>

    /** Saves the choice; [from] names the path that made it (a short word such as `settingsLeft`), for the log. */
    fun choose(
        version: DefaultVersion,
        from: String,
    )

    fun chooseCap(
        cap: VersionCap,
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
    private val capPreference =
        ViewerPreference(data, CAP_KEY, VersionCap::decode, VersionCap::encode, scope)

    init {
        log("default version store read version=${preference.value.value} stored=${preference.stored ?: "absent"}")
        log("default version store read cap=${capPreference.value.value} stored=${capPreference.stored ?: "absent"}")
    }

    override val cap: StateFlow<VersionCap> = capPreference.value

    override fun chooseCap(
        cap: VersionCap,
        from: String,
    ) {
        log("default version choose cap=$cap was=${capPreference.value.value} from=$from")
        capPreference.choose(cap)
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
        val CAP_KEY = stringPreferencesKey("cap")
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
