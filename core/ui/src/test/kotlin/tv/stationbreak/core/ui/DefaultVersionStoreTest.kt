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
    fun aMissingValueIsFastest() {
        assertEquals(DefaultVersion.Fastest, store(files.data).version.value)
        assertEquals(listOf("default version store read version=Fastest stored=absent"), lines.take(1))
    }

    @Test
    fun anUnknownStoredValueAndTheOldBestAreFastest() {
        runBlocking { files.data.edit { it[key] = "smallest" } }
        assertEquals(DefaultVersion.Fastest, store(files.reopen()).version.value)
        runBlocking { files.data.edit { it[key] = "best" } }
        assertEquals(DefaultVersion.Fastest, store(files.reopen()).version.value)
    }

    @Test
    fun aStoredLowestIsRead() {
        runBlocking { files.data.edit { it[key] = "lowest" } }
        assertEquals(DefaultVersion.Lowest, store(files.reopen()).version.value)
        assertEquals(listOf("default version store read version=Lowest stored=lowest"), lines.take(1))
    }

    @Test
    fun theStoredWordsAreFixedLiteralsNotConstantNames() {
        assertEquals("fastest", DefaultVersion.encode(DefaultVersion.Fastest))
        assertEquals("highest", DefaultVersion.encode(DefaultVersion.Highest))
        assertEquals("lowest", DefaultVersion.encode(DefaultVersion.Lowest))
    }

    @Test
    fun aChoiceShowsAtOnceIsLoggedAndSurvivesARelaunch() {
        val first = store(files.data)
        first.choose(DefaultVersion.Lowest, "settingsRight")
        assertEquals(DefaultVersion.Lowest, first.version.value)
        files.awaitStored(key, "lowest")
        assertEquals(DefaultVersion.Lowest, store(files.reopen()).version.value)
        assertEquals("default version choose version=Lowest was=Fastest from=settingsRight", lines[2])
    }

    @Test
    fun choosingFastestAgainAfterLowestIsKept() {
        val first = store(files.data)
        first.choose(DefaultVersion.Lowest, "settingsRight")
        first.choose(DefaultVersion.Fastest, "settingsLeft")
        files.awaitStored(key, "fastest")
        assertEquals(DefaultVersion.Fastest, store(files.reopen()).version.value)
    }

    @Test
    fun theCapStartsAtNoneAndSurvivesARelaunch() {
        val first = store(files.data)
        assertEquals(VersionCap.None, first.cap.value)
        first.chooseCap(VersionCap.UpTo720p, "settingsRight")
        files.awaitStored(stringPreferencesKey("cap"), "720p")
        assertEquals(VersionCap.UpTo720p, store(files.reopen()).cap.value)
    }

    @Test
    fun theCapsStoredWordsAreFixedAndAnythingElseIsNone() {
        assertEquals(listOf("none", "1080p", "720p"), VersionCap.entries.map(VersionCap::encode))
        assertEquals(VersionCap.entries, VersionCap.entries.map { VersionCap.decode(VersionCap.encode(it)) })
        assertEquals(VersionCap.None, VersionCap.decode(null))
        assertEquals(VersionCap.None, VersionCap.decode("480p"))
    }
}
