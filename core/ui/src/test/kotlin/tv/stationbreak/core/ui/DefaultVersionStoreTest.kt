// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DefaultVersionStoreTest {
    @get:Rule val folder = TemporaryFolder()
    private val files by lazy { PreferenceFiles(folder.root) }
    private val key = stringPreferencesKey("version")
    private val lines = mutableListOf<String>()

    @After fun close() = files.close()

    private fun store(data: DataStore<Preferences>) = DataStoreDefaultVersionStore(data, files.writes) { lines += it }

    @Test
    fun aMissingValueIsBestSoTodaysBehaviourStands() {
        assertEquals(DefaultVersion.Best, store(files.data).version.value)
        assertEquals(listOf("default version store read version=Best stored=absent"), lines)
    }

    @Test
    fun anUnknownStoredValueIsBest() {
        runBlocking { files.data.edit { it[key] = "smallest" } }
        assertEquals(DefaultVersion.Best, store(files.reopen()).version.value)
    }

    @Test
    fun aStoredLowestIsRead() {
        runBlocking { files.data.edit { it[key] = "lowest" } }
        assertEquals(DefaultVersion.Lowest, store(files.reopen()).version.value)
        assertEquals(listOf("default version store read version=Lowest stored=lowest"), lines)
    }

    @Test
    fun theStoredWordsAreFixedLiteralsNotConstantNames() {
        assertEquals("best", DefaultVersion.encode(DefaultVersion.Best))
        assertEquals("lowest", DefaultVersion.encode(DefaultVersion.Lowest))
    }

    @Test
    fun aChoiceShowsAtOnceIsLoggedAndSurvivesARelaunch() {
        val first = store(files.data)
        first.choose(DefaultVersion.Lowest, "settingsRight")
        assertEquals(DefaultVersion.Lowest, first.version.value)
        files.awaitStored(key, "lowest")
        assertEquals(DefaultVersion.Lowest, store(files.reopen()).version.value)
        assertEquals("default version choose version=Lowest was=Best from=settingsRight", lines[1])
    }

    @Test
    fun choosingBestAgainAfterLowestIsKept() {
        val first = store(files.data)
        first.choose(DefaultVersion.Lowest, "settingsRight")
        first.choose(DefaultVersion.Best, "settingsLeft")
        files.awaitStored(key, "best")
        assertEquals(DefaultVersion.Best, store(files.reopen()).version.value)
    }
}
