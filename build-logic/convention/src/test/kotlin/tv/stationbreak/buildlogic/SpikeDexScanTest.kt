// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpikeDexScanTest {
    @Test
    fun aPlexAdapterClassIsAnOffenderToo() {
        val names =
            listOf(
                "tv.stationbreak.app.MainActivity",
                "tv.stationbreak.data.plex.PlexMediaServer",
                "tv.stationbreak.app.di.PlexServerFactory",
                "tv.stationbreak.data.plexish.Nope",
                "tv.stationbreak.app.di.PlexServerFactoryHelper",
            )
        assertEquals(
            listOf("tv.stationbreak.data.plex.PlexMediaServer", "tv.stationbreak.app.di.PlexServerFactory"),
            SpikeDexScan.offenders(names),
        )
    }

    @Test
    fun anEmbyAdapterClassIsAnOffender() {
        val names =
            listOf(
                "tv.stationbreak.app.MainActivity",
                "tv.stationbreak.data.emby.EmbyMediaServer",
                "tv.stationbreak.data.emby.internal.Helper",
                "tv.stationbreak.app.di.EmbyServerFactory",
            )
        assertEquals(
            listOf(
                "tv.stationbreak.data.emby.EmbyMediaServer",
                "tv.stationbreak.data.emby.internal.Helper",
                "tv.stationbreak.app.di.EmbyServerFactory",
            ),
            SpikeDexScan.offenders(names),
        )
    }

    @Test
    fun aClassListWithoutEmbyHasNoOffenders() {
        val names =
            listOf(
                "tv.stationbreak.data.jellyfin.JellyfinMediaServer",
                "tv.stationbreak.data.embyish.Nope",
                "tv.stationbreak.app.di.EmbyServerFactoryHelper",
                "tv.stationbreak.app.di.JellyfinServerFactory",
            )
        assertEquals(emptyList(), SpikeDexScan.offenders(names))
    }

    @Test
    fun theClassesADexDefinesAreReadFromItsClassDefs() {
        val dex = dexDefining(defined = listOf("tv/stationbreak/data/emby/EmbyMediaServer", "a/B"), onlyReferenced = "x/Y")
        assertEquals(listOf("tv.stationbreak.data.emby.EmbyMediaServer", "a.B"), SpikeDexScan.definedClasses(dex))
    }

    @Test
    fun aTypeOnlyReferencedIsNotDefined() {
        val dex = dexDefining(defined = listOf("a/B"), onlyReferenced = "tv/stationbreak/data/emby/EmbyMediaServer")
        assertEquals(emptyList(), SpikeDexScan.offenders(SpikeDexScan.definedClasses(dex)))
    }

    @Test
    fun somethingThatIsNotADexIsRefused() {
        assertFailsWith<IllegalArgumentException> { SpikeDexScan.definedClasses(ByteArray(200)) }
    }

    @Test
    fun aTruncatedDexIsRefusedNotPassed() {
        val dex = dexDefining(defined = listOf("a/B"), onlyReferenced = "x/Y")
        assertFailsWith<IllegalArgumentException> { SpikeDexScan.definedClasses(dex.copyOf(dex.size - 12)) }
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
