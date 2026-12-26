// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.lineup

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.lineup.CopyTag
import tv.stationbreak.core.domain.lineup.MoveMarkerClock
import tv.stationbreak.core.domain.lineup.StoredBytes
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.Executor

/** The stored lineup behind the [tv.stationbreak.core.domain.lineup.LineupStore] port, with the files faked. */
class FileLineupStoreTest {
    private class MemoryFiles : LineupFiles {
        val held = linkedMapOf<String, ByteArray>()
        val touched = mutableListOf<String>()
        var failWrites = false
        var failReads = false
        var failMoves = false
        var failDeletes = false
        var failWith: RuntimeException? = null

        override fun read(name: String): ByteArray? {
            touched += name
            if (failReads) throw IOException("unreadable")
            return held[name]
        }

        override fun write(
            name: String,
            bytes: ByteArray,
        ) {
            touched += name
            failWith?.let { throw it }
            // A failed write must leave the old bytes, as an atomic write does.
            if (failWrites) throw IOException("disk full")
            held[name] = bytes
        }

        override fun move(
            from: String,
            to: String,
        ): Boolean {
            touched += from
            failWith?.let { throw it }
            if (failMoves) throw IOException("cannot rename")
            val bytes = held.remove(from) ?: return false
            held[to] = bytes
            return true
        }

        override fun delete(name: String) {
            touched += name
            failWith?.let { throw it }
            if (failDeletes) throw IOException("cannot delete")
            held.remove(name)
        }

        override fun list(directory: String): List<String> =
            held.keys.filter { it.substringBeforeLast('/') == directory }.map { it.substringAfterLast('/') }
    }

    private var clock = 1_000L

    private val inPlace = Executor(Runnable::run).asCoroutineDispatcher()
    private val files = MemoryFiles()
    private val store = FileLineupStore(files, inPlace) { clock++ }

    private val serverA = "a".repeat(ID_LENGTH)
    private val serverB = "b".repeat(ID_LENGTH)
    private val userOne = "1".repeat(ID_LENGTH)
    private val userTwo = "2".repeat(ID_LENGTH)
    private val one = LibraryAccount(ServerId(serverA), UserId(userOne))
    private val two = LibraryAccount(ServerId(serverA), UserId(userTwo))
    private val otherServer = LibraryAccount(ServerId(serverB), UserId(userOne))
    private val bytes = byteArrayOf(1, 2, 3)

    private fun StoredBytes.bytesOrNull(): ByteArray? = (this as? StoredBytes.Present)?.bytes

    @Test
    fun nothingStoredLoadsAsAbsent() = runBlocking { assertEquals(StoredBytes.Absent, store.load(one)) }

    @Test
    fun aSavedLineupLoadsBackThroughANewStoreOnTheSameFiles() =
        runBlocking {
            assertTrue(store.save(one, bytes))
            val rebuilt = FileLineupStore(files, inPlace)
            assertArrayEquals(bytes, rebuilt.load(one).bytesOrNull())
        }

    @Test
    fun theFileIsNamedByTheCanonicalServerAndUser() =
        runBlocking {
            store.save(one, bytes)
            assertEquals(listOf("$serverA/$userOne.json"), files.held.keys.toList())
        }

    @Test
    fun accountsDoNotShareALineup() =
        runBlocking {
            store.save(one, bytes)
            assertEquals(StoredBytes.Absent, store.load(two))
            assertEquals(StoredBytes.Absent, store.load(otherServer))
        }

    @Test
    fun switchingAccountsKeepsOtherLineups() =
        runBlocking {
            store.save(one, bytes)
            store.save(two, byteArrayOf(9))
            store.load(two)
            store.load(one)
            assertArrayEquals(bytes, store.load(one).bytesOrNull())
            assertArrayEquals(byteArrayOf(9), store.load(two).bytesOrNull())
        }

