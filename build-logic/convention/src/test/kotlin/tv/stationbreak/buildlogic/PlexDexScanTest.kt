// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlexDexScanTest {
    @Test
    fun aPlexAdapterClassIsAnOffender() {
        val names =
            listOf(
                "tv.stationbreak.app.MainActivity",
                "tv.stationbreak.data.plex.PlexMediaServer",
                "tv.stationbreak.app.di.PlexServerFactory",
                "tv.stationbreak.data.plexish.Nope",
                "tv.stationbreak.app.di.PlexServerFactoryHelper",
                "tv.stationbreak.data.emby.EmbyMediaServer",
                "tv.stationbreak.app.di.EmbyServerFactory",
            )
        assertEquals(
            listOf("tv.stationbreak.data.plex.PlexMediaServer", "tv.stationbreak.app.di.PlexServerFactory"),
            PlexDexScan.offenders(names),
        )
    }

    @Test
    fun theClassesADexDefinesAreReadFromItsClassDefs() {
        val dex = dexDefining(defined = listOf("tv/stationbreak/data/plex/PlexMediaServer", "a/B"), onlyReferenced = "x/Y")
        assertEquals(listOf("tv.stationbreak.data.plex.PlexMediaServer", "a.B"), PlexDexScan.definedClasses(dex))
    }

    @Test
    fun aTypeOnlyReferencedIsNotDefined() {
        val dex = dexDefining(defined = listOf("a/B"), onlyReferenced = "tv/stationbreak/data/plex/PlexMediaServer")
        assertEquals(emptyList(), PlexDexScan.offenders(PlexDexScan.definedClasses(dex)))
    }

    @Test
    fun somethingThatIsNotADexIsRefused() {
        assertFailsWith<IllegalArgumentException> { PlexDexScan.definedClasses(ByteArray(200)) }
    }

    @Test
    fun aTruncatedDexIsRefusedNotPassed() {
        val dex = dexDefining(defined = listOf("a/B"), onlyReferenced = "x/Y")
        assertFailsWith<IllegalArgumentException> { PlexDexScan.definedClasses(dex.copyOf(dex.size - 12)) }
    }

    private fun zipOf(entries: Map<String, ByteArray>): ZipFile {
        val file = File.createTempFile("scan", ".zip").apply { deleteOnExit() }
        ZipOutputStream(file.outputStream()).use { zip ->
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return ZipFile(file)
    }

    private val app = "tv/stationbreak/app/MainActivity"
    private val plex = "tv/stationbreak/data/plex/PlexMediaServer"

    @Test
    fun anApkIsScannedAtItsTopLevelDexFiles() {
        val apk =
            zipOf(
                mapOf(
                    "classes.dex" to dexDefining(listOf(app), "x/Y"),
                    "classes2.dex" to dexDefining(listOf(plex), "x/Y"),
                    "base/dex/classes3.dex" to dexDefining(listOf("a/NotScanned"), "x/Y"),
                ),
            )
        val defined = PlexDexScan.definedClasses(apk, PlexDexScan.APK_DEX)
        assertEquals(setOf("tv.stationbreak.app.MainActivity", "tv.stationbreak.data.plex.PlexMediaServer"), defined.toSet())
        assertTrue(PlexDexScan.failure(defined)!!.contains("PlexMediaServer"))
    }

    @Test
    fun aBundleIsScannedAtItsBaseModuleDexFiles() {
        val bundle =
            zipOf(
                mapOf(
                    "base/dex/classes.dex" to dexDefining(listOf(app), "x/Y"),
                    "base/dex/classes2.dex" to dexDefining(listOf(plex), "x/Y"),
                    "classes3.dex" to dexDefining(listOf("a/NotScanned"), "x/Y"),
                ),
            )
        val defined = PlexDexScan.definedClasses(bundle, PlexDexScan.BUNDLE_DEX)
        assertEquals(setOf("tv.stationbreak.app.MainActivity", "tv.stationbreak.data.plex.PlexMediaServer"), defined.toSet())
        assertTrue(PlexDexScan.failure(defined)!!.contains("PlexMediaServer"))
    }

    @Test
    fun aBundleWithoutThePlexAdapterPasses() {
        val bundle = zipOf(mapOf("base/dex/classes.dex" to dexDefining(listOf(app, "tv/stationbreak/data/emby/EmbyMediaServer"), "x/Y")))
        assertNull(PlexDexScan.failure(PlexDexScan.definedClasses(bundle, PlexDexScan.BUNDLE_DEX)))
    }

    @Test
    fun aScanThatReadNothingFails() {
        val noDex = zipOf(mapOf("base/manifest/AndroidManifest.xml" to ByteArray(1)))
        assertTrue(PlexDexScan.failure(PlexDexScan.definedClasses(noDex, PlexDexScan.BUNDLE_DEX))!!.contains("read nothing"))
        val apkOnly = zipOf(mapOf("classes.dex" to dexDefining(listOf(app), "x/Y")))
        assertTrue(PlexDexScan.failure(PlexDexScan.definedClasses(apkOnly, PlexDexScan.BUNDLE_DEX))!!.contains("read nothing"))
    }

    // A minimal dex: header, string_ids, type_ids, class_defs, then the string data. Only the fields the scan reads are set.
    private fun dexDefining(
        defined: List<String>,
        onlyReferenced: String,
    ): ByteArray {
        val names = defined + onlyReferenced
        val strings = names.map { "L$it;" }
        val header = 0x70
        val stringIdsOff = header
        val typeIdsOff = stringIdsOff + strings.size * 4
        val classDefsOff = typeIdsOff + strings.size * 4
        val dataOff = classDefsOff + defined.size * 32
        val data = ByteArrayOutputStream()
        val offsets =
            strings.map { s ->
                (dataOff + data.size()).also {
                    data.write(s.length)
                    data.write(s.toByteArray(Charsets.US_ASCII))
                    data.write(0)
                }
            }
        val buf = ByteBuffer.allocate(dataOff + data.size()).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(0, 'd'.code.toByte()).put(1, 'e'.code.toByte()).put(2, 'x'.code.toByte())
        buf.putInt(0x38, strings.size).putInt(0x3C, stringIdsOff)
        buf.putInt(0x40, strings.size).putInt(0x44, typeIdsOff)
        buf.putInt(0x60, defined.size).putInt(0x64, classDefsOff)
        offsets.forEachIndexed { i, off -> buf.putInt(stringIdsOff + i * 4, off) }
        strings.indices.forEach { i -> buf.putInt(typeIdsOff + i * 4, i) }
        defined.indices.forEach { i -> buf.putInt(classDefsOff + i * 32, i) }
        buf.position(dataOff)
        buf.put(data.toByteArray())
        return buf.array()
    }
}
