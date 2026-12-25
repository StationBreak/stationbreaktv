// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FourByThreeChannelStoreTest {
    @get:Rule val folder = TemporaryFolder()
    private val files by lazy { PreferenceFiles(folder.root) }
    private val key = stringSetPreferencesKey("channels")
    private val lines = mutableListOf<String>()

    @After fun close() = files.close()

    private fun store(data: DataStore<Preferences>) = FourByThreeChannelStore(data, files.writes) { lines += it }

    @Test
    fun noChannelIsMarkedUntilOneIs() {
        assertEquals(emptySet<String>(), store(files.data).channels.value)
    }

    @Test
    fun aStoredSetIsRead() {
        runBlocking { files.data.edit { it[key] = setOf("a", "b") } }
        assertEquals(setOf("a", "b"), store(files.reopen()).channels.value)
    }

    @Test
    fun aToggleMarksThenClearsAndTheNextReadSeesIt() {
        val first = store(files.data)
        first.toggle("a", "channelsPanel")
        first.toggle("b", "channelsPanel")
        assertEquals(setOf("a", "b"), first.channels.value)
        first.toggle("a", "channelsPanel")
        assertEquals(setOf("b"), first.channels.value)
        files.awaitStored(key, setOf("b"))
        assertEquals(setOf("b"), store(files.reopen()).channels.value)
        assertEquals("four by three channel toggle now=true from=channelsPanel", lines[0])
        assertEquals("four by three channel toggle now=false from=channelsPanel", lines[2])
    }
}