    @Test
    fun forgetDeletesOnlyThatAccount() =
        runBlocking {
            store.save(one, bytes)
            store.save(two, byteArrayOf(9))
            store.save(otherServer, byteArrayOf(7))
            assertTrue(store.forget(one))
            assertEquals(StoredBytes.Absent, store.load(one))
            assertArrayEquals(byteArrayOf(9), store.load(two).bytesOrNull())
            assertArrayEquals(byteArrayOf(7), store.load(otherServer).bytesOrNull())
        }

    @Test
    fun fillerChoicesAreKeptPerAccountAndForgottenWithIt() =
        runBlocking {
            val choices =
                FillerChoices.NONE
                    .withDefault(FillerChoice.AfterEvery(2), 5L)
                    .with(ChannelId("starter:a"), FillerChoice.Off, 5L)

            assertEquals(FillerChoices.NONE, store.fillerChoices(one))
            assertTrue(store.saveFillerChoices(one, choices))

            assertEquals(choices, store.fillerChoices(one))
            assertEquals(FillerChoices.NONE, store.fillerChoices(two))
            store.forget(one)
            assertEquals(FillerChoices.NONE, store.fillerChoices(one))
        }

    @Test
    fun fillerChoicesThatCannotBeWrittenOrReadAreNone() =
        runBlocking {
            val choices = FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(1), 5L)
            files.failWrites = true
            assertFalse(store.saveFillerChoices(one, choices))
            files.failWrites = false
            store.saveFillerChoices(one, choices)
            files.failReads = true

