// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.ondemand

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@Suppress("InjectDispatcher") // Real files on the real IO dispatcher, as the app's stores use.
class DataStoreRecentSearchesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() = scope.cancel()

    private fun store(dir: File = folder.root) = DataStoreRecentSearches.inDir(scope, dir)

    @Test
    fun theSearchesComeBackNewestFirstAndCapped() =
        runBlocking<Unit> {
            val s = store()
            (1..8).forEach { s.add("q$it") }
            s.add("Q5")
            assertEquals(listOf("Q5", "q8", "q7", "q6", "q4", "q3"), s.read())
        }

    @Test
    fun aCorruptFileReadsAsNoneAndTheNextWriteWorks() =
        runBlocking<Unit> {
            File(folder.root, DataStoreRecentSearches.FILE_NAME).writeBytes(byteArrayOf(1, 2, 3, 4))
            val s = store()
            assertEquals(emptyList<String>(), s.read())
            s.add("again")
            assertEquals(listOf("again"), s.read())
        }
}
