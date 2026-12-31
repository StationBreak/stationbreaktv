// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SlateBackdropStoreTest {
    @get:Rule val folder = TemporaryFolder()
    private val files by lazy { PreferenceFiles(folder.root) }
    private val key = DataStoreSlateBackdropStore.KEY

    @After fun close() = files.close()

    @Test
    fun theDefaultIsJadeGlow() {
        assertEquals(SlateBackdrop.JadeGlow, DataStoreSlateBackdropStore(files.data, files.writes).backdrop.value)
        assertEquals(SlateBackdrop.JadeGlow, SlateBackdrop.decode("something else"))
    }

    @Test
    fun aStoredStarburstIsRead() {
        runBlocking { files.data.edit { it[key] = "Starburst" } }
        assertEquals(SlateBackdrop.Starburst, DataStoreSlateBackdropStore(files.reopen(), files.writes).backdrop.value)
    }

    @Test
    fun aChoiceSurvivesARestart() {
        val store = DataStoreSlateBackdropStore(files.data, files.writes)
        store.choose(SlateBackdrop.Starburst)
        assertEquals(SlateBackdrop.Starburst, store.backdrop.value)
        files.awaitStored(key, "Starburst")
        assertEquals(SlateBackdrop.Starburst, DataStoreSlateBackdropStore(files.reopen(), files.writes).backdrop.value)
    }

    @Test
    fun everyBackdropHasANightAndADayImageAndNoDoubleSizeOne() {
        val res = File("src/main/res")
        for (b in SlateBackdrop.entries) assertFalse(b.name, b.image(true) == b.image(false))
        val shipped = res.walkTopDown().filter { it.isFile && it.name.startsWith("backdrop_") }.toList()
        assertEquals(4, shipped.size)
        assertEquals(setOf("drawable-xhdpi"), shipped.map { it.parentFile.name }.toSet())
        assertFalse(shipped.any { it.name.contains("@2x") })
    }
}