            assertEquals(FillerChoices.NONE, store.fillerChoices(one))
        }

    private val day = 86_400_000L
    private val start = MoveMarkerClock.FLOOR_MS + 10 * day

    private fun markerPath(account: LibraryAccount): String {
        val user = account.user.value
        return files.held.keys.single { it.endsWith(".move7") && it.contains(user) }
    }

    @Test
    fun theMoveMarkerIsTheFirstInstantAndNeverMoves() =
        runBlocking {
            assertEquals(start, store.moveMarker(one, start)!!)
            assertEquals("a later start keeps the first", start, store.moveMarker(one, start + day)!!)
            assertEquals("one per account", start + 5, store.moveMarker(two, start + 5)!!)
            assertTrue(markerPath(one).startsWith(one.server.value))
            // Next to the lineup, not in it.
            assertTrue(store.save(one, byteArrayOf(1)))
            assertArrayEquals(byteArrayOf(1), (store.load(one) as StoredBytes.Present).bytes)
        }

    @Test
    fun aMoveMarkerThatCannotBeReadOrWrittenIsNoMarker() =
        runBlocking {
            files.failWrites = true
            assertNull("a failed write gives no marker", store.moveMarker(one, start))
            files.failWrites = false
            assertEquals(start, store.moveMarker(one, start)!!)
            files.failReads = true
            assertNull(store.moveMarker(one, start + day))
            files.failReads = false
            // Any exception is a failure, never a throw.
            files.failWith = IllegalStateException("odd")
            assertNull(store.moveMarker(two, start))
            files.failWith = null
        }

    @Test
    fun aMarkerThatIsJunkOrBeforeTheBuildIsReplacedAndAFutureOneIsKept() =
        runBlocking {
            // Junk and a time before this build existed are replaced.
            assertEquals(start, store.moveMarker(one, start)!!)
            val path = markerPath(one)
            val beforeTheBuild = (MoveMarkerClock.FLOOR_MS - 1).toString()
            for (wrong in listOf("junk", "0", beforeTheBuild)) {
                files.held[path] = wrong.encodeToByteArray()
                assertEquals(wrong, start + 1, store.moveMarker(one, start + 1)!!)
            }
            // A marker in the future (a clock that ran ahead) is kept, however far: nothing moves until the clock
            // reaches it. A backward clock (now before it) neither replaces it nor records one.
            for (ahead in listOf(day, 3 * day, 400 * day)) {
                files.held[path] = (start + ahead).toString().encodeToByteArray()
                assertEquals(start + ahead, store.moveMarker(one, start)!!)
            }
            // A clock that reads before the build is never recorded.
            assertNull(store.moveMarker(two, MoveMarkerClock.FLOOR_MS - 1))
            assertTrue(files.held.keys.none { it.contains(two.user.value) })
        }

    @Test
    fun anAccountWithNoCanonicalIdsHasNoMarker() =
        runBlocking {
            assertNull(store.moveMarker(LibraryAccount(ServerId("x"), UserId("y")), start))
        }

    // ADR-0035: the marker of format 7 is its own file, so a TV that wrote the marker of format 6 records a new one at
    // the first start of the build that writes 7, and forgetting the account removes both.
    @Test
    fun theMarkerOfFormat7IsNotTheMarkerOfFormat6() =
        runBlocking {
            assertTrue(store.save(one, byteArrayOf(1)))
            files.held["$serverA/$userOne.json.move"] = (MoveMarkerClock.FLOOR_MS + day).toString().encodeToByteArray()
            val recorded = store.moveMarker(one, start)!!
            assertEquals("the old marker does not stand for the new one", start, recorded)
            assertTrue("the old marker is left where it is", files.held.keys.any { it.endsWith(".move") })
            assertTrue(store.forget(one))
            assertTrue(files.held.keys.none { it.contains(one.user.value) })
        }

    // The legacy marker is the format 6 file, read only: it is never written, and junk or a time before that build is
    // none.
    @Test
    fun theLegacyMarkerIsReadAndNeverWritten() =
        runBlocking<Unit> {
            val path = "$serverA/$userOne.json.move"
            assertNull(store.legacyMoveMarker(one))
            files.held[path] = (MoveMarkerClock.FLOOR_MS - day).toString().encodeToByteArray()
            assertEquals(MoveMarkerClock.FLOOR_MS - day, store.legacyMoveMarker(one))
            for (wrong in listOf("junk", "0")) {
                files.held[path] = wrong.encodeToByteArray()
                assertNull(store.legacyMoveMarker(one))
            }
            assertEquals("nothing was written", listOf(path), files.held.keys.toList())
        }

    @Test
    fun forgetRemovesTheMarkerAndTheRulesCopies() =
        runBlocking {
            assertTrue(store.save(one, byteArrayOf(1)))
            store.moveMarker(one, start)
            assertTrue(store.keepCopy(one, CopyTag.parse("v8-rules6")!!))
            assertTrue(store.keepCopy(one, CopyTag.rules7(8)))
            assertTrue(files.held.keys.any { it.endsWith("v8-rules6.bak") })
            assertTrue(files.held.keys.any { it.endsWith("v8-rules7.bak") })
            assertTrue(store.forget(one))
            assertTrue(files.held.keys.none { it.contains(one.user.value) })
        }

    @Test
    fun forgetWithNothingStoredSucceeds() = runBlocking { assertTrue(store.forget(one)) }

    @Test
    fun forgetReportsAFailure() =
        runBlocking {
            store.save(one, bytes)
            files.failDeletes = true
            assertFalse(store.forget(one))
        }

    // The upgrade copy: <user>.json.<tag>.bak, written once from the file as it stands, never moved or pruned.

    private val bakName = "$serverA/$userOne.json.v1.bak"

    @Test
    fun theFirstV2SaveKeepsTheV1Bytes() =
        runBlocking {
            store.save(one, bytes)

            assertTrue(store.keepCopy(one, CopyTag.version(1)))
            store.save(one, byteArrayOf(8, 8))

            assertArrayEquals(bytes, files.held[bakName])
            assertArrayEquals(byteArrayOf(8, 8), store.load(one).bytesOrNull())
        }

    @Test
    fun theFirstV3SaveKeepsTheV2Bytes() =
        runBlocking {
            val two = byteArrayOf(2, 2)
            store.save(one, two)

            assertTrue(store.keepCopy(one, CopyTag.version(2)))
            store.save(one, byteArrayOf(3, 3, 3))

            assertArrayEquals(two, files.held["$serverA/$userOne.json.v2.bak"])
            assertArrayEquals(byteArrayOf(3, 3, 3), store.load(one).bytesOrNull())
        }

    @Test
    fun aVersionOneFileUpgradesStraightToThree() =
        runBlocking {
            store.save(one, bytes)

            // The service names the copy after the version it read, once, before the first version-3 save.
            assertTrue(store.keepCopy(one, CopyTag.version(1)))
            store.save(one, byteArrayOf(3, 3, 3))

            assertEquals(listOf(bakName), files.held.keys.filter { it.endsWith(".bak") })
            assertArrayEquals(bytes, files.held[bakName])
        }

    @Test
    fun laterSavesKeepNoMoreBackups() =
        runBlocking {
            store.save(one, bytes)
            store.keepCopy(one, CopyTag.version(1))
            store.save(one, byteArrayOf(8))

            // The copy exists: a second request changes nothing, even though the file now differs.
            assertTrue(store.keepCopy(one, CopyTag.version(1)))
            store.save(one, byteArrayOf(9))

            assertArrayEquals(bytes, files.held[bakName])
            assertEquals(listOf(bakName), files.held.keys.filter { it.endsWith(".bak") })
        }

    @Test
    fun aCrashAfterTheBackupLeavesTheLineupReadable() =
        runBlocking {
            store.save(one, bytes)
            assertTrue(store.keepCopy(one, CopyTag.version(1)))
            // The new version's write never lands: the old file is whole beside its copy.
            files.failWrites = true
            assertFalse(store.save(one, byteArrayOf(8)))

            assertArrayEquals(bytes, store.load(one).bytesOrNull())
            assertArrayEquals(bytes, files.held[bakName])
        }

    @Test
    fun aFailedCopyChangesNothingAndReportsFalse() =
        runBlocking {
            store.save(one, bytes)
            files.failWrites = true

            assertFalse(store.keepCopy(one, CopyTag.version(1)))
            files.failWrites = false

            assertArrayEquals(bytes, store.load(one).bytesOrNull())
            assertEquals(listOf("$serverA/$userOne.json"), files.held.keys.toList())
        }

    @Test
    fun unreadableSetAsidesNeverPruneTheUpgradeBackup() =
        runBlocking {
            store.save(one, bytes)
            store.keepCopy(one, CopyTag.version(1))
            for (n in 1..6) {
                store.save(one, byteArrayOf(n.toByte()))
                store.setAside(one)
            }

            assertEquals(3, asideNames().size)
            assertArrayEquals(bytes, files.held[bakName])
        }

    @Test
    fun theUnreadableRecordCopy_isKept_andForgetRemovesIt() =
        runBlocking {
            store.save(one, bytes)

            assertTrue(store.keepCopy(one, CopyTag.UNREADABLE))
            store.save(one, byteArrayOf(4))

            val copy = "$serverA/$userOne.json.repairs-unreadable.bak"
            assertArrayEquals(bytes, files.held[copy])
            assertTrue(store.forget(one))
            assertEquals(null, files.held[copy])
        }

    @Test
    fun forgetRemovesTheUpgradeBackups() =
        runBlocking {
            store.save(one, bytes)
            store.keepCopy(one, CopyTag.version(1))
            store.keepCopy(one, CopyTag.version(2))
            store.save(two, byteArrayOf(9))
            store.keepCopy(two, CopyTag.version(1))

            assertTrue(store.forget(one))

            assertEquals(
                listOf("$serverA/$userTwo.json", "$serverA/$userTwo.json.v1.bak"),
                files.held.keys.sorted(),
            )
        }

    // The tags of one family: `v{from}` and `v{from}-to{to}` for every pair of lineup file versions a first save can
    // skip over, kept beside each other, each written once from the file as it stood.
    @Test
    fun everyUpgradePairHasATagAndForgetRemovesThemAll() =
        runBlocking {
            store.save(one, bytes)
            val tags =
                listOf("v1", "v2", "v3", "v1-to4", "v1-to5", "v2-to4", "v2-to5", "v3-to5", "v4-to5").map {
                    checkNotNull(CopyTag.parse(it))
                }
            for (tag in tags) assertTrue(tag.value, store.keepCopy(one, tag))
            for (tag in tags) assertArrayEquals(tag.value, bytes, files.held["$serverA/$userOne.json.${tag.value}.bak"])
            // A fresh pair is written even when another tag exists: they do not share a copy.
            store.save(one, byteArrayOf(5))
            assertTrue(store.keepCopy(one, CopyTag.upgrade(3, 5)))
            assertArrayEquals("first write wins", bytes, files.held["$serverA/$userOne.json.v3-to5.bak"])

            assertTrue(store.forget(one))

            assertTrue(files.held.keys.toString(), files.held.isEmpty())
        }

    @Test
    fun forgetAlsoRemovesAStagedUpgradeCopy() =
        runBlocking {
            store.save(one, bytes)
            files.held["$serverA/$userOne.json.v1.bak.new"] = byteArrayOf(1)
            files.held["$serverA/$userOne.json.v1.bakery"] = byteArrayOf(2)

            assertTrue(store.forget(one))

            assertEquals(listOf("$serverA/$userOne.json.v1.bakery"), files.held.keys.toList())
        }

    @Test
    fun noFileMeansNothingToKeepAndAnAccountWithoutAFileIsRefused() =
        runBlocking {
            assertTrue(store.keepCopy(one, CopyTag.version(1)))
            assertTrue(files.held.isEmpty())
            store.save(one, bytes)

            assertFalse(store.keepCopy(LibraryAccount(ServerId("not-an-id"), UserId(userOne)), CopyTag.version(1)))

            assertEquals(listOf("$serverA/$userOne.json"), files.held.keys.toList())
        }

    private fun asideNames() =
        files.held.keys
            .filter { ".unreadable." in it }
            .sorted()

    @Test
    fun setAsideMovesTheFileToAStampedUnreadableCopy() =
        runBlocking {
            clock = 5_000L
            store.save(one, bytes)
            assertTrue(store.setAside(one))
            assertEquals(StoredBytes.Absent, store.load(one))
            assertArrayEquals(bytes, files.held["$serverA/$userOne.json.unreadable.5000"])
        }

    @Test
    fun aLaterSetAsideNeverReplacesAnEarlierCopy() =
        runBlocking {
            store.save(one, bytes)
            store.setAside(one)
            store.save(one, byteArrayOf(5))
            assertTrue(store.setAside(one))
            store.save(one, byteArrayOf(6))
            assertTrue(store.setAside(one))
            // The first-ever copy survives two later set-asides.
            assertEquals(3, asideNames().size)
            assertTrue(files.held.values.any { it.contentEquals(bytes) })
        }

    @Test
    fun atMostThreeCopiesAreKeptAndTheOldestGoes() =
        runBlocking {
            for (n in 1..5) {
                store.save(one, byteArrayOf(n.toByte()))
                store.setAside(one)
            }
            assertEquals(3, asideNames().size)
            val kept =
                asideNames().map {
                    files.held
                        .getValue(it)
                        .single()
                        .toInt()
                }
            assertEquals(listOf(3, 4, 5), kept)
        }

    @Test
    fun copiesStayOrderedWhenTheClockGoesBackwards() =
        runBlocking {
            clock = 9_000L
            store.save(one, byteArrayOf(1))
            store.setAside(one)
            clock = 10L
            store.save(one, byteArrayOf(2))
            store.setAside(one)
            val newest = asideNames().maxBy { it.substringAfterLast('.').toLong() }
            assertArrayEquals(byteArrayOf(2), files.held[newest])
        }

    @Test
    fun setAsideWithNothingStoredSucceeds() = runBlocking { assertTrue(store.setAside(one)) }

    @Test
    fun setAsideReportsAFailure() =
        runBlocking {
            store.save(one, bytes)
            files.failMoves = true
            assertFalse(store.setAside(one))
            assertArrayEquals(bytes, store.load(one).bytesOrNull())
        }

    @Test
    fun saveIsAtomic() =
        runBlocking {
            store.save(one, bytes)
            files.failWrites = true
            assertFalse(store.save(one, byteArrayOf(8, 8)))
            assertArrayEquals(bytes, store.load(one).bytesOrNull())
        }

    @Test
    fun aNonCanonicalIdTouchesNoFile() =
        runBlocking {
            val bad =
                listOf(
                    "../x",
                    serverA.uppercase(),
                    "${serverA.take(8)}-${serverA.drop(8)}",
                    "{$serverA}",
                    serverA.drop(1),
                    "$serverA/..",
                )
            for (id in bad) {
                val accounts =
                    listOf(
                        LibraryAccount(ServerId(id), UserId(userOne)),
                        LibraryAccount(ServerId(serverA), UserId(id)),
                    )
                for (account in accounts) {
                    assertEquals(StoredBytes.Absent, store.load(account))
                    assertFalse(store.save(account, bytes))
                    assertFalse(store.setAside(account))
                    assertFalse(store.forget(account))
                }
            }
            assertTrue(files.touched.isEmpty())
            assertTrue(files.held.isEmpty())
            assertNull(files.held["x"])
        }

    @Test
    fun readFaultLoadsAsFailedNotAbsent() =
        runBlocking {
            store.save(one, bytes)
            files.failReads = true
            assertEquals(StoredBytes.Failed, store.load(one))
            files.failReads = false
            assertArrayEquals(bytes, store.load(one).bytesOrNull())
        }

    // Directories the disk files asked to be synced, in order (android.system.Os is not there on the JVM).
    private val synced = mutableListOf<java.io.File>()

    // The production disk files, on a real temporary directory.
    private fun <T> onDisk(block: (java.io.File, FileLineupStore) -> T): T {
        val dir = Files.createTempDirectory("lineup").toFile()
        try {
            return block(dir, FileLineupStore(DiskLineupFiles(dir) { synced += it }, inPlace))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun noFileOnDiskLoadsAsAbsent() =
        onDisk { _, disk ->
            runBlocking { assertEquals(StoredBytes.Absent, disk.load(one)) }
        }

    @Test
    fun aSavedLineupRoundTripsOnDisk() =
        onDisk { dir, disk ->
            runBlocking {
                assertTrue(disk.save(one, bytes))
                assertTrue(disk.save(one, byteArrayOf(4, 5)))
                assertArrayEquals(byteArrayOf(4, 5), disk.load(one).bytesOrNull())
                // The staged copy is gone after the rename.
                assertEquals(listOf("$userOne.json"), dir.resolve(serverA).list()!!.toList())
            }
        }

    @Test
    fun anExistingFileThatCannotBeOpenedLoadsAsFailed() =
        onDisk { dir, disk ->
            // A directory where the file should be: it exists, and it can't be read.
            dir.resolve("$serverA/$userOne.json").mkdirs()
            runBlocking { assertEquals(StoredBytes.Failed, disk.load(one)) }
        }

    @Test
    fun anOrphanNewFileAloneLoadsAsAbsent() =
        onDisk { dir, disk ->
            val base = dir.resolve("$serverA/$userOne.json")
            base.parentFile!!.mkdirs()
            // An interrupted first save leaves only the staged copy; it is never read, so it is no lineup.
            java.io.File(base.path + ".new").writeBytes(bytes)
            runBlocking { assertEquals(StoredBytes.Absent, disk.load(one)) }
        }

    @Test
    fun anOrphanNewFileNextToALineupIsIgnoredAndReplacedBySave() =
        onDisk { dir, disk ->
            runBlocking {
                disk.save(one, bytes)
                java.io.File(dir.resolve("$serverA/$userOne.json").path + ".new").writeBytes(byteArrayOf(9, 9, 9))
                assertArrayEquals(bytes, disk.load(one).bytesOrNull())
                assertTrue(disk.save(one, byteArrayOf(7)))
                assertArrayEquals(byteArrayOf(7), disk.load(one).bytesOrNull())
            }
        }

    @Test
    fun aFileOverOneMebibyteLoadsAsFailedAndIsLeftAlone() =
        onDisk { dir, disk ->
            val file = dir.resolve("$serverA/$userOne.json")
            file.parentFile!!.mkdirs()
            val big = ByteArray(LineupFiles.MAX_BYTES + 1)
            file.writeBytes(big)
            runBlocking {
                assertEquals(StoredBytes.Failed, disk.load(one))
                assertEquals(big.size.toLong(), file.length())
            }
        }

    @Test
    fun aFileOfExactlyOneMebibyteStillLoads() =
        onDisk { dir, disk ->
            val file = dir.resolve("$serverA/$userOne.json")
            file.parentFile!!.mkdirs()
            file.writeBytes(ByteArray(LineupFiles.MAX_BYTES))
            runBlocking { assertEquals(LineupFiles.MAX_BYTES, disk.load(one).bytesOrNull()?.size) }
        }

    @Test
    fun setAsideOnDiskKeepsThreeStampedCopiesNextToNothingElse() =
        onDisk { dir, disk ->
            runBlocking {
                for (n in 1..4) {
                    disk.save(one, byteArrayOf(n.toByte()))
                    assertTrue(disk.setAside(one))
                }
                val names = dir.resolve(serverA).list()!!.toList()
                assertEquals(3, names.size)
                assertTrue(names.all { it.startsWith("$userOne.json.unreadable.") })
            }
        }

    @Test
    fun theDirectoryIsSyncedAfterTheRename() =
        onDisk { dir, _ ->
            val atSync = mutableListOf<List<String>>()
            val disk =
                DiskLineupFiles(dir) { sync ->
                    synced += sync
                    atSync += sync.list()!!.toList()
                }
            disk.write("$serverA/$userOne.json", bytes)
            val account = dir.resolve(serverA)
            assertTrue("the account directory was synced", account in synced)
            // At the last sync the rename had happened: the final name is there and the staged copy is not.
            assertEquals(listOf("$userOne.json"), atSync.last())
            assertEquals(account, synced.last())
        }

    @Test
    fun creatingTheAccountDirectorySyncsItsParents() =
        onDisk { dir, _ ->
            val disk = DiskLineupFiles(dir, synced::add)
            disk.write("$serverA/$userOne.json", bytes)
            assertTrue("synced: $synced", dir.resolve(serverA) in synced.take(2) && dir in synced)
        }

    @Test
    fun setAsideSyncsTheDirectoryToo() =
        onDisk { dir, disk ->
            runBlocking {
                disk.save(one, bytes)
                synced.clear()
                disk.setAside(one)
                assertTrue(dir.resolve(serverA) in synced)
            }
        }

    @Test
    fun aLineupOverTheSizeCapIsNeverWritten() =
        runBlocking {
            assertFalse(store.save(one, ByteArray(LineupFiles.MAX_BYTES + 1)))
            assertTrue(files.touched.isEmpty())
            assertTrue(store.save(one, ByteArray(LineupFiles.MAX_BYTES)))
        }

    @Test
    fun aLineupOverTheSizeCapIsNeverWrittenByTheDiskFilesEither() =
        onDisk { dir, disk ->
            runBlocking {
                assertFalse(disk.save(one, ByteArray(LineupFiles.MAX_BYTES + 1)))
                assertFalse(dir.resolve(serverA).exists())
            }
        }

    @Test
    fun aSecurityExceptionOnSaveIsAFailedSaveNotAThrow() =
        runBlocking {
            store.save(one, bytes)
            files.failWith = SecurityException("denied")
            assertFalse(store.save(one, byteArrayOf(8)))
            assertFalse(store.setAside(one))
            assertFalse(store.forget(one))
        }

    @Test
    fun forgetAlsoDeletesTheSetAsideCopies() =
        runBlocking<Unit> {
            store.save(one, bytes)
            store.setAside(one)
            store.save(one, byteArrayOf(5))
            store.setAside(one)
            store.save(two, byteArrayOf(9))
            store.save(one, byteArrayOf(6))
            assertTrue(store.forget(one))
            assertEquals("only the other account remains", listOf("$serverA/$userTwo.json"), files.held.keys.toList())
        }

    @Test
    fun missingFileLoadsAsAbsent() = runBlocking { assertEquals(StoredBytes.Absent, store.load(one)) }

    @Test
    fun toStringNamesNoContents() {
        assertEquals("FileLineupStore", store.toString())
        assertEquals("StoredBytes.Present", StoredBytes.Present(bytes).toString())
    }

    private companion object {
        const val ID_LENGTH = 32
    }
}
