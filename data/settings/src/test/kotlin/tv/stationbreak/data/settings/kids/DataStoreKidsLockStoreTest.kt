// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.kids

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import tv.stationbreak.core.domain.kids.KidsCap
import tv.stationbreak.core.domain.kids.KidsLockRecord
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.kids.PinHash
import tv.stationbreak.core.domain.kids.PinHasher
import tv.stationbreak.core.domain.kids.PinKidsLock
import tv.stationbreak.core.domain.kids.PinResult
import tv.stationbreak.data.settings.DataStoreScopes
import java.io.File
import kotlin.time.Clock
import kotlin.time.Instant

/** The Kids Mode lock's file on a real DataStore in a temporary folder, reopened to read back what reached the disk. */
class DataStoreKidsLockStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private val scopes = DataStoreScopes()
    private val warnings = mutableListOf<String>()

    private val file: File get() = File(folder.root, DataStoreKidsLockStore.FILE_NAME)
    private val armedFile: File get() = File(folder.root, DataStoreKidsLockStore.ARMED_NAME)

    /** A fresh store over the same file, as after a relaunch: the scope of the one before is closed first. */
    private fun open(syncDirectory: (File) -> Unit = {}): DataStoreKidsLockStore {
        scopes.close()
        return scopes.open { scope ->
            DataStoreKidsLockStore(
                DataStoreKidsLockStore.dataStore(scope) { file },
                armedFile,
                { warnings += it },
                syncDirectory = syncDirectory,
            )
        }
    }

    /** Cancels every open store and waits until each has let go of its file ([DataStoreScopes]). */
    @After
    fun close() = scopes.close()

    private val clock =
        object : Clock {
            var ms = 1_700_000_000_000L

            override fun now(): Instant = Instant.fromEpochMilliseconds(ms)
        }

    private val monotonic = MonotonicClock { clock.ms - 1_600_000_000_000L }

    private val hasher = PinHasher(iterations = 10)

    private fun lockOver(store: DataStoreKidsLockStore) = PinKidsLock(store, clock, monotonic, hasher = hasher)

    @Test
    fun aMissingFileIsALockThatIsOffWithNoPin() =
        runBlocking {
            assertEquals(KidsLockRecord(), open().record.first())
        }

    @Test
    fun everyFieldIsReadBackFromANewStore() =
        runBlocking {
            val pin = PinHash(byteArrayOf(1, 2, 3), byteArrayOf(4, 5, 6), 7)
            val saved =
                KidsLockRecord(true, KidsCap.Family, pin, 6, 11, 22, lockedAtElapsedMs = 33)
            open().update { saved }
            assertEquals(saved, open().record.first())
        }

    @Test
    fun aDurableExitSurvivesARelaunch_andTurningTheLockOnEndsIt() =
        runBlocking {
            lockOver(open()).apply {
                setPin("1234")
                enable()
                setCap(KidsCap.Teen, "1234")
                assertEquals(PinResult.Ok, exitFamilyMode("1234", clearSettings = false))
            }
            val relaunched = open().record.first()
            assertTrue(relaunched.exited)
            assertFalse(relaunched.enabled)
            assertEquals(KidsCap.Teen, relaunched.cap)
            assertTrue(lockOver(open()).enable())
            assertFalse(open().record.first().exited)
        }

    @Test
    fun removePin_forgetsThePinAndItsMark_keepsTheCap_andTheExitSurvivesARelaunch() =
        runBlocking {
            lockOver(open()).apply {
                setPin("1234")
                enable()
                setCap(KidsCap.Family, "1234")
                assertEquals(PinResult.Ok, removePin("1234"))
            }
            assertFalse(armedFile.exists())
            val record = open().record.first()
            assertEquals(KidsLockRecord(cap = KidsCap.Family, exited = true), record)
        }

    @Test
    fun exitWithTheSettingsCleared_resetsTheCapAndForgetsThePin() =
        runBlocking {
            lockOver(open()).apply {
                setPin("1234")
                enable()
                setCap(KidsCap.Teen, "1234")
                assertEquals(PinResult.Ok, exitFamilyMode("1234", clearSettings = true))
            }
            assertFalse(armedFile.exists())
            assertEquals(KidsLockRecord(cap = KidsCap.DEFAULT, exited = true), open().record.first())
        }

    @Test
    fun theWrongPinCountAndLockoutSurviveARelaunch() =
        runBlocking {
            lockOver(open()).apply {
                assertEquals(PinResult.Ok, setPin("1234"))
                assertTrue(enable())
                repeat(4) { verify("0000") }
            }
            val relaunched = lockOver(open())
            assertEquals(PinResult.LockedOut(30_000), relaunched.disable("0000"))
            clock.ms += 10_000
            assertEquals(PinResult.LockedOut(20_000), lockOver(open()).disable("1234"))
            clock.ms += 20_000
            val last = lockOver(open())
            assertEquals(PinResult.Ok, last.disable("1234"))
            assertFalse(last.state.first().enabled)
        }

    @Test
    fun thePinIsNotInTheFile() =
        runBlocking {
            lockOver(open()).setPin("9731")
            close()
            val bytes = file.readBytes()
            assertTrue(bytes.isNotEmpty())
            assertFalse(String(bytes, Charsets.ISO_8859_1).contains("9731"))
        }

    @Test
    fun anUnknownCapReadsAsTheNarrowest() =
        runBlocking {
            val store = open()
            store.update { it.copy(cap = KidsCap.Teen) }
            store.edit { it[stringPreferencesKey("cap")] = "Everything" }
            assertEquals(KidsCap.Kids, open().record.first().cap)
        }

    @Test
    fun anEnabledLockWithAHalfWrittenPinStaysOn() =
        runBlocking {
            val store = open()
            store.edit {
                it[booleanPreferencesKey("enabled")] = true
                it[stringPreferencesKey("cap")] = "Teen"
            }
            val read = open().record.first()
            assertTrue(read.enabled)
            assertEquals(null, read.pin)
        }

    @Test
    fun corruptLockFileFailsClosed() =
        runBlocking {
            file.writeBytes(byteArrayOf(1, 2, 3))
            assertEquals(KidsLockRecord.UNREADABLE, open().record.first())
            assertEquals(1, warnings.size)
            assertTrue(warnings.single().startsWith("kids lock read failed"))
        }

    @Test
    fun corruptLockFileRefusesANewPinAndAnUnlock() =
        runBlocking {
            file.writeBytes(byteArrayOf(1, 2, 3))
            val lock = lockOver(open())
            assertTrue(lock.state.first().enabled)
            assertEquals(PinResult.AlreadySet, lock.setPin("1234"))
            assertEquals(PinResult.NoPin, lock.disable("1234"))
            assertTrue(lock.state.first().enabled)
            // The damaged bytes were not replaced by an empty file.
            assertTrue(file.readBytes().contentEquals(byteArrayOf(1, 2, 3)))
        }

    @Test
    fun anUnreadableLockFileFailsClosed() =
        runBlocking {
            // A directory where the file should be: DataStore cannot read it, which is an IOException.
            file.mkdirs()
            assertEquals(KidsLockRecord.UNREADABLE, open().record.first())
        }

    @Test
    fun aDeletedRecordWithTheMarkerPresentFailsClosed() =
        runBlocking {
            lockOver(open()).setPin("1234")
            close()
            assertTrue(armedFile.exists())
            assertTrue(file.delete())
            val lock = lockOver(open())
            assertTrue(lock.state.first().enabled)
            assertEquals(false, lock.state.first().pinSet)
            assertEquals(PinResult.AlreadySet, lock.setPin("5678"))
        }

    @Test
    fun forgettingThePinClearsTheMarkerSoTheLockReadsOffWithNoPinAndKeepsItsCap() =
        runBlocking {
            lockOver(open()).apply {
                setPin("1234")
                setCap(KidsCap.Teen, null)
                enable()
            }
            assertTrue(armedFile.exists())
            assertTrue(lockOver(open()).resetPin())
            assertFalse(armedFile.exists())
            val read = open().record.first()
            assertEquals(KidsLockRecord(cap = KidsCap.Teen), read)
            val lock = lockOver(open())
            assertEquals(PinResult.Ok, lock.setPin("4321"))
            assertTrue(armedFile.exists())
        }

    @Test
    fun aResetThatStoppedBeforeRemovingTheMarkerReadsAsDamagedAndASecondResetFinishesIt() =
        runBlocking {
            lockOver(open()).setPin("1234")
            // The record was written without a PIN, the marker is still there.
            open().update { KidsLockRecord() }
            assertEquals(KidsLockRecord.UNREADABLE, open().record.first())
            assertTrue(lockOver(open()).resetPin())
            assertEquals(KidsLockRecord(), open().record.first())
        }

    @Test
    fun removingThePinDeletesTheMarkerAndSyncsTheFolderBeforeTheRecordChanges() =
        runBlocking {
            lockOver(open()).setPin("1234")
            val seen = mutableListOf<Boolean>()
            lateinit var store: DataStoreKidsLockStore
            store = open { seen += !armedFile.exists() && runBlocking { store.record.first() }.pin != null }
            store.forgetPin(exited = true)
            assertEquals(listOf(true), seen) // synced with the marker gone and the PIN still in the record
            assertEquals(KidsLockRecord(exited = true), open().record.first())
        }

    @Test
    fun recoveryAfterADurableExitWithAPin_dropsTheMarkerBeforeTheRecord_andEndsTheExit() =
        runBlocking {
            lockOver(open()).apply {
                setPin("1234")
                enable()
                setCap(KidsCap.Teen, "1234")
                assertEquals(PinResult.Ok, exitFamilyMode("1234", clearSettings = false))
            }
            assertTrue(open().record.first().exited)
            val seen = mutableListOf<Boolean>()
            lateinit var store: DataStoreKidsLockStore
            store = open { seen += !armedFile.exists() && runBlocking { store.record.first() }.pin != null }
            assertTrue(PinKidsLock(store, clock, monotonic, hasher = hasher).resetPin())
            assertEquals(listOf(true), seen) // synced with the marker gone and the PIN still in the record
            // The recovery is a fresh start, not an exit: `exited` is false again (off with no PIN, so inert).
            assertEquals(KidsLockRecord(cap = KidsCap.Teen), open().record.first())
        }

    @Test
    fun aRemovalStoppedAfterTheMarkerWentReadsNormallyAndRetriesToTheEnd() =
        runBlocking {
            lockOver(open()).setPin("1234")
            armedFile.delete() // stopped here: the marker is gone, the record is not yet written
            assertNotNull(open().record.first().pin)
            val lock = lockOver(open())
            assertEquals(PinResult.Ok, lock.removePin("1234"))
            assertEquals(KidsLockRecord(exited = true), open().record.first())
            assertEquals(PinResult.Ok, lockOver(open()).setPin("4321"))
        }

    @Test
    fun aRemovalWhoseRecordCannotBeWrittenPutsTheMarkerBack() =
        runBlocking {
            lockOver(open()).setPin("1234")
            close()
            assertTrue(file.delete())
            file.mkdirs() // the record can no longer be read or written, after the marker is gone
            val store = open()
            assertTrue(runCatching { store.forgetPin(exited = true) }.exceptionOrNull() is java.io.IOException)
            assertTrue(armedFile.exists())
        }

    @Test
    fun aRemovalCancelledAfterTheMarkerWentPutsTheMarkerBack() =
        runBlocking {
            lockOver(open()).setPin("1234")
            close()
            lateinit var removal: Job
            // The hook runs before the edit; the cancel takes effect at the edit's first suspension.
            val store = open { if (!armedFile.exists()) removal.cancel() }
            removal = launch { store.forgetPin(exited = true) }
            removal.join()
            assertTrue(removal.isCancelled)
            assertTrue(armedFile.exists())
        }

    @Test
    fun aRemovalCancelledAfterTheEditCommittedLeavesNoMarkerBesideTheEmptyRecord() =
        runBlocking {
            lockOver(open()).setPin("1234")
            close()
            lateinit var removal: Job
            val real = scopes.open { DataStoreKidsLockStore.dataStore(it) { file } }
            val committing =
                object : DataStore<Preferences> by real {
                    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                        val done = real.updateData(transform)
                        removal.cancel() // the write is on disk; the cancellation lands right after it
                        yield()
                        return done
                    }
                }
            val store = DataStoreKidsLockStore(committing, armedFile, syncDirectory = {})
            removal = launch { store.forgetPin(exited = true) }
            removal.join()
            assertTrue(removal.isCancelled)
            assertFalse(armedFile.exists())
            assertEquals(KidsLockRecord(exited = true), open().record.first())
        }

    @Test
    fun aMarkerThatCannotBeDeletedFailsTheRemovalWithThePinIntactAndNeverUnreadable() =
        runBlocking {
            lockOver(open()).setPin("1234")
            armedFile.delete()
            armedFile.mkdir() // a folder with a file in it: delete() fails
            File(armedFile, "x").writeText("x")
            assertEquals(PinResult.Unavailable, lockOver(open()).removePin("1234"))
            File(armedFile, "x").delete()
            armedFile.delete()
            armedFile.createNewFile()
            assertNotNull(open().record.first().pin)
            assertEquals(PinResult.Ok, lockOver(open()).removePin("1234"))
            assertEquals(KidsLockRecord(exited = true), open().record.first())
        }

    @Test
    fun aFreshInstallWithNeitherFileIsOffAndANeverSetLockLeavesNoMarker() =
        runBlocking {
            val store = open()
            assertEquals(KidsLockRecord(), store.record.first())
            store.update { it.copy(cap = KidsCap.Teen) }
            assertFalse(armedFile.exists())
            assertEquals(KidsCap.Teen, open().record.first().cap)
        }

    @Test
    fun theMarkerWithAValidRecordReadsNormally() =
        runBlocking {
            lockOver(open()).apply {
                assertEquals(PinResult.Ok, setPin("1234"))
                assertTrue(enable())
            }
            assertTrue(armedFile.exists())
            assertEquals(0, armedFile.length())
            val read = open().record.first()
            assertTrue(read.enabled)
            assertNotNull(read.pin)
            assertEquals(PinResult.Ok, lockOver(open()).verify("1234"))
        }

    /** Edits the raw preferences of [this] store's file, as a damaged or older file would hold them. */
    private suspend fun DataStoreKidsLockStore.edit(change: (MutablePreferences) -> Unit) {
        data.edit(change)
    }
}
