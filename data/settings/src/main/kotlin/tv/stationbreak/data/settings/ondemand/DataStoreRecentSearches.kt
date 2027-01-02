// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.ondemand

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import tv.stationbreak.core.domain.ondemand.RecentSearchList
import tv.stationbreak.core.domain.ondemand.RecentSearches
import java.io.File
import java.io.IOException

/**
 * The [RecentSearches] in a Jetpack DataStore file of its own, [FILE_NAME] in `noBackupFilesDir`: never backed up or
 * carried to another TV, and cleared with the app's data. The searches are one line-separated text (a search never
 * holds a line break: [RecentSearchList.clean] removes them). A file that cannot be read or is corrupt reads as none,
 * and a write that fails is dropped. Nothing is logged.
 */
class DataStoreRecentSearches internal constructor(
    private val data: DataStore<Preferences>,
) : RecentSearches {
    override suspend fun read(): List<String> =
        try {
            data.data
                .first()[KEY]
                .orEmpty()
                .lines()
                .map(RecentSearchList::clean)
                .filter { it.isNotEmpty() }
                .take(RecentSearchList.MAX)
        } catch (_: IOException) {
            emptyList()
        }

    override suspend fun add(query: String) {
        try {
            data.edit { prefs ->
                val kept = prefs[KEY].orEmpty().lines().filter { it.isNotBlank() }
                prefs[KEY] = RecentSearchList.with(kept, query).joinToString("\n")
            }
        } catch (_: IOException) {
            // Only a convenience: the search is asked again next time.
        }
    }

    companion object {
        const val FILE_NAME: String = "recent-searches.preferences_pb"
        private val KEY = stringPreferencesKey("recent")
        private val made = HashMap<String, DataStoreRecentSearches>()

        /** The one store of the app's process over `noBackupFilesDir`: DataStore allows one instance per file. */
        @Synchronized
        fun create(context: Context): DataStoreRecentSearches {
            val dir = context.applicationContext.noBackupFilesDir
            return made.getOrPut(dir.path) { inDir(defaultScope(), dir) }
        }

        internal fun inDir(
            scope: CoroutineScope,
            dir: File,
        ) = DataStoreRecentSearches(
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                scope = scope,
                produceFile = { File(dir, FILE_NAME) },
            ),
        )

        @Suppress("InjectDispatcher") // A process-wide root, as the other stores': nothing to inject into.
        private fun defaultScope() = CoroutineScope(Dispatchers.IO + SupervisorJob())
    }
}
