// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.overrides

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.settings.server.DiskRecordFile
import tv.stationbreak.data.settings.server.MemoryRecordFile
import java.io.File
import java.util.concurrent.Executor

/** A household's overrides on disk (#991): per account, durable, and faults never lose or invent a row. */
class FileHouseholdOverrideStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private val inPlace = Executor(Runnable::run).asCoroutineDispatcher()
    private val files = HashMap<String, MemoryRecordFile>()
    private val store = FileHouseholdOverrideStore(::fileOf, inPlace)
    private val mine = LibraryAccount(ServerId("server-a"), UserId("user-a"))
    private val theirs = LibraryAccount(ServerId("server-a"), UserId("user-b"))
    private val show = CanonicalId.parse("5".repeat(32))
    private val film = CanonicalId.parse("6".repeat(32))

    // A new store over the same files: the process restarted.
    private fun restarted() = FileHouseholdOverrideStore(::fileOf, inPlace)

    private fun fileOf(name: String) = files.getOrPut(name) { MemoryRecordFile() }

    @Test
    fun nothingStoredIsAnEmptyList() = runBlocking { assertTrue(store.load(mine).isEmpty) }

    @Test
    fun everyKindOfOverrideSurvivesARestart() =
        runBlocking {
            assertEquals(OverrideResult.Saved, store.hide(mine, show))
            assertEquals(OverrideResult.Saved, store.moveToBand(mine, film, NumberBand.Teens))
            val explicit = CanonicalId.parse("7".repeat(32))
            assertEquals(OverrideResult.Saved, store.markExplicit(mine, explicit))
            val back = restarted().load(mine)
            assertEquals(
                listOf(
                    OverrideEntry(show, TitleOverride.Hide),
                    OverrideEntry(film, TitleOverride.Place(HouseholdPlacement.Teens)),
                    OverrideEntry(explicit, TitleOverride.Place(HouseholdPlacement.Explicit)),
                ),
                back.entries,
            )
        }

    @Test
    fun theRealFileSurvivesARestartToo() =
        runBlocking {
            val dir = folder.newFolder()
            val opened = { name: String -> DiskRecordFile(File(dir, name)) { _ -> } }
            FileHouseholdOverrideStore(opened, inPlace).apply {
                hide(mine, show)
                moveToBand(mine, film, NumberBand.Kids)
            }
            val back = FileHouseholdOverrideStore(opened, inPlace).load(mine)
            assertEquals(2, back.entries.size)
            assertEquals(listOf(show, film).sortedBy { it.value }, back.entries.map { it.id })
            assertTrue(dir.listFiles().orEmpty().none { it.name.endsWith(".new") })
        }

    @Test
    fun twoAccountsHoldIndependentLists() =
        runBlocking {
            store.hide(mine, show)
            store.moveToBand(theirs, show, NumberBand.Adults)
            assertEquals(listOf(OverrideEntry(show, TitleOverride.Hide)), restarted().load(mine).entries)
            assertEquals(
                listOf(OverrideEntry(show, TitleOverride.Place(HouseholdPlacement.Adults))),
                restarted().load(theirs).entries,
            )
        }

    @Test
    fun noIdOrTitleIsInAFileNameAndOnlyIdsAreInTheText() =
        runBlocking {
            store.hide(mine, show)
            val (name, file) = files.entries.single()
            assertFalse("server-a" in name || "user-a" in name)
            assertEquals(64, name.length)
            val text = checkNotNull(file.text)
            assertTrue(show.value in text)
            assertFalse("server-a" in text || "user-a" in text)
        }

    @Test
    fun undoGivesTheTitleBackItsNaturalPlaceAndSurvivesARestart() =
        runBlocking {
            store.moveToBand(mine, film, NumberBand.Kids)
            val row = store.load(mine).entries.single()
            assertEquals(OverrideResult.Saved, store.undo(mine, row))
            assertTrue(restarted().load(mine).isEmpty)
            store.hide(mine, show)
            assertEquals(OverrideResult.Saved, store.unhide(mine, show))
            assertTrue(restarted().load(mine).isEmpty)
        }

    @Test
    fun aRefusedChangeWritesNothing() =
        runBlocking {
            store.markExplicit(mine, film)
            val writes = files.values.single().writes
            assertEquals(OverrideResult.Refused, store.moveToBand(mine, film, NumberBand.Kids))
            assertEquals(writes, files.values.single().writes)
        }

    @Test
    fun aChangeThatChangesNothingWritesNothing() =
        runBlocking {
            assertEquals(OverrideResult.Saved, store.unhide(mine, show))
            assertTrue(files.values.all { it.writes == 0 })
        }

    @Test
    fun aMissingOrCorruptFileIsEmptyAndTheNextChangeReplacesIt() =
        runBlocking {
            val name = files.keys.firstOrNull()
            assertTrue(name == null)
            store.hide(mine, show)
            val file = files.values.single()
            for (bad in listOf("", "not json", "{", "[]", "{\"version\":2,\"entries\":[]}", "{\"entries\":[]}")) {
                file.text = bad
                assertTrue(bad, restarted().load(mine).isEmpty)
            }
            file.text = "garbage"
            assertEquals(OverrideResult.Saved, restarted().hide(mine, film))
            assertEquals(listOf(film), restarted().load(mine).entries.map { it.id })
        }

    @Test
    fun aHideOverAnExplicitMarkSurvivesARestartAndStillRefusesYoungBands() =
        runBlocking {
            store.markExplicit(mine, film)
            store.hide(mine, film)
            val back = restarted()
            assertEquals(listOf(OverrideEntry(film, TitleOverride.HideMarkedExplicit)), back.load(mine).entries)
            assertEquals(OverrideResult.Refused, back.moveToBand(mine, film, NumberBand.Kids))
            assertEquals(OverrideResult.Saved, back.unhide(mine, film))
            assertEquals(
                listOf(OverrideEntry(film, TitleOverride.Place(HouseholdPlacement.Explicit))),
                restarted().load(mine).entries,
            )
        }

    @Test
    fun aVersionOneHideRowWithoutTheFlagStillReadsAsAPlainHide() =
        runBlocking {
            store.hide(mine, show)
            files.values.single().text =
                """{"version":1,"entries":[{"id":"${show.value}","kind":"hide"},""" +
                """{"id":"${film.value}","kind":"hide","explicit":true},""" +
                """{"id":"${"7".repeat(32)}","kind":"hide","explicit":"yes"}]}"""
            assertEquals(
                listOf(
                    OverrideEntry(show, TitleOverride.Hide),
                    OverrideEntry(film, TitleOverride.HideMarkedExplicit),
                ),
                restarted().load(mine).entries.sortedBy { it.id.value },
            )
        }

    @Test
    fun aRowItCannotReadIsDroppedAndTheRestKept() =
        runBlocking {
            store.hide(mine, show)
            files.values.single().text =
                """{"version":1,"future":true,"entries":[
                   {"id":"${show.value}","kind":"hide","extra":1},
                   {"id":"${film.value}","kind":"place","band":"Nowhere"},
                   {"id":"${film.value}","kind":"other"},
                   {"id":"NOT-AN-ID","kind":"hide"},
                   {"id":"${film.value}","kind":"place","band":"Kids"}]}"""
            val kids = TitleOverride.Place(HouseholdPlacement.Kids)
            assertEquals(
                listOf(OverrideEntry(show, TitleOverride.Hide), OverrideEntry(film, kids)),
                restarted().load(mine).entries.sortedBy { it.id.value },
            )
        }

    @Test
    fun aRowMissingItsKindOrIdIsDroppedAloneAndTheNextChangeKeepsTheRest() =
        runBlocking {
            store.hide(mine, show)
            files.values.single().text =
                """{"version":1,"entries":[
                   {"id":"${show.value}","kind":"hide"},
                   {"id":"${film.value}"},
                   {"kind":"hide"}]}"""
            val fresh = restarted()
            assertEquals(listOf(OverrideEntry(show, TitleOverride.Hide)), fresh.load(mine).entries)
            val other = CanonicalId.parse("8".repeat(32))
            assertEquals(OverrideResult.Saved, fresh.hide(mine, other))
            assertEquals(setOf(show, other), restarted().load(mine).entries.mapTo(HashSet()) { it.id })
        }

    @Test
    fun aRowWithAFieldOfTheWrongTypeIsDroppedAloneAndTheRestKept() =
        runBlocking {
            store.hide(mine, show)
            files.values.single().text =
                """{"version":1,"entries":[
                   {"id":5,"kind":3},
                   {"id":"${film.value}","kind":"place","band":7},
                   "text",
                   {"id":"${show.value}","kind":"hide"}]}"""
            assertEquals(listOf(OverrideEntry(show, TitleOverride.Hide)), restarted().load(mine).entries)
        }

    @Test
    fun aFileFromANewerBuildReadsEmptyAndIsNeverWrittenOver() =
        runBlocking {
            store.hide(mine, show)
            val file = files.values.single()
            val future = """{"version":2,"entries":[{"id":"${show.value}","kind":"hide"}],"more":{}}"""
            file.text = future
            val fresh = restarted()
            assertTrue(fresh.load(mine).isEmpty)
            val writes = file.writes
            assertEquals(OverrideResult.Unavailable, fresh.hide(mine, film))
            assertEquals(OverrideResult.Unavailable, fresh.unhide(mine, show))
            assertEquals(future, file.text)
            assertEquals(writes, file.writes)
        }

    @Test
    fun anUnreadableFileIsNeverWrittenOver() =
        runBlocking {
            store.hide(mine, show)
            val file = files.values.single()
            val before = file.text
            file.failReads = true
            val fresh = restarted()
            assertTrue(fresh.load(mine).isEmpty)
            assertEquals(OverrideResult.Unavailable, fresh.hide(mine, film))
            assertEquals(before, file.text)
            file.failReads = false
            assertEquals(listOf(show), fresh.load(mine).entries.map { it.id })
        }

    @Test
    fun aFailedWriteLeavesTheOldListInMemoryAndOnDisk() =
        runBlocking {
            store.hide(mine, show)
            val file = files.values.single()
            file.failWrites = true
            assertEquals(OverrideResult.Unavailable, store.hide(mine, film))
            assertEquals(listOf(show), store.load(mine).entries.map { it.id })
            file.failWrites = false
            assertEquals(listOf(show), restarted().load(mine).entries.map { it.id })
        }

    @Test
    fun aWriteThatLandedThenReportedAFaultIsReadBackFromTheFile() =
        runBlocking {
            store.hide(mine, show)
            val file = files.values.single()
            file.landThenFail = true
            assertEquals(OverrideResult.Unavailable, store.hide(mine, film))
            file.landThenFail = false
            assertEquals(2, store.load(mine).entries.size)
        }

    @Test
    fun theStoreNeverShowsWhatItHolds() =
        runBlocking {
            store.hide(mine, show)
            assertEquals("FileHouseholdOverrideStore", store.toString())
            assertFalse(show.value in store.load(mine).toString())
            assertEquals(HouseholdOverrideList.EMPTY, restarted().load(theirs))
        }
}
